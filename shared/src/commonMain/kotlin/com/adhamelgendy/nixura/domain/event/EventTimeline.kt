package com.adhamelgendy.nixura.domain.event

import com.adhamelgendy.nixura.domain.model.Event
import com.adhamelgendy.nixura.domain.time.CivilCalendar

/** Where an upcoming event after the next one sits in the Events list. */
enum class EventGroup { THIS_WEEK, THIS_MONTH, LATER }

/** The Events list in reading order: the next event, the later ones in groups, and the past ones (newest first). */
data class EventTimeline(
    val next: Event?,
    val later: List<Pair<EventGroup, List<Event>>>,
    val past: List<Event>,
)

/** Splits events by calendar day (local day indexes come from the caller's `DayCalculator`). Pure, no clock. */
object EventTimelineBuilder {

    fun build(events: List<Event>, nowEpochMillis: Long, dayIndexOf: (Long) -> Long): EventTimeline {
        val upcoming = events.filter { it.targetAtEpochMillis > nowEpochMillis }.sortedBy { it.targetAtEpochMillis }
        val past = events.filter { it.targetAtEpochMillis <= nowEpochMillis }.sortedByDescending { it.targetAtEpochMillis }
        val today = dayIndexOf(nowEpochMillis)
        val later = upcoming.drop(1)
            .groupBy { groupOf(dayIndexOf(it.targetAtEpochMillis), today) }
            .toList()
            .sortedBy { it.first.ordinal }
        return EventTimeline(upcoming.firstOrNull(), later, past)
    }

    /** Within the next 6 days: this week; later in the same calendar month: this month; otherwise later. */
    fun groupOf(dayIndex: Long, todayIndex: Long): EventGroup {
        if (dayIndex - todayIndex <= 6) return EventGroup.THIS_WEEK
        val day = CivilCalendar.civilFromDayIndex(dayIndex)
        val now = CivilCalendar.civilFromDayIndex(todayIndex)
        return if (day.year == now.year && day.month == now.month) EventGroup.THIS_MONTH else EventGroup.LATER
    }

    /** Whole calendar days from today to the event's day (0 = today). */
    fun daysToGo(targetEpochMillis: Long, nowEpochMillis: Long, dayIndexOf: (Long) -> Long): Long =
        (dayIndexOf(targetEpochMillis) - dayIndexOf(nowEpochMillis)).coerceAtLeast(0)

    /** Dates in the current year drop the year. */
    fun showsYear(targetEpochMillis: Long, nowEpochMillis: Long, dayIndexOf: (Long) -> Long): Boolean =
        CivilCalendar.civilFromDayIndex(dayIndexOf(targetEpochMillis)).year != CivilCalendar.civilFromDayIndex(dayIndexOf(nowEpochMillis)).year
}
