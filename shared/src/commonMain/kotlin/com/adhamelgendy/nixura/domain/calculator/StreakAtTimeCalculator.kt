package com.adhamelgendy.nixura.domain.calculator

import com.adhamelgendy.nixura.domain.model.Habit
import com.adhamelgendy.nixura.domain.model.HabitTracking

/** The quit habit whose clean streak will be longest at a future moment, and that streak in whole days. */
data class StreakAtTime(val habit: Habit, val days: Long)

/**
 * "By then: 11 days clear of Smoking" on the next event's card. Worked out from the same events as
 * [TrackingStateCalculator]: a streak still running now keeps running until the moment, if nothing slips.
 * In the app only, never outside it (widgets, notifications, shares).
 */
object StreakAtTimeCalculator {
    private const val DAY_MILLIS = 24L * 60 * 60 * 1000

    /** Null when the moment is not in the future, no active quit habit has a running streak, or it would be under a day. */
    fun longestAt(trackings: List<HabitTracking>, atEpochMillis: Long, nowEpochMillis: Long): StreakAtTime? {
        if (atEpochMillis <= nowEpochMillis) return null
        return trackings
            .filterNot { it.habit.isArchived }
            .mapNotNull { item ->
                val start = TrackingStateCalculator.compute(item.events, nowEpochMillis.coerceAtLeast(0)).activePeriodStartEpochMillis
                start?.let { StreakAtTime(item.habit, (atEpochMillis - it).coerceAtLeast(0) / DAY_MILLIS) }
            }
            .maxByOrNull { it.days }
            ?.takeIf { it.days >= 1 }
    }
}
