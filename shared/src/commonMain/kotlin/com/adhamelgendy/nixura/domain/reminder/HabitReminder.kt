package com.adhamelgendy.nixura.domain.reminder

import com.adhamelgendy.nixura.domain.model.GoodHabit
import com.adhamelgendy.nixura.domain.theme.HabitTheme
import com.adhamelgendy.nixura.domain.time.DayCalculator

/**
 * A good habit's reminder choices, stored with the habit (Room `good_habits`, synced with it).
 *
 * @param enabled `null` = the user never chose: reminders are on ([HabitReminderRules.isOnByDefault]).
 * @param timeMinutes unused since v12 (repeating reminders); kept so older synced records stay readable.
 * @param windowStartMinutes / [windowEndMinutes] the hours reminders may come in, both as times of day. An end at or
 *   before the start is on the next day (14:00 to 02:00). `null` = 09:00 to 21:00.
 * @param intervalMinutes the time between reminders. `null` = the default for the habit's type.
 * @param pausedUntilEpochMillis no reminders for this habit before this moment ("Pause for today", "Pause for 1 week").
 * @param timesMinutes set times of day (v14, minutes after midnight). Not empty = "At set times": the habit is
 *   reminded at exactly these times (until today's goal is met) instead of every [intervalMinutes] inside the window.
 */
data class HabitReminderSettings(
    val enabled: Boolean? = null,
    val timeMinutes: Int? = null,
    val windowStartMinutes: Int? = null,
    val windowEndMinutes: Int? = null,
    val pausedUntilEpochMillis: Long? = null,
    val intervalMinutes: Int? = null,
    val timesMinutes: List<Int> = emptyList(),
)

/** How a habit is reminded. Derived from the habit, never stored. */
enum class ReminderStrategy {
    /** Theme PRAYER with 5 a day: ~10 min after each prayer starts, for the next unmarked prayer. Needs a location. */
    PRAYER,

    /** Theme WATER, daily, no set times: every interval (2 h) inside the window, only while behind pace. */
    WATER,

    /**
     * Any other daily habit: from the window's start, then every interval after the last log, until today's goal is met.
     * With set times ([HabitReminderRules.setTimesOf]): at those times instead.
     */
    DAILY_TIME,

    /** A weekly habit: like daily, on the days the week's goal is still due, until done that day. */
    WEEKLY_TIME,
}

/** The rules and defaults of good-habit reminders. Pure, unit-tested. */
object HabitReminderRules {
    const val PRAYERS_PER_DAY = 5

    /** Minutes after a prayer's start time: never before it starts, early enough to still be useful. */
    const val PRAYER_OFFSET_MINUTES = 10
    const val PRAYER_SNOOZE_MINUTES = 15

    const val WINDOW_START_MINUTES = 9 * 60
    const val WINDOW_END_MINUTES = 21 * 60

    /** The shortest window the sheet allows; a closer end or start moves to this far away. */
    const val MIN_WINDOW_MINUTES = 2 * 60
    const val WATER_INTERVAL_MINUTES = 120
    const val WATER_MAX_PER_DAY = 6

    /** Every 5 h for any habit but water and prayer, until the user picks another (owner decision 2026-12-10). */
    const val DEFAULT_INTERVAL_MINUTES = 5 * 60
    const val MIN_INTERVAL_MINUTES = 60
    const val MAX_INTERVAL_MINUTES = 12 * 60

    /** A habit never gets more than this many repeating reminders in one day, whatever its interval. */
    const val MAX_PER_DAY = 12
    const val SNOOZE_MINUTES = 60

    /** A water reminder moves to stay this far from the other good-habit reminders. Nothing is dropped for being close. */
    const val MIN_GAP_MINUTES = 30

    fun strategyOf(habit: GoodHabit): ReminderStrategy = when {
        habit.isWeekly -> ReminderStrategy.WEEKLY_TIME
        habit.theme == HabitTheme.PRAYER && habit.dailyTarget == PRAYERS_PER_DAY -> ReminderStrategy.PRAYER
        // Set times win over water's pacing ("water at 10, 2 and 6"); turning them off brings the pacing back.
        habit.theme == HabitTheme.WATER && cleanTimes(habit.reminder.timesMinutes).isEmpty() -> ReminderStrategy.WATER
        else -> ReminderStrategy.DAILY_TIME
    }

    /** Every habit is reminded until the user turns it off (owner decision 2026-12-10). */
    @Suppress("UNUSED_PARAMETER")
    fun isOnByDefault(habit: GoodHabit): Boolean = true

