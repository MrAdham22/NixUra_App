package com.adhamelgendy.nixura.domain.event

import com.adhamelgendy.nixura.domain.model.Event
import com.adhamelgendy.nixura.domain.model.EventCategory
import com.adhamelgendy.nixura.domain.time.CivilCalendar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EventTimelineBuilderTest {
    private val day = 24L * 60 * 60 * 1000
    private val dayIndexOf: (Long) -> Long = { it.floorDiv(day) } // UTC days are enough here
    private val today = CivilCalendar.dayIndexFromCivil(2026, 12, 12)
    private val now = today * day + 15 * 3_600_000L // 15:00

    private fun event(id: Long, daysAhead: Long, hour: Int = 9) =
        Event(id, "E$id", EventCategory.OTHER, (today + daysAhead) * day + hour * 3_600_000L, emptyList(), 0L)

    @Test
    fun nextEventLeadsAndTheRestAreGrouped() {
        val events = listOf(event(5, 34), event(1, 4), event(2, 6), event(3, 18), event(4, 19), event(9, -2))
        val timeline = EventTimelineBuilder.build(events, now, dayIndexOf)
        assertEquals(1L, timeline.next?.id)
        assertEquals(
            listOf(EventGroup.THIS_WEEK to listOf(2L), EventGroup.THIS_MONTH to listOf(3L, 4L), EventGroup.LATER to listOf(5L)),
            timeline.later.map { (g, list) -> g to list.map { it.id } },
        )
        assertEquals(listOf(9L), timeline.past.map { it.id })
    }

    @Test
    fun anEventEarlierTodayIsPast() {
        val timeline = EventTimelineBuilder.build(listOf(event(1, 0, hour = 9)), now, dayIndexOf)
        assertNull(timeline.next)
        assertEquals(1, timeline.past.size)
    }

    @Test
    fun nextMonthWithinSixDaysIsStillThisWeek() {
        val dec29 = CivilCalendar.dayIndexFromCivil(2026, 12, 29)
        assertEquals(EventGroup.THIS_WEEK, EventTimelineBuilder.groupOf(dec29 + 4, dec29))
        assertEquals(EventGroup.LATER, EventTimelineBuilder.groupOf(dec29 + 7, dec29))
    }

    @Test
    fun daysToGoCountsCalendarDays() {
        assertEquals(1L, EventTimelineBuilder.daysToGo((today + 1) * day + 60_000, now, dayIndexOf))
        assertEquals(0L, EventTimelineBuilder.daysToGo(now + 60_000, now, dayIndexOf))
    }

    @Test
    fun theYearShowsOnlyOutsideThisYear() {
        assertFalse(EventTimelineBuilder.showsYear(event(1, 18).targetAtEpochMillis, now, dayIndexOf))
        assertTrue(EventTimelineBuilder.showsYear(event(1, 34).targetAtEpochMillis, now, dayIndexOf))
    }
}
