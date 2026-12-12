package com.adhamelgendy.nixura.domain.relapse

import com.adhamelgendy.nixura.domain.time.DayCalculator

/** One recorded slip: when it happened and its local minute of the day (for "8:30 PM"). */
data class SlipMoment(val epochMillis: Long, val minuteOfDay: Int)

/** Groups a quit habit's relapse timestamps into local days, for the relapse calendar. */
class RelapseDays(private val days: DayCalculator) {

    /** Local day index → that day's slips, earliest first. Days without a slip are absent. */
    fun byDay(timestamps: List<Long>): Map<Long, List<SlipMoment>> =
        timestamps.sorted()
            .groupBy(days::dayIndexOf)
            .mapValues { (_, list) -> list.map { SlipMoment(it, (days.millisOfDay(it) / MILLIS_PER_MINUTE).toInt()) } }

    /** How many slips fall in the given month. */
    fun countInMonth(byDay: Map<Long, List<SlipMoment>>, firstDay: Long, length: Int): Int =
        byDay.entries.sumOf { (day, slips) -> if (day >= firstDay && day < firstDay + length) slips.size else 0 }

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
