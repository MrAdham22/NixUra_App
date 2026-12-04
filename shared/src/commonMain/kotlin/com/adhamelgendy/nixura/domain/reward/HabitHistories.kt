package com.adhamelgendy.nixura.domain.reward

import com.adhamelgendy.nixura.domain.calculator.WeeklyGoalCalculator
import com.adhamelgendy.nixura.domain.model.GoodHabitWithLogs
import com.adhamelgendy.nixura.domain.model.HabitEvent
import com.adhamelgendy.nixura.domain.model.HabitEventType

/**
 * Turns each kind of habit into a [HabitHistory], so [RewardRules] is written once for all of them. A new kind of
 * habit only needs a new function here. Days are local day indexes (see `DayCalculator`).
 */
object HabitHistories {
    private const val DAY_MILLIS = 86_400_000L

    /** Quit habit: each clean period (tracking start or slip, to the next slip or now) is a run of whole 24 h days. */
    fun quit(events: List<HabitEvent>, nowMillis: Long, dayOf: (Long) -> Long): HabitHistory {
        val periods = mutableListOf<LongRange>()
        var start: Long? = null
        events.sortedWith(compareBy(HabitEvent::occurredAtEpochMillis, HabitEvent::id)).forEach { event ->
            val at = event.occurredAtEpochMillis
            when (event.type) {
                HabitEventType.TRACKING_START -> start = at
                // Like TrackingStateCalculator: a slip ends the period and starts the next; one before any start is ignored.
                HabitEventType.RELAPSE -> start?.let { from -> periods += from..at; start = at }
            }
        }
        start?.let { periods += it..maxOf(it, nowMillis) }
        val runs = periods.map { p -> StreakRun((1..(p.last - p.first) / DAY_MILLIS).map { dayOf(p.first + it * DAY_MILLIS) }) }
        return HabitHistory(runs, runs.flatMap { it.unitDays }, if (start != null) runs.last().units else 0)
    }

    /** Daily good habit: runs of days in a row on which the day's target was reached. */
    fun goodDaily(item: GoodHabitWithLogs, today: Long): HabitHistory {
        val target = item.habit.dailyTarget.coerceAtLeast(1)
        val done = item.logs.filter { it.count >= target }.map { it.dayIndex }.filter { it <= today }.sorted()
        val runs = consecutive(done, step = 1)
        val current = runs.lastOrNull()?.takeIf { it.unitDays.last() >= today - 1 }?.units ?: 0
        return HabitHistory(runs, done, current)
    }

    /** Weekly good habit: runs of weeks in a row whose goal was met; every day done is a star. */
    fun goodWeekly(item: GoodHabitWithLogs, weeklyTarget: Int, today: Long, createdDay: Long): HabitHistory {
        val w = WeeklyGoalCalculator
        val counts = item.logs.associate { it.dayIndex to it.count }
        val thisWeek = w.weekStartOf(today)
        val metWeeks = generateSequence(w.weekStartOf(createdDay)) { it + w.DAYS_IN_WEEK }
            .takeWhile { it <= thisWeek }
            .filter { w.weekMet(counts, weeklyTarget, it, today, createdDay) }
            .toList()
        // A week counts on its last day, or today while it is still running.
        val runs = consecutive(metWeeks, step = w.DAYS_IN_WEEK.toLong()).map { run -> StreakRun(run.unitDays.map { minOf(it + 6, today) }) }
        val stars = counts.filter { (day, count) -> count > 0 && day in createdDay..today }.keys.sorted()
        return HabitHistory(runs, stars, w.currentStreakWeeks(counts, weeklyTarget, today, createdDay))
    }

    private fun consecutive(sorted: List<Long>, step: Long): List<StreakRun> = buildList {
        var run = mutableListOf<Long>()
        sorted.forEach { day ->
            if (run.isNotEmpty() && day != run.last() + step) { add(StreakRun(run)); run = mutableListOf() }
            run += day
        }
        if (run.isNotEmpty()) add(StreakRun(run))
    }
}
