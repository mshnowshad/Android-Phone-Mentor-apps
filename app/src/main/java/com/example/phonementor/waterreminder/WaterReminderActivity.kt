// ============================================================================
// ফাইল: WaterReminderActivity.kt
// উদ্দেশ্য: Home Screen থেকে Water Reminder-এর তিনটি স্ক্রিন (Setup → Dashboard → Settings)
//           চালিয়ে ডিজাইন দেখার জন্য একটি ডেমো হোস্ট Activity।
// নোট: এটি শুধু UI ডেমো। সব State মেমোরিতে (remember) থাকে, অ্যাপ বন্ধ করলে মুছে যায়।
//       DataStore/WorkManager/Repository নেই। পরে ViewModel যুক্ত করলে শুধু এই হোস্ট বদলাবে,
//       স্ক্রিনগুলো অপরিবর্তিত থাকবে।
// ============================================================================
package com.example.phonementor.waterreminder

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.example.phonementor.ui.theme.PhoneMentorTheme

class WaterReminderActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhoneMentorTheme {
                WaterReminderDemoHost(onExit = { finish() })
            }
        }
    }
}

private enum class WaterRoute { Setup, Dashboard, Settings }

/** তিনটি স্ক্রিন জুড়ে দেওয়া ডেমো হোস্ট (লোকাল State সহ) */
@Composable
internal fun WaterReminderDemoHost(onExit: () -> Unit) {
    val context = LocalContext.current
    var route by remember { mutableStateOf(WaterRoute.Setup) }
    var setup by remember { mutableStateOf(WaterReminderSetupUiState()) }
    var dash by remember { mutableStateOf(WaterReminderDashboardUiState()) }
    var settings by remember { mutableStateOf(WaterReminderSettingsUiState()) }
    var nextId by remember { mutableLongStateOf(1L) }

    fun soon(what: String) =
        Toast.makeText(context, "$what: coming soon", Toast.LENGTH_SHORT).show()

    BackHandler(enabled = route == WaterRoute.Settings) { route = WaterRoute.Dashboard }

    Crossfade(targetState = route, label = "waterRoute") { current ->
        when (current) {
            WaterRoute.Setup -> WaterReminderSetupScreen(
                state = setup,
                onBack = onExit,
                onGoalChange = { setup = setup.copy(dailyGoalMl = it) },
                onGlassSizeChange = { setup = setup.copy(glassSizeMl = it) },
                onIntervalChange = { setup = setup.copy(intervalMinutes = it) },
                onWakeTimeClick = { soon("Time picker") },
                onSleepTimeClick = { soon("Time picker") },
                onStart = {
                    settings = WaterReminderSettingsUiState(
                        remindersEnabled = true,
                        dailyGoalMl = setup.dailyGoalMl,
                        glassSizeMl = setup.glassSizeMl,
                        wakeMinutes = setup.wakeMinutes,
                        sleepMinutes = setup.sleepMinutes,
                        intervalMinutes = setup.intervalMinutes
                    )
                    dash = WaterReminderDashboardUiState(
                        goalMl = setup.dailyGoalMl,
                        glassSizeMl = setup.glassSizeMl,
                        nextReminderLabel = "In ${setup.intervalMinutes} min",
                        streakDays = 1
                    )
                    route = WaterRoute.Dashboard
                }
            )

            WaterRoute.Dashboard -> WaterReminderDashboardScreen(
                state = dash,
                onBack = onExit,
                onSettingsClick = { route = WaterRoute.Settings },
                onAddWater = { ml ->
                    dash = dash.copy(
                        consumedMl = dash.consumedMl + ml,
                        logs = listOf(WaterLogEntry(nextId++, "Just now", ml)) + dash.logs
                    )
                },
                onAddCustomClick = { soon("Custom amount") },
                onDeleteLog = { id ->
                    val removed = dash.logs.firstOrNull { it.id == id }
                    dash = dash.copy(
                        consumedMl = (dash.consumedMl - (removed?.amountMl ?: 0)).coerceAtLeast(0),
                        logs = dash.logs.filterNot { it.id == id }
                    )
                }
            )

            WaterRoute.Settings -> WaterReminderSettingsScreen(
                state = settings,
                onBack = { route = WaterRoute.Dashboard },
                onRemindersToggle = { settings = settings.copy(remindersEnabled = it) },
                onGoalChange = {
                    settings = settings.copy(dailyGoalMl = it)
                    dash = dash.copy(goalMl = it)
                },
                onGlassSizeChange = {
                    settings = settings.copy(glassSizeMl = it)
                    dash = dash.copy(glassSizeMl = it)
                },
                onIntervalChange = { settings = settings.copy(intervalMinutes = it) },
                onWakeTimeClick = { soon("Time picker") },
                onSleepTimeClick = { soon("Time picker") },
                onSoundToggle = { settings = settings.copy(soundEnabled = it) },
                onVibrationToggle = { settings = settings.copy(vibrationEnabled = it) },
                onResetTodayClick = { dash = dash.copy(consumedMl = 0, logs = emptyList()) }
            )
        }
    }
}

@LightDarkPreview
@Composable
private fun WaterReminderDemoHostPreview() {
    PhoneMentorTheme { WaterReminderDemoHost(onExit = {}) }
}