    /** The user's choice, or the default for this kind of habit. */
    fun isEnabled(habit: GoodHabit): Boolean = habit.reminder.enabled ?: isOnByDefault(habit)

    /** True for the habits whose reminders repeat on an interval the user picks (all but prayer). */
    fun hasInterval(habit: GoodHabit): Boolean = strategyOf(habit) != ReminderStrategy.PRAYER

    fun defaultIntervalOf(habit: GoodHabit): Int =
        if (strategyOf(habit) == ReminderStrategy.WATER) WATER_INTERVAL_MINUTES else DEFAULT_INTERVAL_MINUTES

    /** True for the habits that can be reminded at set times instead of an interval: all but prayer (it follows the prayers). */
    fun canUseSetTimes(habit: GoodHabit): Boolean = strategyOf(habit) != ReminderStrategy.PRAYER

    /** The habit's set times of day, earliest first; empty = reminded every interval inside the window. */
    fun setTimesOf(habit: GoodHabit): List<Int> = if (canUseSetTimes(habit)) cleanTimes(habit.reminder.timesMinutes) else emptyList()

    /** Real times of day only, each once, earliest first, at most [MAX_PER_DAY]. */
    fun cleanTimes(times: List<Int>): List<Int> = times.filter { it in 0 until MINUTES_PER_DAY }.distinct().sorted().take(MAX_PER_DAY)

    /**
     * [count] set times spread evenly over [window], its start and end included, to the nearest 5 minutes:
     * 4 in 09:00 to 21:00 = 09:00, 13:00, 17:00, 21:00. One = the window's start. At most [MAX_PER_DAY].
     */
    fun spreadTimes(count: Int, window: IntRange = WINDOW_START_MINUTES..WINDOW_END_MINUTES): List<Int> {
        val n = count.coerceIn(1, MAX_PER_DAY)
        if (n == 1) return listOf(window.first % MINUTES_PER_DAY)
        val length = window.last - window.first
        return cleanTimes((0 until n).map { i -> roundTo5(window.first + length * i / (n - 1)) % MINUTES_PER_DAY })
    }

    private fun roundTo5(minutes: Int): Int = (minutes + 2) / 5 * 5

    /** The picked interval, or the default for this kind of habit. */
    fun intervalOf(habit: GoodHabit): Int =
        habit.reminder.intervalMinutes?.takeIf { it in MIN_INTERVAL_MINUTES..MAX_INTERVAL_MINUTES } ?: defaultIntervalOf(habit)

    /** One hour more or less, kept between 1 h and 12 h. */
    fun stepInterval(minutes: Int, hours: Int): Int =
        (minutes + hours * 60).coerceIn(MIN_INTERVAL_MINUTES, MAX_INTERVAL_MINUTES)

    /**
     * The reminder window in minutes after the local midnight it starts on. Its end is past 24:00 when the window
     * passes midnight (14:00 to 02:00 is `840..1560`). Falls back to the default when the stored one is not a real window.
     */
    fun windowOf(habit: GoodHabit): IntRange =
        windowBetween(
            habit.reminder.windowStartMinutes ?: WINDOW_START_MINUTES,
            habit.reminder.windowEndMinutes ?: WINDOW_END_MINUTES,
        ) ?: (WINDOW_START_MINUTES..WINDOW_END_MINUTES)

    private fun windowBetween(start: Int, end: Int): IntRange? {
        if (start !in 0 until MINUTES_PER_DAY || end !in 0..MINUTES_PER_DAY || start == end) return null
        val last = if (end < start) end + MINUTES_PER_DAY else end
        return if (last - start >= MIN_WINDOW_MINUTES) start..last else null
    }

    /** The times of day to store after the user picks "From". An end that is too close moves, visibly, to 2 h later. */
    fun windowStartingAt(window: IntRange, start: Int): Pair<Int, Int> {
        val end = window.last % MINUTES_PER_DAY
        return if (windowBetween(start, end) != null) start to end else start to (start + MIN_WINDOW_MINUTES) % MINUTES_PER_DAY
    }

    /** The times of day to store after the user picks "Until". A start that is too close moves, visibly, to 2 h earlier. */
    fun windowEndingAt(window: IntRange, end: Int): Pair<Int, Int> =
        if (windowBetween(window.first, end) != null) {
            window.first to end
        } else {
            (end - MIN_WINDOW_MINUTES + MINUTES_PER_DAY) % MINUTES_PER_DAY to end
        }

