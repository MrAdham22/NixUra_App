package com.adhamelgendy.nixura.domain.coach.ai

import com.adhamelgendy.nixura.domain.coach.HabitCategory
import kotlin.time.Duration

/**
 * The extra things the AI coach is told about a habit, worked out from the app's own data and catalog so the AI
 * can be specific without guessing: where the user is on the habit's usual timeline, and when slips tend to happen.
 * Pure and deterministic.
 */
object AiHabitInsights {
    /** Where [elapsed] falls on [category]'s milestones: the last one reached, the next one and how far away it is. */
    data class Stage(val reached: String?, val next: String?, val nextInHours: Long?)

    fun stage(category: HabitCategory, elapsed: Duration): Stage {
        val milestones = category.milestones.sortedBy { it.after }
        val reached = milestones.lastOrNull { it.after <= elapsed }
        val next = milestones.firstOrNull { it.after > elapsed }
        return Stage(reached?.title, next?.title, next?.let { (it.after - elapsed).inWholeHours })
    }

    /**
     * The part of the day most slips happen in ("morning", "afternoon", "evening" or "night"), from the local
     * minute of day of each relapse. Null until there are at least [MIN_SLIPS] slips and one part holds more than
     * half of them, so one bad night (or a tie) is never called a pattern.
     */
    fun slipTime(relapseMinutesOfDay: List<Int>): String? {
        if (relapseMinutesOfDay.size < MIN_SLIPS) return null
        val (part, count) = relapseMinutesOfDay.groupingBy(::partOfDay).eachCount().maxBy { it.value }
        return part.takeIf { count * 2 > relapseMinutesOfDay.size }
    }

    private fun partOfDay(minuteOfDay: Int): String = when (minuteOfDay / 60) {
        in 5..11 -> "morning"
        in 12..16 -> "afternoon"
        in 17..21 -> "evening"
        else -> "night"
    }

    private const val MIN_SLIPS = 2
}
