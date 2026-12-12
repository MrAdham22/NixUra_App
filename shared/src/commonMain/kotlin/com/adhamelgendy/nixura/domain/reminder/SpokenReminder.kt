package com.adhamelgendy.nixura.domain.reminder

import com.adhamelgendy.nixura.domain.reminder.HabitReminderRules.MAX_INTERVAL_MINUTES
import com.adhamelgendy.nixura.domain.reminder.HabitReminderRules.MIN_INTERVAL_MINUTES
import com.adhamelgendy.nixura.domain.reminder.HabitReminderRules.MIN_WINDOW_MINUTES
import com.adhamelgendy.nixura.domain.reminder.HabitReminderRules.WINDOW_END_MINUTES
import com.adhamelgendy.nixura.domain.reminder.HabitReminderRules.WINDOW_START_MINUTES

/**
 * What a user said about a good habit's reminders in a voice note or chat, as the AI heard it. Every part is optional;
 * times are minutes after midnight.
 */
data class SpokenReminder(
    val everyHours: Int? = null,
    val fromMinutes: Int? = null,
    val untilMinutes: Int? = null,
    val atMinutes: List<Int> = emptyList(),
    val timesADay: Int? = null,
)

/**
 * Maps a [SpokenReminder] onto the closest [HabitReminderSettings] the app has (owner decisions 2026-12-12):
 * - times said ("at 3, 6 and 8", already 24-hour from the AI) = those set times;
 * - "N times a day" = N set times spread evenly over the window said (default 09:00 to 21:00), ends included;
 * - otherwise an interval of 1 to 12 hours inside a time window of at least 2 hours.
 * Pure, unit-tested.
 */
object SpokenReminderMapper {
    private const val DAY = 24 * 60

    /** `null` when nothing usable was said: the habit keeps today's defaults. */
    fun settingsFor(spoken: SpokenReminder): HabitReminderSettings? {
        val at = HabitReminderRules.cleanTimes(spoken.atMinutes)
        val from = spoken.fromMinutes?.takeIf { it in 0 until DAY }
        val until = spoken.untilMinutes?.takeIf { it in 0 until DAY }
        if (at.isNotEmpty()) return HabitReminderSettings(enabled = true, timesMinutes = at)
        val times = spoken.timesADay?.takeIf { it >= 1 }
        if (times != null && spoken.everyHours == null) {
            val window = windowOf(from, until, emptyList())
                ?.let { (start, end) -> start..(if (end <= start) end + DAY else end) }
                ?: (WINDOW_START_MINUTES..WINDOW_END_MINUTES)
            return HabitReminderSettings(enabled = true, timesMinutes = HabitReminderRules.spreadTimes(times, window))
        }
        val window = windowOf(from, until, at)
        val interval = intervalOf(spoken, window)
        if (window == null && interval == null) return null
        return HabitReminderSettings(
            enabled = true,
            windowStartMinutes = window?.first,
            windowEndMinutes = window?.second,
            intervalMinutes = interval,
        )
    }

    /** Start and end as times of day: the hours said, else the span of the times said; `null` = the default window. */
    private fun windowOf(from: Int?, until: Int?, at: List<Int>): Pair<Int, Int>? {
        val start = from ?: at.firstOrNull()
        val end = until ?: at.lastOrNull()?.takeIf { from == null }
        if (start == null && end == null) return null
        return fitted(start ?: WINDOW_START_MINUTES, end ?: WINDOW_END_MINUTES, keepEnd = start == null)
    }

    /** A window shorter than 2 h (one time said, "from 8 to 9") grows to 2 h, from its start or back from its end. */
    private fun fitted(start: Int, end: Int, keepEnd: Boolean): Pair<Int, Int> {
        val length = (end - start + DAY) % DAY
        return when {
            length >= MIN_WINDOW_MINUTES -> start to end
            keepEnd -> (end - MIN_WINDOW_MINUTES + DAY) % DAY to end
            else -> start to (start + MIN_WINDOW_MINUTES) % DAY
        }
    }

    private fun intervalOf(spoken: SpokenReminder, window: Pair<Int, Int>?): Int? {
        val hours = spoken.everyHours?.let { it * 60 }
            // "Every 3 hours, 4 times a day": an interval was said, so the count only shapes the window's length.
            ?: spoken.timesADay?.takeIf { it >= 1 }?.let { n ->
                if (n == 1) MAX_INTERVAL_MINUTES else floorToHour(lengthOf(window) / (n - 1))
            }
        return hours?.coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES)
    }

    private fun lengthOf(window: Pair<Int, Int>?): Int {
        val (start, end) = window ?: (WINDOW_START_MINUTES to WINDOW_END_MINUTES)
        return (end - start + DAY) % DAY
    }

    private fun floorToHour(minutes: Int): Int = minutes / 60 * 60
}
