package com.example.phonementor.waterreminder

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDate

private val Context.waterReminderDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "water_reminder_prefs"
)

data class WaterReminderConfig(
    val setupCompleted: Boolean = false,
    val remindersEnabled: Boolean = true,
    val dailyGoalMl: Int = 2000,
    val glassSizeMl: Int = 250,
    val wakeMinutes: Int = 7 * 60,
    val sleepMinutes: Int = 22 * 60,
    val intervalMinutes: Int = 90,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val nextReminderEpochMs: Long = 0L,
    val streakDays: Int = 0,
    val logs: List<WaterLogEntry> = emptyList()
)

class WaterReminderPreferences(private val context: Context) {

    private object Keys {
        val SETUP_COMPLETED = booleanPreferencesKey("setup_completed")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val DAILY_GOAL_ML = intPreferencesKey("daily_goal_ml")
        val GLASS_SIZE_ML = intPreferencesKey("glass_size_ml")
        val WAKE_MINUTES = intPreferencesKey("wake_minutes")
        val SLEEP_MINUTES = intPreferencesKey("sleep_minutes")
        val INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val NEXT_REMINDER_EPOCH_MS = longPreferencesKey("next_reminder_epoch_ms")
        val LOG_DATE_EPOCH_DAY = longPreferencesKey("log_date_epoch_day")
        val LOGS_JSON = stringPreferencesKey("logs_json")
        val NEXT_LOG_ID = longPreferencesKey("next_log_id")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val PREV_STREAK_DAYS = intPreferencesKey("prev_streak_days")
        val LAST_GOAL_COMPLETED_DAY = longPreferencesKey("last_goal_completed_day")
    }