    /** True when the window is too long for water every [interval], so its [WATER_MAX_PER_DAY] are spread out instead. */
    fun isSpreadOut(window: IntRange, interval: Int = WATER_INTERVAL_MINUTES): Boolean =
        window.last - window.first > WATER_MAX_PER_DAY * interval

    /** When water may remind, before moving away from other habits: every [interval], or [WATER_MAX_PER_DAY] spread to the end. */
    fun waterSlotsOf(window: IntRange, interval: Int = WATER_INTERVAL_MINUTES): List<Int> {
        val length = window.last - window.first
        return (1..WATER_MAX_PER_DAY)
            .map { n -> window.first + if (isSpreadOut(window, interval)) length * n / WATER_MAX_PER_DAY else n * interval }
            .filter { it <= window.last }
    }

    /**
     * The repeating reminders of a daily or weekly habit, in minutes after the window's day starts (may pass 24:00):
     * from [fromMinute] (the window's start, or the last log plus the interval), every [interval], up to the window's end.
     */
    fun repeatingSlots(window: IntRange, interval: Int, fromMinute: Int = window.first): List<Int> =
        generateSequence(maxOf(fromMinute, window.first)) { it + interval }
            .takeWhile { it <= window.last }
            .take(MAX_PER_DAY)
            .toList()

    /**
     * How many reminders fit in one day of a daily habit's window when that is fewer than its daily goal, else `null`.
     * The sheet shows it, so a slip like 12:00 PM to 2:00 PM for drops every 4 h is seen at once.
     */
    fun tooFewFit(habit: GoodHabit): Int? {
        if (strategyOf(habit) != ReminderStrategy.DAILY_TIME || setTimesOf(habit).isNotEmpty()) return null
        return repeatingSlots(windowOf(habit), intervalOf(habit)).size.takeIf { it < habit.dailyTarget }
    }

    /** How far past midnight [habit]'s reminders of one day reach, in minutes; negative when they all end before it. */
    private fun minutesPastMidnight(habit: GoodHabit): Int = when (strategyOf(habit)) {
        ReminderStrategy.PRAYER -> -1
        else -> if (setTimesOf(habit).isNotEmpty()) -1 else windowOf(habit).last - MINUTES_PER_DAY
    }

    /**
     * The day whose reminders [atMillis] belongs to: after midnight, until a late window is over, still the day
     * before. Any other time: the calendar day.
     *
     * @param graceMinutes for answering a reminder (a button, a snooze), which happens after it came. It never reaches
     *   into that habit's next day of reminders.
     */
    fun reminderDayOf(habit: GoodHabit, days: DayCalculator, atMillis: Long, graceMinutes: Int = 0): Long {
        val day = days.dayIndexOf(atMillis)
        val past = minutesPastMidnight(habit)
        if (past < 0) return day
        val until = minOf(past + graceMinutes, windowOf(habit).first - 1)
        return if (days.millisOfDay(atMillis) <= until * MILLIS_PER_MINUTE) day - 1 else day
    }

    /** When "Pause for today" ([count] = 1) or "for 1 week" (7) ends: not before that day's last reminder is over. */
    fun pauseEndOf(habit: GoodHabit, days: DayCalculator, nowMillis: Long, count: Int): Long {
        val midnight = days.startOfDayMillis(reminderDayOf(habit, days, nowMillis) + count)
        val past = minutesPastMidnight(habit)
        return if (past >= 0) midnight + (past + 1) * MILLIS_PER_MINUTE else midnight
    }

    /** True when [habit] is paused at [atMillis]. */
    fun isPausedAt(habit: GoodHabit, atMillis: Long): Boolean = (habit.reminder.pausedUntilEpochMillis ?: Long.MIN_VALUE) > atMillis

    /**
     * How many glasses should be done by [minuteOfDay] to stay on pace: the goal spread evenly over the window,
     * rounded down (so the first slot never nags for a fraction of a glass).
     */
    fun waterExpectedBy(target: Int, window: IntRange, minuteOfDay: Int): Int {
        if (minuteOfDay <= window.first) return 0
        if (minuteOfDay >= window.last) return target
        return (target.toLong() * (minuteOfDay - window.first) / (window.last - window.first)).toInt()
    }

    private const val MINUTES_PER_DAY = 24 * 60
    private const val MILLIS_PER_MINUTE = 60_000L
}
