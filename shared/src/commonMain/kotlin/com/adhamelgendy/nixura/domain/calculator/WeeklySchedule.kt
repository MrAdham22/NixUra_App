package com.adhamelgendy.nixura.domain.calculator

/**
 * Which days of the week a weekly good habit is **due** ("3 days a week" → about every other day), shared by the
 * reminder planner and the habit card, so the notification and the card always say the same thing.
 *
 * Pure and deterministic. Weeks run Saturday to Friday ([WeeklyGoalCalculator]); a day counts once however many times
 * it was logged; in the week the habit was created the goal is [WeeklyGoalCalculator.goalFor]'s smaller one.
 *
 * ## Automatic days (the default, [pickedDays] `null`)
 * The days still needed are spread evenly over the days left, recalculated from the real state:
 * - At the start (the week's first day, or the day the habit was created) the `goal` due days are that day and the
 *   ones evenly after it: day + ⌊k·open/goal⌋ for k = 0..goal−1. 3 of 7 → Sat, Mon, Wed; 2 of 7 → Sat, Tue; 7 → every day.
 * - Doing it on a due day changes nothing: the next due day stays where it was. So a plan the user follows never
 *   moves, and the card's "next one Monday" on Saturday is still Monday on Sunday.
 * - The plan is **re-spread** only when the week goes differently, from that day (the anchor) over the days after it:
 *   with `r` days still needed and `L` days left after the anchor, anchor + ⌊k·(L+1)/(r+1)⌋ for k = 1..r.
 *   - A due day was missed: the anchor is that day, and the days left come closer together (3 a week, Monday missed
 *     after Saturday: Tuesday and Thursday).
 *   - Done on a day that was not due: the anchor is that day, and the next ones move further (done Saturday and
 *     Sunday: only Wednesday is left).
 * - Every day of the week is replayed in order from the logs, so the answer depends on the logs only, never on when
 *   the plan was asked for.
 *
 * ## Picked days ([pickedDays], the habit's "Advanced" setting)
 * Due on the picked weekdays only, from today on, while the goal is open and reachable.
 *
 * ## Always
 * - Today already done → today is not due. Goal met → nothing is due for the rest of the week.
 * - Out of reach (more days needed than days left) → nothing is due: no hopeless reminders.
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

        /** The goal can no longer be met this week: silent until the next one. */
        OUT_OF_REACH,
    }

    /**
     * The week as seen on [today].
     *
     * @param goal days needed this week (smaller in the week the habit was created).
     * @param done days done this week, today included.
     * @param remaining `goal - done`, at least 0.
     * @param daysLeft days still open to do it: the days left in the week from today, without today when it is done.
     * @param dueDays the due days from today to the week's end (today included when due), in order.
     * @param isBehind the reminder uses the catch-up wording. Precisely: the goal is still open and reachable, a due
     *   day earlier this week went undone, and at most one spare day is left (`remaining >= daysLeft - 1`,
     *   `remaining >= 1`). Thursday with 1 of 3 done (Monday was due and missed) → 2 left, 2 days to go → behind.
     *   A 7-days-a-week habit is not "behind" on Saturday just because it has no spare day: nothing was missed yet.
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
        var due = if (pickedDays != null) (first..weekEnd).filter { WeekDays.contains(pickedDays, it) } else frontLoaded(first, weekEnd, goal)
        var doneSoFar = 0
        var missedDue = false
        val last = if (doneToday) today else today - 1
        for (day in first..last) {
            val wasDue = day in due
            val wasDone = doneOn(day)
            if (wasDone) doneSoFar++
            if (wasDue && !wasDone) missedDue = true
            due = when {
                pickedDays != null || (wasDue && wasDone) -> due - day // on plan (or picked days): nothing moves
                wasDue || wasDone -> respread(anchor = day, weekEnd, needed = goal - doneSoFar) // missed, or an extra day
                else -> due // a rest day
            }
        }

        val status: Status
        val dueDays: List<Long>
        when {
            remaining == 0 -> {
                status = Status.GOAL_MET
                dueDays = emptyList()
            }
            remaining > daysLeft -> {
                status = Status.OUT_OF_REACH
                dueDays = emptyList()
            }
            else -> {
                dueDays = due.filter { it >= openFrom }
                status = when {
                    doneToday -> Status.DONE_TODAY
                    today in dueDays -> Status.DUE_TODAY
                    else -> Status.REST_DAY
                }
            }
        }
        val behind = status != Status.GOAL_MET && status != Status.OUT_OF_REACH &&
            missedDue && remaining >= 1 && remaining >= daysLeft - 1
        return WeekPlan(today, status, goal, done, remaining, daysLeft, dueDays, behind)
    }

    /** [goal] days from [from] to [weekEnd], starting on [from] and evenly spread (3 of 7 → 0, 2, 4). */
    private fun frontLoaded(from: Long, weekEnd: Long, goal: Int): List<Long> {
        val open = (weekEnd - from + 1).toInt()
        if (goal <= 0 || goal > open) return emptyList()
        return (0 until goal).map { k -> from + (k.toLong() * open) / goal }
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
