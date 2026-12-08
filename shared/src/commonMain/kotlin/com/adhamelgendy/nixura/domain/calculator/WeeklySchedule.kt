package com.adhamelgendy.nixura.domain.calculator

/**
 * Which days of the week a weekly good habit is **due** ("3 days a week"), shared by the reminder planner and the
 * habit card, so the notification and the card always say the same thing. Owner rules of 2026-12-08: remind every
 * day until it is done, rest days only count from a day it was done, and a week that can no longer be finished is
 * still reminded every day (doing some is better than nothing).
 *
 * Pure and deterministic. Weeks run Saturday to Friday ([WeeklyGoalCalculator]); a day counts once however many times
 * it was logged; in the week the habit was created the goal is [WeeklyGoalCalculator.goalFor]'s smaller one. Every
 * day of the week is replayed in order from the logs, so the answer depends on the logs only.
 *
 * ## Automatic days (the default, [pickedDays] `null`)
 * - **Every day until it is done.** The week (or the habit's first day) starts with every day due.
 * - **Rest days count from the day it was done.** When it is done on a day the plan did not ask for (the first time
 *   this week, or an extra day), the `r` days still needed are spread over the `L` days after it:
 *   day + ⌊k·(L+1)/(r+1)⌋ for k = 1..r. 3 a week, first done Saturday → Monday and Wednesday; first done Tuesday →
 *   Wednesday and Thursday.
 * - Done on a due day: nothing moves, so a plan the user follows never shifts.
 * - **A due day missed** (after the first time): every day is due again until it is done, then the rest days are
 *   spread again from that day.
 *
 * ## Picked days ([pickedDays], the habit's "Pick the days myself")
 * Due on the picked weekdays. When a picked day passes undone, the next day is due too, once, as a heads-up
 * ([WeekPlan.isHeadsUp]: "yesterday slipped by, keep the week on track"), even when it is not a picked day.
 *
 * ## Always
 * - Today already done → today is not due. Goal met → nothing is due for the rest of the week.
 * - **The goal can no longer be met** (more days needed than days left) → every day left is due
 *   ([WeekPlan.isLost]), with encouraging words and no numbers.
 */
object WeeklySchedule {

    /** What [plan] says about today. */
    enum class Status {
        /** Today is a due day and not done yet. */
        DUE_TODAY,

        /** Done today, the week's goal still open. */
        DONE_TODAY,

        /** Not due today, not done: a calm day. [WeekPlan.nextDueDay] says when the next one is. */
        REST_DAY,

        /** The week's goal is met: nothing more this week. */
        GOAL_MET,
    }

    /**
     * The week as seen on [today].
     *
     * @param goal days needed this week (smaller in the week the habit was created).
     * @param done days done this week, today included.
     * @param remaining `goal - done`, at least 0.
     * @param daysLeft days still open to do it: the days left in the week from today, without today when it is done.
     * @param dueDays the due days from today to the week's end (today included when due), in order.
     * @param isBehind the reminder uses the catch-up wording: the goal is still reachable, a due day earlier this week
     *   went undone, and at most one spare day is left (`remaining >= daysLeft - 1`, `remaining >= 1`).
     * @param isLost the goal can no longer be met this week: every day left is due, with encouraging words.
     * @param isHeadsUp picked days only: today is due because the picked day before it went undone.
     */
    data class WeekPlan(
        val today: Long,
        val status: Status,
        val goal: Int,
        val done: Int,
        val remaining: Int,
        val daysLeft: Int,
        val dueDays: List<Long>,
        val isBehind: Boolean,
        val isLost: Boolean = false,
        val isHeadsUp: Boolean = false,
    ) {
        /** The first due day after today (`null` when there is none this week). */
        val nextDueDay: Long? get() = dueDays.firstOrNull { it > today }

        fun isDue(day: Long): Boolean = day in dueDays
    }

