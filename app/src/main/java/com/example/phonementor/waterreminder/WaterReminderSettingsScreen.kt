// ============================================================================
// ফাইল: WaterReminderSettingsScreen.kt
// উদ্দেশ্য: ওয়াটার রিমাইন্ডারের সেটিংস পরিবর্তনের স্ক্রিন।
// অংশ: রিমাইন্ডার চালু/বন্ধ, দৈনিক লক্ষ্য, গ্লাসের সাইজ, সময়সূচি, ব্যবধান,
//       সাউন্ড/ভাইব্রেশন এবং আজকের ডেটা রিসেট।
// নোট: শুধু UI। সব পরিবর্তন Callback Lambda দিয়ে বাইরে যায়।
// ============================================================================
package com.example.phonementor.waterreminder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.phonementor.ui.theme.PhoneMentorTheme

@Composable
fun WaterReminderSettingsScreen(
    state: WaterReminderSettingsUiState,
    onBack: () -> Unit,
    onRemindersToggle: (Boolean) -> Unit,
    onGoalChange: (Int) -> Unit,
    onGlassSizeChange: (Int) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onWakeTimeClick: () -> Unit,
    onSleepTimeClick: () -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onResetTodayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        WaterTopBar(title = "Water settings", onBack = onBack)
        Spacer(Modifier.height(12.dp))

        WaterCard {
            WaterSettingRow(
                icon = Icons.Outlined.NotificationsActive,
                title = "Reminders",
                subtitle = if (state.remindersEnabled) "On" else "Off"
            ) {
                WaterSwitch(state.remindersEnabled, onRemindersToggle)
            }
        }

        Spacer(Modifier.height(20.dp))
        WaterSectionLabel("Daily goal")
        Spacer(Modifier.height(8.dp))
        WaterCard {
            WaterStepper(
                valueText = formatMl(state.dailyGoalMl),
                onMinus = {
                    onGoalChange((state.dailyGoalMl - WaterOptions.GOAL_STEP_ML).coerceAtLeast(WaterOptions.GOAL_MIN_ML))
                },
                onPlus = {
                    onGoalChange((state.dailyGoalMl + WaterOptions.GOAL_STEP_ML).coerceAtMost(WaterOptions.GOAL_MAX_ML))
                }
            )
        }

        Spacer(Modifier.height(20.dp))
        WaterSectionLabel("Glass size")
        Spacer(Modifier.height(8.dp))
        WaterCard {
            WaterChipRow(WaterOptions.glassSizesMl, state.glassSizeMl, { "$it ml" }, onGlassSizeChange)
        }

        Spacer(Modifier.height(20.dp))
        WaterSectionLabel("Schedule")
        Spacer(Modifier.height(8.dp))
        WaterCard {
            WaterTimeRow(Icons.Outlined.WbSunny, "Wake up", formatMinutes(state.wakeMinutes), onWakeTimeClick)
            Spacer(Modifier.height(6.dp))
            WaterTimeRow(Icons.Outlined.Bedtime, "Sleep", formatMinutes(state.sleepMinutes), onSleepTimeClick)
            Spacer(Modifier.height(14.dp))
            WaterChipRow(WaterOptions.intervalsMinutes, state.intervalMinutes, { "$it min" }, onIntervalChange)
        }

        Spacer(Modifier.height(20.dp))
        WaterSectionLabel("Alerts")
        Spacer(Modifier.height(8.dp))
        WaterCard {
            WaterSettingRow(Icons.Outlined.Notifications, "Sound") {
                WaterSwitch(state.soundEnabled, onSoundToggle)
            }
            Spacer(Modifier.height(6.dp))
            WaterSettingRow(Icons.Outlined.Vibration, "Vibration") {
                WaterSwitch(state.vibrationEnabled, onVibrationToggle)
            }
        }

        Spacer(Modifier.height(24.dp))
        WaterSecondaryButton(
            text = "Reset today's log",
            onClick = onResetTodayClick,
            icon = Icons.Outlined.Refresh,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
    }
}

@LightDarkPreview
@Composable
private fun WaterReminderSettingsScreenPreview() {
    PhoneMentorTheme {
        WaterReminderSettingsScreen(
            state = WaterReminderSettingsUiState(),
            onBack = {}, onRemindersToggle = {}, onGoalChange = {}, onGlassSizeChange = {},
            onIntervalChange = {}, onWakeTimeClick = {}, onSleepTimeClick = {},
            onSoundToggle = {}, onVibrationToggle = {}, onResetTodayClick = {}
        )
    }
}