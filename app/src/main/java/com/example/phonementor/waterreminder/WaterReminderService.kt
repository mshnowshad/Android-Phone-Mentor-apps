package com.example.phonementor.waterreminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class WaterReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val preferences = WaterReminderPreferences(applicationContext)
        val config = preferences.getConfig()

        if (!config.setupCompleted || !config.remindersEnabled) {
            WaterReminderService.cancel(applicationContext)
            preferences.setNextReminderEpochMs(0L)
            return Result.success()
        }

        val nowMs = System.currentTimeMillis()
        val nowZdt = Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault())
        val nowMinuteOfDay = nowZdt.hour * 60 + nowZdt.minute
        val isSleeping = WaterReminderScheduler.isInSleepWindow(
            minuteOfDay = nowMinuteOfDay,
            wakeMinutes = config.wakeMinutes,
            sleepMinutes = config.sleepMinutes
        )

        if (!isSleeping) {
            WaterReminderNotificationHelper.showReminderNotification(
                context = applicationContext,
                soundEnabled = config.soundEnabled,
                vibrationEnabled = config.vibrationEnabled
            )
        }

        val nextTriggerMs = WaterReminderService.scheduleNext(
            context = applicationContext,
            config = config,
            nowEpochMs = nowMs
        ) ?: 0L
        preferences.setNextReminderEpochMs(nextTriggerMs)

        return Result.success()
    }
}

object WaterReminderService {

    const val UNIQUE_WORK_NAME = "water_reminder_work"

    fun scheduleNext(
        context: Context,
        config: WaterReminderConfig,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Long? {
        // Ensure no legacy AlarmManager schedule remains active.
        WaterReminderScheduler.cancel(context)

        if (!config.setupCompleted || !config.remindersEnabled) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
            return null
        }

        val triggerAtMs = WaterReminderScheduler.computeNextTriggerEpochMs(
            nowEpochMs = nowEpochMs,
            wakeMinutes = config.wakeMinutes,
            sleepMinutes = config.sleepMinutes,
            intervalMinutes = config.intervalMinutes
        ) ?: run {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
            return null
        }

        val delayMs = (triggerAtMs - nowEpochMs).coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<WaterReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .addTag(UNIQUE_WORK_NAME)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
        return triggerAtMs
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        WaterReminderScheduler.cancel(context)
    }
}
