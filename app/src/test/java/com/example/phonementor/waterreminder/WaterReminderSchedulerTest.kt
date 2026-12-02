package com.example.phonementor.waterreminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class WaterReminderSchedulerTest {

    private val zone = ZoneId.of("UTC")

    private fun epoch(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun sleepWindow_daytimeSchedule_blocksBeforeWakeAndAfterSleep() {
        val wake = 7 * 60
        val sleep = 22 * 60

        assertTrue(WaterReminderScheduler.isInSleepWindow(6 * 60 + 59, wake, sleep))
        assertFalse(WaterReminderScheduler.isInSleepWindow(7 * 60, wake, sleep))
        assertFalse(WaterReminderScheduler.isInSleepWindow(21 * 60 + 59, wake, sleep))
        assertTrue(WaterReminderScheduler.isInSleepWindow(22 * 60, wake, sleep))
        assertTrue(WaterReminderScheduler.isInSleepWindow(1 * 60, wake, sleep))
    }

    @Test
    fun sleepWindow_overnightAwakeSchedule_handlesMidnightCrossing() {
        val wake = 9 * 60
        val sleep = 2 * 60 // Awake 09:00 -> 02:00 next day, sleep 02:00 -> 09:00

        assertFalse(WaterReminderScheduler.isInSleepWindow(23 * 60 + 30, wake, sleep))
        assertFalse(WaterReminderScheduler.isInSleepWindow(1 * 60 + 30, wake, sleep))
        assertTrue(WaterReminderScheduler.isInSleepWindow(2 * 60, wake, sleep))
        assertTrue(WaterReminderScheduler.isInSleepWindow(8 * 60 + 59, wake, sleep))
        assertFalse(WaterReminderScheduler.isInSleepWindow(9 * 60, wake, sleep))
    }

    @Test
    fun nextTrigger_duringAwakeHours_schedulesAtInterval() {
        val now = epoch(2026, 12, 2, 10, 0)
        val expected = epoch(2026, 12, 2, 11, 30)

        val actual = WaterReminderScheduler.computeNextTriggerEpochMs(
            nowEpochMs = now,
            wakeMinutes = 7 * 60,
            sleepMinutes = 22 * 60,
            intervalMinutes = 90,
            zoneId = zone
        )

        assertEquals(expected, actual)
    }

    @Test
    fun nextTrigger_crossingIntoSleep_resumesAtNextWakeTime() {
        val now = epoch(2026, 12, 2, 21, 0)
        val expected = epoch(2026, 12, 3, 7, 0)

        val actual = WaterReminderScheduler.computeNextTriggerEpochMs(
            nowEpochMs = now,
            wakeMinutes = 7 * 60,
            sleepMinutes = 22 * 60,
            intervalMinutes = 90,
            zoneId = zone
        )

        assertEquals(expected, actual)
    }

    @Test
    fun nextTrigger_overnightScheduleBeforeMidnight_crossesMidnightCleanly() {
        val now = epoch(2026, 12, 2, 23, 0)
        val expected = epoch(2026, 12, 3, 0, 30)

        val actual = WaterReminderScheduler.computeNextTriggerEpochMs(
            nowEpochMs = now,
            wakeMinutes = 9 * 60,
            sleepMinutes = 2 * 60,
            intervalMinutes = 90,
            zoneId = zone
        )

        assertEquals(expected, actual)
    }

    @Test
    fun nextTrigger_duringEarlyMorningSleep_resumesSameMorningAtWakeTime() {
        val now = epoch(2026, 12, 2, 3, 0)
        val expected = epoch(2026, 12, 2, 7, 0)

        val actual = WaterReminderScheduler.computeNextTriggerEpochMs(
            nowEpochMs = now,
            wakeMinutes = 7 * 60,
            sleepMinutes = 22 * 60,
            intervalMinutes = 60,
            zoneId = zone
        )

        assertEquals(expected, actual)
    }

    @Test
    fun nextTrigger_invalidWhenWakeEqualsSleep_returnsNull() {
        val actual = WaterReminderScheduler.computeNextTriggerEpochMs(
            nowEpochMs = epoch(2026, 12, 2, 10, 0),
            wakeMinutes = 7 * 60,
            sleepMinutes = 7 * 60,
            intervalMinutes = 60,
            zoneId = zone
        )

        assertNull(actual)
    }

    @Test
    fun setupUiState_reminderCount_supportsOvernightAwakeWindow() {
        val state = WaterReminderSetupUiState(
            wakeMinutes = 9 * 60,
            sleepMinutes = 1 * 60, // 16 hours awake
            intervalMinutes = 120
        )

        assertEquals(8, state.reminderCount)
    }
}
