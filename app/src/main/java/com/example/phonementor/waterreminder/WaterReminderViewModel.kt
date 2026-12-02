package com.example.phonementor.waterreminder

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WaterReminderHostUiState(
    val isLoaded: Boolean = false,
    val setupCompleted: Boolean = false,
    val setupState: WaterReminderSetupUiState = WaterReminderSetupUiState(),
    val dashboardState: WaterReminderDashboardUiState = WaterReminderDashboardUiState(),
    val settingsState: WaterReminderSettingsUiState = WaterReminderSettingsUiState()
)

class WaterReminderViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferences = WaterReminderPreferences(appContext)
    private val setupDraft = MutableStateFlow(WaterReminderSetupUiState())

    val uiState: StateFlow<WaterReminderHostUiState> = combine(
        preferences.configFlow,
        setupDraft
    ) { config, draft ->
        WaterReminderHostUiState(
            isLoaded = true,
            setupCompleted = config.setupCompleted,
            setupState = draft,
            dashboardState = WaterReminderDashboardUiState(
                consumedMl = config.logs.sumOf { it.amountMl },
                goalMl = config.dailyGoalMl,
                glassSizeMl = config.glassSizeMl,
                nextReminderLabel = WaterReminderScheduler.formatNextReminderLabel(
                    remindersEnabled = config.remindersEnabled,
                    nextReminderEpochMs = config.nextReminderEpochMs
                ),
                streakDays = config.streakDays,
                logs = config.logs
            ),
            settingsState = WaterReminderSettingsUiState(
                remindersEnabled = config.remindersEnabled,
                dailyGoalMl = config.dailyGoalMl,
                glassSizeMl = config.glassSizeMl,
                wakeMinutes = config.wakeMinutes,
                sleepMinutes = config.sleepMinutes,
                intervalMinutes = config.intervalMinutes,
                soundEnabled = config.soundEnabled,
                vibrationEnabled = config.vibrationEnabled
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = WaterReminderHostUiState()
    )

    init {
        ensureScheduleUpToDate()
    }

    fun ensureScheduleUpToDate() {
        viewModelScope.launch {
            val config = preferences.getConfig()
            if (!config.setupCompleted) return@launch
            if (!config.remindersEnabled) {
                WaterReminderService.cancel(appContext)
                if (config.nextReminderEpochMs != 0L) {
                    preferences.setNextReminderEpochMs(0L)
                }
                return@launch
            }
            val nowMs = System.currentTimeMillis()
            if (config.nextReminderEpochMs <= nowMs) {
                val nextMs = WaterReminderService.scheduleNext(appContext, config, nowMs) ?: 0L
                preferences.setNextReminderEpochMs(nextMs)
            }
        }
    }

    fun updateSetupGoal(goalMl: Int) {
        val clamped = goalMl.coerceIn(WaterOptions.GOAL_MIN_ML, WaterOptions.GOAL_MAX_ML)
        setupDraft.update { it.copy(dailyGoalMl = clamped) }
    }

    fun updateSetupGlassSize(glassSizeMl: Int) {
        if (glassSizeMl <= 0) return
        setupDraft.update { it.copy(glassSizeMl = glassSizeMl) }
    }

    fun updateSetupInterval(intervalMinutes: Int) {
        if (intervalMinutes <= 0) return
        setupDraft.update { it.copy(intervalMinutes = intervalMinutes) }
    }

    fun updateSetupWakeMinutes(wakeMinutes: Int): Boolean {
        val current = setupDraft.value
        if (wakeMinutes !in 0 until 24 * 60 || wakeMinutes == current.sleepMinutes) {
            return false
        }
        setupDraft.update { it.copy(wakeMinutes = wakeMinutes) }
        return true
    }

    fun updateSetupSleepMinutes(sleepMinutes: Int): Boolean {
        val current = setupDraft.value
        if (sleepMinutes !in 0 until 24 * 60 || sleepMinutes == current.wakeMinutes) {
            return false
        }
        setupDraft.update { it.copy(sleepMinutes = sleepMinutes) }
        return true
    }

    fun completeSetup(enableReminders: Boolean = true) {
        val draft = setupDraft.value
        if (!WaterReminderScheduler.isValidSchedule(
                draft.wakeMinutes,
                draft.sleepMinutes,
                draft.intervalMinutes
            )
        ) {
            return
        }

        viewModelScope.launch {
            WaterReminderNotificationHelper.ensureNotificationChannel(appContext)
            val tempConfig = WaterReminderConfig(
                setupCompleted = true,
                remindersEnabled = enableReminders,
                dailyGoalMl = draft.dailyGoalMl,
                glassSizeMl = draft.glassSizeMl,
                wakeMinutes = draft.wakeMinutes,
                sleepMinutes = draft.sleepMinutes,
                intervalMinutes = draft.intervalMinutes
            )
            val nextMs = if (enableReminders) {
                WaterReminderService.scheduleNext(appContext, tempConfig) ?: 0L
            } else {
                WaterReminderService.cancel(appContext)
                0L
            }

            preferences.completeSetup(
                dailyGoalMl = draft.dailyGoalMl.coerceIn(WaterOptions.GOAL_MIN_ML, WaterOptions.GOAL_MAX_ML),
                glassSizeMl = draft.glassSizeMl,
                wakeMinutes = draft.wakeMinutes,
                sleepMinutes = draft.sleepMinutes,
                intervalMinutes = draft.intervalMinutes,
                nextReminderEpochMs = nextMs
            )
            if (!enableReminders) {
                preferences.updateSettings(remindersEnabled = false, nextReminderEpochMs = 0L)
            }
        }
    }

    fun addWater(amountMl: Int) {
        if (amountMl <= 0) return
        val timeLabel = LocalTime.now().format(DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault()))
        viewModelScope.launch {
            preferences.addWaterLog(amountMl = amountMl, timeLabel = timeLabel)
        }
    }

    fun deleteLog(logId: Long) {
        viewModelScope.launch {
            preferences.deleteWaterLog(logId)
        }
    }

    fun toggleReminders(enabled: Boolean) {
        viewModelScope.launch {
            val current = preferences.getConfig()
            val updated = current.copy(remindersEnabled = enabled)
            val nextMs = if (enabled) {
                WaterReminderNotificationHelper.ensureNotificationChannel(appContext)
                WaterReminderService.scheduleNext(appContext, updated) ?: 0L
            } else {
                WaterReminderService.cancel(appContext)
                0L
            }
            preferences.updateSettings(
                remindersEnabled = enabled,
                nextReminderEpochMs = nextMs
            )
        }
    }

    fun updateSettingsGoal(goalMl: Int) {
        val clamped = goalMl.coerceIn(WaterOptions.GOAL_MIN_ML, WaterOptions.GOAL_MAX_ML)
        viewModelScope.launch {
            preferences.updateSettings(dailyGoalMl = clamped)
        }
    }

    fun updateSettingsGlassSize(glassSizeMl: Int) {
        if (glassSizeMl <= 0) return
        viewModelScope.launch {
            preferences.updateSettings(glassSizeMl = glassSizeMl)
        }
    }

    fun updateSettingsInterval(intervalMinutes: Int) {
        if (intervalMinutes <= 0) return
        viewModelScope.launch {
            val current = preferences.getConfig()
            val updated = current.copy(intervalMinutes = intervalMinutes)
            val nextMs = if (updated.remindersEnabled) {
                WaterReminderService.scheduleNext(appContext, updated) ?: 0L
            } else {
                0L
            }
            preferences.updateSettings(
                intervalMinutes = intervalMinutes,
                nextReminderEpochMs = nextMs
            )
        }
    }

    fun updateSettingsWakeMinutes(wakeMinutes: Int): Boolean {
        val currentSettings = uiState.value.settingsState
        if (wakeMinutes !in 0 until 24 * 60 || wakeMinutes == currentSettings.sleepMinutes) {
            return false
        }
        viewModelScope.launch {
            val current = preferences.getConfig()
            val updated = current.copy(wakeMinutes = wakeMinutes)
            val nextMs = if (updated.remindersEnabled) {
                WaterReminderService.scheduleNext(appContext, updated) ?: 0L
            } else {
                0L
            }
            preferences.updateSettings(
                wakeMinutes = wakeMinutes,
                nextReminderEpochMs = nextMs
            )
        }
        return true
    }

    fun updateSettingsSleepMinutes(sleepMinutes: Int): Boolean {
        val currentSettings = uiState.value.settingsState
        if (sleepMinutes !in 0 until 24 * 60 || sleepMinutes == currentSettings.wakeMinutes) {
            return false
        }
        viewModelScope.launch {
            val current = preferences.getConfig()
            val updated = current.copy(sleepMinutes = sleepMinutes)
            val nextMs = if (updated.remindersEnabled) {
                WaterReminderService.scheduleNext(appContext, updated) ?: 0L
            } else {
                0L
            }
            preferences.updateSettings(
                sleepMinutes = sleepMinutes,
                nextReminderEpochMs = nextMs
            )
        }
        return true
    }

    fun toggleSound(enabled: Boolean) {
        viewModelScope.launch {
            preferences.updateSettings(soundEnabled = enabled)
        }
    }

    fun toggleVibration(enabled: Boolean) {
        viewModelScope.launch {
            preferences.updateSettings(vibrationEnabled = enabled)
        }
    }

    fun resetTodayLogs() {
        viewModelScope.launch {
            preferences.resetTodayLogs()
        }
    }
}
