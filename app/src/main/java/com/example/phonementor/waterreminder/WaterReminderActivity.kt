package com.example.phonementor.waterreminder

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import com.example.phonementor.ui.theme.PhoneMentorTheme

class WaterReminderActivity : ComponentActivity() {

    private val viewModel: WaterReminderViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhoneMentorTheme {
                WaterReminderHost(
                    viewModel = viewModel,
                    onExit = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.ensureScheduleUpToDate()
    }
}

private enum class WaterRoute { Setup, Dashboard, Settings }

private enum class TimePickerTarget {
    SetupWake,
    SetupSleep,
    SettingsWake,
    SettingsSleep
}

private enum class PendingNotificationAction {
    CompleteSetup,
    EnableReminders
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WaterReminderHost(
    viewModel: WaterReminderViewModel,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var route by remember { mutableStateOf<WaterRoute?>(null) }
    var activeTimePicker by remember { mutableStateOf<TimePickerTarget?>(null) }
    var showCustomAmountDialog by remember { mutableStateOf(false) }
    var customAmountText by remember { mutableStateOf("") }
    var pendingAction by remember { mutableStateOf<PendingNotificationAction?>(null) }

    LaunchedEffect(uiState.isLoaded, uiState.setupCompleted) {
        if (uiState.isLoaded && route == null) {
            route = if (uiState.setupCompleted) WaterRoute.Dashboard else WaterRoute.Setup
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingAction
        pendingAction = null
        when (action) {
            PendingNotificationAction.CompleteSetup -> {
                if (!granted) {
                    Toast.makeText(
                        context,
                        "Notification permission denied. Enable notifications in Settings to get reminders.",
                        Toast.LENGTH_LONG
                    ).show()
                }
                viewModel.completeSetup(enableReminders = granted)
                route = WaterRoute.Dashboard
            }
            PendingNotificationAction.EnableReminders -> {
                if (granted) {
                    viewModel.toggleReminders(true)
                } else {
                    viewModel.toggleReminders(false)
                    Toast.makeText(
                        context,
                        "Notification permission is required to turn reminders on.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            null -> Unit
        }
    }

    fun requestStartSetup() {
        val setup = uiState.setupState
        if (!WaterReminderScheduler.isValidSchedule(
                setup.wakeMinutes,
                setup.sleepMinutes,
                setup.intervalMinutes
            )
        ) {
            Toast.makeText(
                context,
                "Wake-up and sleep times cannot be the same.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !WaterReminderNotificationHelper.hasNotificationPermission(context)
        ) {
            pendingAction = PendingNotificationAction.CompleteSetup
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.completeSetup(enableReminders = true)
            route = WaterRoute.Dashboard
        }
    }

    fun handleRemindersToggle(enabled: Boolean) {
        if (!enabled) {
            viewModel.toggleReminders(false)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !WaterReminderNotificationHelper.hasNotificationPermission(context)
        ) {
            pendingAction = PendingNotificationAction.EnableReminders
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.toggleReminders(true)
        }
    }

    val currentRoute = route
    if (!uiState.isLoaded || currentRoute == null) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
        return
    }

    BackHandler(enabled = currentRoute == WaterRoute.Settings) {
        route = WaterRoute.Dashboard
    }

    Crossfade(targetState = currentRoute, label = "waterRoute") { current ->
        when (current) {
            WaterRoute.Setup -> WaterReminderSetupScreen(
                state = uiState.setupState,
                onBack = onExit,
                onGoalChange = viewModel::updateSetupGoal,
                onGlassSizeChange = viewModel::updateSetupGlassSize,
                onIntervalChange = viewModel::updateSetupInterval,
                onWakeTimeClick = { activeTimePicker = TimePickerTarget.SetupWake },
                onSleepTimeClick = { activeTimePicker = TimePickerTarget.SetupSleep },
                onStart = { requestStartSetup() }
            )

            WaterRoute.Dashboard -> WaterReminderDashboardScreen(
                state = uiState.dashboardState,
                onBack = onExit,
                onSettingsClick = { route = WaterRoute.Settings },
                onAddWater = viewModel::addWater,
                onAddCustomClick = {
                    customAmountText = ""
                    showCustomAmountDialog = true
                },
                onDeleteLog = viewModel::deleteLog
            )

            WaterRoute.Settings -> WaterReminderSettingsScreen(
                state = uiState.settingsState,
                onBack = { route = WaterRoute.Dashboard },
                onRemindersToggle = ::handleRemindersToggle,
                onGoalChange = viewModel::updateSettingsGoal,
                onGlassSizeChange = viewModel::updateSettingsGlassSize,
                onIntervalChange = viewModel::updateSettingsInterval,
                onWakeTimeClick = { activeTimePicker = TimePickerTarget.SettingsWake },
                onSleepTimeClick = { activeTimePicker = TimePickerTarget.SettingsSleep },
                onSoundToggle = viewModel::toggleSound,
                onVibrationToggle = viewModel::toggleVibration,
                onResetTodayClick = viewModel::resetTodayLogs
            )
        }
    }

    activeTimePicker?.let { target ->
        val initialMinutes = when (target) {
            TimePickerTarget.SetupWake -> uiState.setupState.wakeMinutes
            TimePickerTarget.SetupSleep -> uiState.setupState.sleepMinutes
            TimePickerTarget.SettingsWake -> uiState.settingsState.wakeMinutes
            TimePickerTarget.SettingsSleep -> uiState.settingsState.sleepMinutes
        }
        val pickerState = rememberTimePickerState(
            initialHour = (initialMinutes / 60) % 24,
            initialMinute = initialMinutes % 60,
            is24Hour = false
        )
        val title = when (target) {
            TimePickerTarget.SetupWake, TimePickerTarget.SettingsWake -> "Select wake-up time"
            TimePickerTarget.SetupSleep, TimePickerTarget.SettingsSleep -> "Select sleep time"
        }

        AlertDialog(
            onDismissRequest = { activeTimePicker = null },
            title = { Text(title) },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedMinutes = pickerState.hour * 60 + pickerState.minute
                        val accepted = when (target) {
                            TimePickerTarget.SetupWake -> viewModel.updateSetupWakeMinutes(selectedMinutes)
                            TimePickerTarget.SetupSleep -> viewModel.updateSetupSleepMinutes(selectedMinutes)
                            TimePickerTarget.SettingsWake -> viewModel.updateSettingsWakeMinutes(selectedMinutes)
                            TimePickerTarget.SettingsSleep -> viewModel.updateSettingsSleepMinutes(selectedMinutes)
                        }
                        if (!accepted) {
                            Toast.makeText(
                                context,
                                "Wake-up and sleep times cannot be the same.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            activeTimePicker = null
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeTimePicker = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCustomAmountDialog) {
        AlertDialog(
            onDismissRequest = { showCustomAmountDialog = false },
            title = { Text("Add water") },
            text = {
                OutlinedTextField(
                    value = customAmountText,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { it.isDigit() }) {
                            customAmountText = input
                        }
                    },
                    label = { Text("Amount (ml)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val amount = customAmountText.toIntOrNull()
                        if (amount == null || amount !in 1..5000) {
                            Toast.makeText(
                                context,
                                "Enter an amount between 1 and 5000 ml.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            viewModel.addWater(amount)
                            showCustomAmountDialog = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomAmountDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}