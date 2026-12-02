package com.example.phonementor.waterreminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

class WaterReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val preferences = WaterReminderPreferences(appContext)
                val config = preferences.getConfig()

                if (!config.setupCompleted || !config.remindersEnabled) {
                    WaterReminderService.cancel(appContext)
                    preferences.setNextReminderEpochMs(0L)
                    return@launch
                }

                val nowMs = System.currentTimeMillis()
                val nowZdt = Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault())
                val nowMinuteOfDay = nowZdt.hour * 60 + nowZdt.minute
                val isSleeping = WaterReminderScheduler.isInSleepWindow(
                    minuteOfDay = nowMinuteOfDay,
                    wakeMinutes = config.wakeMinutes,
                    sleepMinutes = config.sleepMinutes
                )

                if (action == ACTION_WATER_REMINDER && !isSleeping) {
                    WaterReminderNotificationHelper.showReminderNotification(
                        context = appContext,
                        soundEnabled = config.soundEnabled,
                        vibrationEnabled = config.vibrationEnabled
                    )
                }

                val nextMs = WaterReminderService.scheduleNext(appContext, config, nowMs) ?: 0L
                preferences.setNextReminderEpochMs(nextMs)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_WATER_REMINDER = "com.example.phonementor.waterreminder.ACTION_WATER_REMINDER"

        private val SUPPORTED_ACTIONS = setOf(
            ACTION_WATER_REMINDER,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}
