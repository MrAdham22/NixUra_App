package com.adhamelgendy.nixura.domain.calculator

import com.adhamelgendy.nixura.domain.model.GoodHabitWithLogs
import com.adhamelgendy.nixura.domain.model.HabitTracking

/** A score over time: one point per sample day, oldest first; `null` where nothing counted yet. */
data class ScoreTrend(val points: List<Int?>) {
    /** Last counted value minus the first counted value, or `null` with fewer than two counted points. */
    val change: Int? get() {
        val counted = points.filterNotNull()
        return if (counted.size < 2) null else counted.last() - counted.first()
    }
}

/**
 * Rebuilds the Profile's 30-day score history from the data the app already keeps (relapse times and good-habit logs),
 * so nothing new is stored: a quit habit is replayed up to each sample moment, a good habit is scored on each sample day.
 */
object ProfileTrends {
    const val WINDOW_DAYS = 30
    const val STEP_DAYS = 3
    private const val DAY_MILLIS = 86_400_000L

    /** The sample offsets in days before now, oldest first: 30, 27, ... 3, 0. */
    val sampleOffsets: List<Int> = (WINDOW_DAYS downTo 0 step STEP_DAYS).toList()

    fun quit(habits: List<HabitTracking>, nowMillis: Long): ScoreTrend = ScoreTrend(
        sampleOffsets.map { back ->
            val at = nowMillis - back * DAY_MILLIS
            val then = habits.mapNotNull { h ->
                val events = h.events.filter { it.occurredAtEpochMillis <= at }
                if (events.isEmpty()) null else h.copy(events = events, tracking = TrackingStateCalculator.compute(events, at))
            }
            ScoreCalculator.quitScore(then)
        },
    )

    fun discipline(habits: List<GoodHabitWithLogs>, today: Long, createdDayOf: (GoodHabitWithLogs) -> Long): ScoreTrend = ScoreTrend(
        sampleOffsets.map { back ->
            val day = today - back
            ScoreCalculator.disciplineScore(habits.filter { createdDayOf(it) <= day }, day, createdDayOf)
        },
    )

    /** Days since the first habit started, counting today as day 1; 0 with no habits. */
    fun daysWithApp(firstDay: Long?, today: Long): Int = if (firstDay == null) 0 else (today - firstDay + 1).coerceAtLeast(1).toInt()
}
