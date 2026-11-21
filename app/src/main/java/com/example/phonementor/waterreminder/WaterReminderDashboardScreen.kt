// ============================================================================
// ফাইল: WaterReminderDashboardScreen.kt
// উদ্দেশ্য: আজকের পানের অগ্রগতি দেখানোর মূল ড্যাশবোর্ড।
// অংশ: প্রগ্রেস রিং, দ্রুত পানি যোগ, পরবর্তী রিমাইন্ডার, স্ট্রিক/বাকি পরিমাণ, আজকের লগ।
// নোট: শুধু UI। ডেটা আসে UiState থেকে, অ্যাকশন যায় Callback দিয়ে।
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.phonementor.ui.theme.PhoneMentorTheme

@Composable
fun WaterReminderDashboardScreen(
    state: WaterReminderDashboardUiState,
    onBack: () -> Unit,
    onSettingsClick: () -> Unit,
    onAddWater: (Int) -> Unit,
    onAddCustomClick: () -> Unit,
    onDeleteLog: (Long) -> Unit,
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
        WaterTopBar(
            title = "Water Reminder",
            onBack = onBack,
            actionIcon = Icons.Outlined.Settings,
            actionDescription = "Settings",
            onActionClick = onSettingsClick
        )
        Spacer(Modifier.height(12.dp))

        // প্রগ্রেস কার্ড
        WaterCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                WaterProgressRing(
                    progress = state.progress,
                    centerTop = formatMl(state.consumedMl),
                    centerBottom = "of ${formatMl(state.goalMl)}"
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    if (state.remainingMl == 0) "Goal reached. Great job!"
                    else "${formatMl(state.remainingMl)} to go",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WaterPrimaryButton(
                    text = "Add ${state.glassSizeMl} ml",
                    onClick = { onAddWater(state.glassSizeMl) },
                    icon = Icons.Outlined.Add,
                    modifier = Modifier.weight(1f)
                )
                WaterSecondaryButton(
                    text = "Custom",
                    onClick = onAddCustomClick,
                    icon = Icons.Outlined.Edit,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // পরবর্তী রিমাইন্ডার
        Spacer(Modifier.height(16.dp))
        WaterCard {
            WaterSettingRow(
                icon = Icons.Outlined.Schedule,
                title = "Next reminder",
                subtitle = state.nextReminderLabel ?: "No more reminders today"
            )
        }

        // স্ট্যাট টাইল
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WaterStatTile(
                icon = Icons.Outlined.LocalFireDepartment,
                value = "${state.streakDays} day streak",
                label = "Keep it going",
                modifier = Modifier.weight(1f)
            )
            WaterStatTile(
                icon = Icons.Outlined.Flag,
                value = formatMl(state.goalMl),
                label = "Daily goal",
                modifier = Modifier.weight(1f)
            )
        }

        // আজকের লগ
        Spacer(Modifier.height(20.dp))
        WaterSectionLabel("Today's log")
        Spacer(Modifier.height(8.dp))
        WaterCard {
            if (state.logs.isEmpty()) {
                Text(
                    "Nothing logged yet. Tap Add to record your first glass.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            } else {
                state.logs.forEach { entry ->
                    WaterLogItem(entry = entry, onDelete = onDeleteLog)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@LightDarkPreview
@Composable
private fun WaterReminderDashboardScreenPreview() {
    PhoneMentorTheme {
        WaterReminderDashboardScreen(
            state = sampleDashboardState,
            onBack = {}, onSettingsClick = {}, onAddWater = {}, onAddCustomClick = {}, onDeleteLog = {}
        )
    }
}

@LightDarkPreview
@Composable
private fun WaterReminderDashboardEmptyPreview() {
    PhoneMentorTheme {
        WaterReminderDashboardScreen(
            state = WaterReminderDashboardUiState(),
            onBack = {}, onSettingsClick = {}, onAddWater = {}, onAddCustomClick = {}, onDeleteLog = {}
        )
    }
}