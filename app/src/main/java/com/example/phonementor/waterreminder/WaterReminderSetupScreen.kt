// ============================================================================
// ফাইল: WaterReminderSetupScreen.kt
// উদ্দেশ্য: প্রথমবার ওয়াটার রিমাইন্ডার চালুর সময়ের সেটআপ স্ক্রিন।
// ধাপ: দৈনিক লক্ষ্য → গ্লাসের সাইজ → ঘুম থেকে ওঠা/ঘুমানোর সময় → রিমাইন্ডার ব্যবধান।
// নোট: শুধু UI। সব পরিবর্তন Callback Lambda দিয়ে বাইরে পাঠানো হয়।
// ============================================================================
package com.example.phonementor.waterreminder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WaterReminderSetupScreen(
    state: WaterReminderSetupUiState,
    onBack: () -> Unit,
    onGoalChange: (Int) -> Unit,
    onGlassSizeChange: (Int) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onWakeTimeClick: () -> Unit,
    onSleepTimeClick: () -> Unit,
    onStart: () -> Unit,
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
        WaterTopBar(title = "Water Reminder", onBack = onBack)
        Spacer(Modifier.height(12.dp))

        // পরিচিতি কার্ড
        WaterCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WaterIconBox(Icons.Outlined.WaterDrop)
                Spacer(Modifier.width(12.dp))
                Text(
                    "Stay hydrated",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Set your daily goal and get gentle reminders through the day. You can change this later.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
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
            WaterChipRow(
                options = WaterOptions.glassSizesMl,
                selected = state.glassSizeMl,
                label = { "$it ml" },
                onSelect = onGlassSizeChange
            )
        }

        Spacer(Modifier.height(20.dp))
        WaterSectionLabel("Your day")
        Spacer(Modifier.height(8.dp))
        WaterCard {
            WaterTimeRow(Icons.Outlined.WbSunny, "Wake up", formatMinutes(state.wakeMinutes), onWakeTimeClick)
            Spacer(Modifier.height(6.dp))
            WaterTimeRow(Icons.Outlined.Bedtime, "Sleep", formatMinutes(state.sleepMinutes), onSleepTimeClick)
        }

        Spacer(Modifier.height(20.dp))
        WaterSectionLabel("Remind me every")
        Spacer(Modifier.height(8.dp))
        WaterCard {
            WaterChipRow(
                options = WaterOptions.intervalsMinutes,
                selected = state.intervalMinutes,
                label = { "$it min" },
                onSelect = onIntervalChange
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "About ${state.reminderCount} reminders per day",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(24.dp))
        WaterPrimaryButton(
            text = "Start reminders",
            onClick = onStart,
            icon = Icons.Outlined.NotificationsActive,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
    }
}

@LightDarkPreview
@Composable
private fun WaterReminderSetupScreenPreview() {
    com.example.phonementor.ui.theme.PhoneMentorTheme {
        WaterReminderSetupScreen(
            state = WaterReminderSetupUiState(),
            onBack = {}, onGoalChange = {}, onGlassSizeChange = {}, onIntervalChange = {},
            onWakeTimeClick = {}, onSleepTimeClick = {}, onStart = {}
        )
    }
}