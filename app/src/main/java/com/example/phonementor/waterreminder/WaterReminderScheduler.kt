package com.example.phonementor.waterreminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object WaterReminderScheduler {

    private const val REQUEST_CODE_REMINDER = 2001
    private const val MINUTES_PER_DAY = 24 * 60

    fun isValidSchedule(wakeMinutes: Int, sleepMinutes: Int, intervalMinutes: Int): Boolean {
        return wakeMinutes in 0 until MINUTES_PER_DAY &&
            sleepMinutes in 0 until MINUTES_PER_DAY &&
            wakeMinutes != sleepMinutes &&
            intervalMinutes > 0
    }

    /**
     * Returns true when [minuteOfDay] falls inside the user's sleep window.
     * Supports both daytime-awake schedules (wake < sleep) and overnight-awake schedules (sleep < wake).
     */
    fun isInSleepWindow(minuteOfDay: Int, wakeMinutes: Int, sleepMinutes: Int): Boolean {
        if (wakeMinutes == sleepMinutes) return false
        return if (wakeMinutes < sleepMinutes) {
            minuteOfDay < wakeMinutes || minuteOfDay >= sleepMinutes
        } else {
            minuteOfDay in sleepMinutes until wakeMinutes
        }
    }

    /**
     * Computes the next reminder timestamp in epoch milliseconds outside sleep hours.
     * Returns null if the schedule parameters are invalid.
     */
    fun computeNextTriggerEpochMs(
        nowEpochMs: Long,
        wakeMinutes: Int,
        sleepMinutes: Int,
        intervalMinutes: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long? {
        if (!isValidSchedule(wakeMinutes, sleepMinutes, intervalMinutes)) return null

        val nowZdt = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId)
        val nowMinuteOfDay = nowZdt.hour * 60 + nowZdt.minute

        if (isInSleepWindow(nowMinuteOfDay, wakeMinutes, sleepMinutes)) {
            return nextWakeDateTime(nowZdt, wakeMinutes, zoneId).toInstant().toEpochMilli()
        }

        val candidateZdt = nowZdt.plusMinutes(intervalMinutes.toLong())
        val candidateMinuteOfDay = candidateZdt.hour * 60 + candidateZdt.minute
        val crossedIntoSleep = isInSleepWindow(candidateMinuteOfDay, wakeMinutes, sleepMinutes) ||
            crossedSleepBoundary(nowZdt, candidateZdt, wakeMinutes, sleepMinutes)

        val targetZdt = if (crossedIntoSleep) {
            nextWakeDateTime(nowZdt, wakeMinutes, zoneId)
        } else {
            candidateZdt
        }
        return targetZdt.toInstant().toEpochMilli()
    }

    private fun crossedSleepBoundary(
        startZdt: ZonedDateTime,
        endZdt: ZonedDateTime,
        wakeMinutes: Int,
        sleepMinutes: Int
    ): Boolean {
        val sleepTime = LocalTime.of(sleepMinutes / 60, sleepMinutes % 60)
        val sleepToday = startZdt.toLocalDate().atTime(sleepTime).atZone(startZdt.zone)
        val sleepNext = if (sleepToday.isAfter(startZdt)) {
            sleepToday
        } else {
            sleepToday.plusDays(1)
        }
        val startMin = startZdt.hour * 60 + startZdt.minute
        return !isInSleepWindow(startMin, wakeMinutes, sleepMinutes) && !sleepNext.isAfter(endZdt)
    }

    private fun nextWakeDateTime(
        nowZdt: ZonedDateTime,
        wakeMinutes: Int,
        zoneId: ZoneId
    ): ZonedDateTime {
        val wakeTime = LocalTime.of(wakeMinutes / 60, wakeMinutes % 60)
        val todayWake = nowZdt.toLocalDate().atTime(wakeTime).atZone(zoneId)
        return if (todayWake.isAfter(nowZdt)) {
            todayWake
        } else {
            nowZdt.toLocalDate().plusDays(1).atTime(wakeTime).atZone(zoneId)
        }
    }

    fun scheduleNext(
        context: Context,
        config: WaterReminderConfig,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Long? {
        if (!config.setupCompleted || !config.remindersEnabled) {
            cancel(context)
            return null
        }

        val triggerAtMs = computeNextTriggerEpochMs(
            nowEpochMs = nowEpochMs,
            wakeMinutes = config.wakeMinutes,
            sleepMinutes = config.sleepMinutes,
            intervalMinutes = config.intervalMinutes
        ) ?: run {
            cancel(context)
            return null
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = reminderPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMs,
            pendingIntent
        )
        return triggerAtMs
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(reminderPendingIntent(context))
    }

    fun formatNextReminderLabel(
        remindersEnabled: Boolean,
        nextReminderEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        if (!remindersEnabled) return "Reminders paused"
        if (nextReminderEpochMs <= 0L) return "Not scheduled"

        val triggerZdt = Instant.ofEpochMilli(nextReminderEpochMs).atZone(zoneId)
        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        val timeText = triggerZdt.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault()))

        return when (triggerZdt.toLocalDate()) {
            today -> timeText
            today.plusDays(1) -> "Tomorrow, $timeText"
            else -> triggerZdt.format(DateTimeFormatter.ofPattern("EEE, hh:mm a", Locale.getDefault()))
        }
    }

    private fun reminderPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WaterReminderReceiver::class.java).apply {
            action = WaterReminderReceiver.ACTION_WATER_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