    /**
     * @param weeklyTarget the habit's "days a week" (1..7).
     * @param createdDay the local day the habit was created.
     * @param counts day → times logged (only days with a log matter; later days than [today] are ignored).
     * @param pickedDays [WeekDays] bits of the picked weekdays, or `null` for automatic days.
     */
    fun plan(weeklyTarget: Int, createdDay: Long, counts: Map<Long, Int>, today: Long, pickedDays: Int? = null): WeekPlan {
        val weekStart = WeeklyGoalCalculator.weekStartOf(today)
        val weekEnd = weekStart + WeeklyGoalCalculator.DAYS_IN_WEEK - 1
        val goal = WeeklyGoalCalculator.goalFor(weekStart, weeklyTarget, createdDay)
        val first = maxOf(weekStart, createdDay)
        fun doneOn(day: Long) = day in first..today && (counts[day] ?: 0) > 0
        val doneToday = doneOn(today)
        val done = WeeklyGoalCalculator.doneDays(counts, weekStart, today, createdDay)
        val remaining = (goal - done).coerceAtLeast(0)
        val openFrom = if (doneToday) today + 1 else today
        val daysLeft = (weekEnd - openFrom + 1).coerceAtLeast(0).toInt()

        // Replay the week day by day up to today (today too when it is done), as each day saw it.
        var everyDay = pickedDays == null // automatic days start with every day due, until it is done
        var due = if (pickedDays != null) (first..weekEnd).filter { WeekDays.contains(pickedDays, it) } else emptyList()
        var headsUpDay: Long? = null
        var doneSoFar = 0
        var missedDue = false
        val last = if (doneToday) today else today - 1
        for (day in first..last) {
            val wasDue = everyDay || day in due
            val wasDone = doneOn(day)
            if (wasDone) doneSoFar++
            if (wasDue && !wasDone) missedDue = true
            if (pickedDays != null) {
                due = due - day
                if (WeekDays.contains(pickedDays, day) && !wasDone) headsUpDay = day + 1
            } else when {
                wasDone && wasDue && !everyDay -> due = due - day // on plan: nothing moves
                wasDone -> { // first time this week, an extra day, or done after a miss: rest days count from here
                    everyDay = false
                    due = respread(anchor = day, weekEnd, needed = goal - doneSoFar)
                }
                wasDue -> everyDay = true // a due day missed: every day until it is done
                else -> Unit // a rest day
            }
        }

        val open = (openFrom..weekEnd).toList()
        val lost = remaining > daysLeft
        val dueDays = when {
            remaining == 0 -> emptyList()
            lost || everyDay -> open
            else -> (due + listOfNotNull(headsUpDay)).filter { it >= openFrom }.distinct().sorted()
        }
        val status = when {
            remaining == 0 -> Status.GOAL_MET
            doneToday -> Status.DONE_TODAY
            today in dueDays -> Status.DUE_TODAY
            else -> Status.REST_DAY
        }
        val reachable = remaining > 0 && !lost
        val behind = reachable && missedDue && remaining >= daysLeft - 1
        val headsUp = reachable && pickedDays != null && status == Status.DUE_TODAY && headsUpDay == today
        return WeekPlan(today, status, goal, done, remaining, daysLeft, dueDays, behind, isLost = remaining > 0 && lost, isHeadsUp = headsUp)
    }

    /**
     * [needed] days after [anchor], evenly spaced with the anchor as point 0 of `needed + 1`. Distinct and by
     * [weekEnd] whenever it is reachable; empty when it is not (out of reach) or nothing is needed.
     */
    private fun respread(anchor: Long, weekEnd: Long, needed: Int): List<Long> {
        val left = weekEnd - anchor // days after the anchor
        if (needed <= 0 || needed > left) return emptyList()
        return (1..needed).map { k -> anchor + (k.toLong() * (left + 1)) / (needed + 1) }
    }
}

/**
 * A set of weekdays as bits, in the app's week order: bit 0 = Saturday, 1 = Sunday … 6 = Friday. This is how the
 * weekly habit's picked days are stored (`good_habits.weekly_days`; `null` = automatic days).
 */
object WeekDays {
    const val ALL = 0b111_1111

    /** 0 = Saturday … 6 = Friday. */
    fun positionOf(day: Long): Int = (day - WeeklyGoalCalculator.weekStartOf(day)).toInt()

    fun contains(mask: Int, day: Long): Boolean = mask and (1 shl positionOf(day)) != 0

    fun count(mask: Int): Int = (mask and ALL).countOneBits()

    fun toggle(mask: Int, position: Int): Int = mask xor (1 shl position)

    fun has(mask: Int, position: Int): Boolean = mask and (1 shl position) != 0

    /** A stored value made safe: only the 7 day bits, and `null` when no day is left (back to automatic). */
    fun sanitize(mask: Int?): Int? = mask?.and(ALL)?.takeIf { it != 0 }
}