    val configFlow: Flow<WaterReminderConfig> = context.waterReminderDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> prefs.toConfig(todayEpochDay()) }

    suspend fun getConfig(): WaterReminderConfig = configFlow.first()

    suspend fun completeSetup(
        dailyGoalMl: Int,
        glassSizeMl: Int,
        wakeMinutes: Int,
        sleepMinutes: Int,
        intervalMinutes: Int,
        nextReminderEpochMs: Long
    ) {
        context.waterReminderDataStore.edit { prefs ->
            prefs[Keys.SETUP_COMPLETED] = true
            prefs[Keys.REMINDERS_ENABLED] = true
            prefs[Keys.DAILY_GOAL_ML] = dailyGoalMl
            prefs[Keys.GLASS_SIZE_ML] = glassSizeMl
            prefs[Keys.WAKE_MINUTES] = wakeMinutes
            prefs[Keys.SLEEP_MINUTES] = sleepMinutes
            prefs[Keys.INTERVAL_MINUTES] = intervalMinutes
            prefs[Keys.NEXT_REMINDER_EPOCH_MS] = nextReminderEpochMs
            if (prefs[Keys.LOG_DATE_EPOCH_DAY] == null) {
                prefs[Keys.LOG_DATE_EPOCH_DAY] = todayEpochDay()
            }
        }
    }

    suspend fun updateSettings(
        remindersEnabled: Boolean? = null,
        dailyGoalMl: Int? = null,
        glassSizeMl: Int? = null,
        wakeMinutes: Int? = null,
        sleepMinutes: Int? = null,
        intervalMinutes: Int? = null,
        soundEnabled: Boolean? = null,
        vibrationEnabled: Boolean? = null,
        nextReminderEpochMs: Long? = null
    ) {
        context.waterReminderDataStore.edit { prefs ->
            remindersEnabled?.let { prefs[Keys.REMINDERS_ENABLED] = it }
            dailyGoalMl?.let { prefs[Keys.DAILY_GOAL_ML] = it }
            glassSizeMl?.let { prefs[Keys.GLASS_SIZE_ML] = it }
            wakeMinutes?.let { prefs[Keys.WAKE_MINUTES] = it }
            sleepMinutes?.let { prefs[Keys.SLEEP_MINUTES] = it }
            intervalMinutes?.let { prefs[Keys.INTERVAL_MINUTES] = it }
            soundEnabled?.let { prefs[Keys.SOUND_ENABLED] = it }
            vibrationEnabled?.let { prefs[Keys.VIBRATION_ENABLED] = it }
            nextReminderEpochMs?.let { prefs[Keys.NEXT_REMINDER_EPOCH_MS] = it }
        }
    }

    suspend fun setNextReminderEpochMs(epochMs: Long) {
        context.waterReminderDataStore.edit { prefs ->
            prefs[Keys.NEXT_REMINDER_EPOCH_MS] = epochMs
        }
    }

    suspend fun addWaterLog(amountMl: Int, timeLabel: String) {
        if (amountMl <= 0) return
        val today = todayEpochDay()
        context.waterReminderDataStore.edit { prefs ->
            rolloverDayIfNeeded(prefs, today)
            val currentLogs = decodeLogs(prefs[Keys.LOGS_JSON])
            val nextId = prefs[Keys.NEXT_LOG_ID] ?: 1L
            val updatedLogs = listOf(WaterLogEntry(nextId, timeLabel, amountMl)) + currentLogs
            prefs[Keys.NEXT_LOG_ID] = nextId + 1L
            prefs[Keys.LOGS_JSON] = encodeLogs(updatedLogs)
            prefs[Keys.LOG_DATE_EPOCH_DAY] = today

            val goal = prefs[Keys.DAILY_GOAL_ML] ?: 2000
            val totalMl = updatedLogs.sumOf { it.amountMl }
            val lastGoalDay = prefs[Keys.LAST_GOAL_COMPLETED_DAY] ?: -1L
            if (totalMl >= goal && lastGoalDay != today) {
                val prevStreak = prefs[Keys.STREAK_DAYS] ?: 0
                val newStreak = if (lastGoalDay == today - 1L) prevStreak + 1 else 1
                prefs[Keys.PREV_STREAK_DAYS] = prevStreak
                prefs[Keys.STREAK_DAYS] = newStreak
                prefs[Keys.LAST_GOAL_COMPLETED_DAY] = today
            }
        }
    }

    suspend fun deleteWaterLog(logId: Long) {
        val today = todayEpochDay()
        context.waterReminderDataStore.edit { prefs ->
            rolloverDayIfNeeded(prefs, today)
            val updatedLogs = decodeLogs(prefs[Keys.LOGS_JSON]).filterNot { it.id == logId }
            prefs[Keys.LOGS_JSON] = encodeLogs(updatedLogs)

            val goal = prefs[Keys.DAILY_GOAL_ML] ?: 2000
            val totalMl = updatedLogs.sumOf { it.amountMl }
            if (prefs[Keys.LAST_GOAL_COMPLETED_DAY] == today && totalMl < goal) {
                val prevStreak = prefs[Keys.PREV_STREAK_DAYS] ?: 0
                prefs[Keys.STREAK_DAYS] = prevStreak
                prefs[Keys.LAST_GOAL_COMPLETED_DAY] = if (prevStreak > 0) today - 1L else -1L
            }
        }
    }

    suspend fun resetTodayLogs() {
        val today = todayEpochDay()
        context.waterReminderDataStore.edit { prefs ->
            prefs[Keys.LOG_DATE_EPOCH_DAY] = today
            prefs[Keys.LOGS_JSON] = "[]"
            if (prefs[Keys.LAST_GOAL_COMPLETED_DAY] == today) {
                val prevStreak = prefs[Keys.PREV_STREAK_DAYS] ?: 0
                prefs[Keys.STREAK_DAYS] = prevStreak
                prefs[Keys.LAST_GOAL_COMPLETED_DAY] = if (prevStreak > 0) today - 1L else -1L
            }
        }
    }

    private fun rolloverDayIfNeeded(prefs: MutablePreferences, today: Long) {
        val storedDay = prefs[Keys.LOG_DATE_EPOCH_DAY]
        if (storedDay == null) {
            prefs[Keys.LOG_DATE_EPOCH_DAY] = today
            return
        }
        if (storedDay != today) {
            prefs[Keys.LOG_DATE_EPOCH_DAY] = today
            prefs[Keys.LOGS_JSON] = "[]"
            val lastGoalDay = prefs[Keys.LAST_GOAL_COMPLETED_DAY] ?: -1L
            if (lastGoalDay < today - 1L) {
                prefs[Keys.STREAK_DAYS] = 0
                prefs[Keys.PREV_STREAK_DAYS] = 0
            }
        }
    }

    private fun Preferences.toConfig(today: Long): WaterReminderConfig {
        val storedDay = this[Keys.LOG_DATE_EPOCH_DAY]
        val isSameDay = storedDay == null || storedDay == today
        val logs = if (isSameDay) decodeLogs(this[Keys.LOGS_JSON]) else emptyList()
        val lastGoalDay = this[Keys.LAST_GOAL_COMPLETED_DAY] ?: -1L
        val rawStreak = this[Keys.STREAK_DAYS] ?: 0
        val streakDays = if (lastGoalDay >= today - 1L) rawStreak else 0

        return WaterReminderConfig(
            setupCompleted = this[Keys.SETUP_COMPLETED] ?: false,
            remindersEnabled = this[Keys.REMINDERS_ENABLED] ?: true,
            dailyGoalMl = this[Keys.DAILY_GOAL_ML] ?: 2000,
            glassSizeMl = this[Keys.GLASS_SIZE_ML] ?: 250,
            wakeMinutes = this[Keys.WAKE_MINUTES] ?: (7 * 60),
            sleepMinutes = this[Keys.SLEEP_MINUTES] ?: (22 * 60),
            intervalMinutes = this[Keys.INTERVAL_MINUTES] ?: 90,
            soundEnabled = this[Keys.SOUND_ENABLED] ?: true,
            vibrationEnabled = this[Keys.VIBRATION_ENABLED] ?: true,
            nextReminderEpochMs = this[Keys.NEXT_REMINDER_EPOCH_MS] ?: 0L,
            streakDays = streakDays,
            logs = logs
        )
    }

    private fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

    private fun encodeLogs(logs: List<WaterLogEntry>): String {
        val arr = JSONArray()
        logs.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("timeLabel", entry.timeLabel)
                    put("amountMl", entry.amountMl)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeLogs(json: String?): List<WaterLogEntry> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        WaterLogEntry(
                            id = obj.getLong("id"),
                            timeLabel = obj.getString("timeLabel"),
                            amountMl = obj.getInt("amountMl")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
