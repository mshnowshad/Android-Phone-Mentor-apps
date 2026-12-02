// ============================================================================
// ফাইল: WaterReminderUiState.kt
// উদ্দেশ্য: Water Reminder ফিচারের সব UI State ডেটা ক্লাস এক জায়গায় রাখা।
// নোট: এখানে কোনো ব্যাকএন্ড লজিক (DataStore/WorkManager/Repository) নেই।
//       পরে ViewModel থেকে এই State গুলো Screen-এ পাঠানো হবে।
// সময় সংরক্ষণ: "মধ্যরাত থেকে কত মিনিট" (০..১৪৩৯) হিসেবে, যেমন ৭:০০ AM = 420।
// ============================================================================
package com.example.phonementor.waterreminder

/** ইউজারের নির্বাচনযোগ্য অপশনগুলোর তালিকা (Setup ও Settings উভয় স্ক্রিনে ব্যবহৃত) */
object WaterOptions {
    val glassSizesMl = listOf(150, 250, 330, 500)
    val intervalsMinutes = listOf(30, 60, 90, 120)
    const val GOAL_STEP_ML = 250
    const val GOAL_MIN_ML = 500
    const val GOAL_MAX_ML = 6000
}

/** আজকের পানের একটি লগ এন্ট্রি */
data class WaterLogEntry(
    val id: Long,
    val timeLabel: String,
    val amountMl: Int
)

/** প্রথমবার সেটআপ স্ক্রিনের State */
data class WaterReminderSetupUiState(
    val dailyGoalMl: Int = 2000,
    val glassSizeMl: Int = 250,
    val wakeMinutes: Int = 7 * 60,
    val sleepMinutes: Int = 22 * 60,
    val intervalMinutes: Int = 90
) {
    /** দিনে আনুমানিক কতবার রিমাইন্ডার আসবে */
    val reminderCount: Int
        get() {
            if (intervalMinutes <= 0 || wakeMinutes == sleepMinutes) return 0
            val awakeMinutes = if (sleepMinutes > wakeMinutes) {
                sleepMinutes - wakeMinutes
            } else {
                (24 * 60 - wakeMinutes) + sleepMinutes
            }
            return (awakeMinutes / intervalMinutes).coerceAtLeast(0)
        }
}

/** ড্যাশবোর্ড স্ক্রিনের State */
data class WaterReminderDashboardUiState(
    val consumedMl: Int = 0,
    val goalMl: Int = 2000,
    val glassSizeMl: Int = 250,
    val nextReminderLabel: String? = null,
    val streakDays: Int = 0,
    val logs: List<WaterLogEntry> = emptyList()
) {
    val progress: Float
        get() = if (goalMl <= 0) 0f else (consumedMl.toFloat() / goalMl).coerceIn(0f, 1f)
    val remainingMl: Int
        get() = (goalMl - consumedMl).coerceAtLeast(0)
}

/** সেটিংস স্ক্রিনের State */
data class WaterReminderSettingsUiState(
    val remindersEnabled: Boolean = true,
    val dailyGoalMl: Int = 2000,
    val glassSizeMl: Int = 250,
    val wakeMinutes: Int = 7 * 60,
    val sleepMinutes: Int = 22 * 60,
    val intervalMinutes: Int = 90,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true
)

/** মিনিটকে "07:00 AM" ফরম্যাটে রূপান্তর */
fun formatMinutes(totalMinutes: Int): String {
    val h24 = (totalMinutes / 60) % 24
    val m = totalMinutes % 60
    val amPm = if (h24 < 12) "AM" else "PM"
    val h12 = if (h24 % 12 == 0) 12 else h24 % 12
    return "%02d:%02d %s".format(h12, m, amPm)
}

/** মিলিলিটারকে "1,250 ml" ফরম্যাটে রূপান্তর */
fun formatMl(ml: Int): String = "%,d ml".format(ml)

/** শুধু Preview-এর জন্য নমুনা ডেটা */
internal val sampleDashboardState = WaterReminderDashboardUiState(
    consumedMl = 1250,
    goalMl = 2000,
    glassSizeMl = 250,
    nextReminderLabel = "02:30 PM",
    streakDays = 3,
    logs = listOf(
        WaterLogEntry(1, "08:10 AM", 250),
        WaterLogEntry(2, "10:05 AM", 500),
        WaterLogEntry(3, "12:40 PM", 250),
        WaterLogEntry(4, "01:55 PM", 250)
    )
)