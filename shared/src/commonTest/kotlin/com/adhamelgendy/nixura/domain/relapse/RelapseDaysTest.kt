package com.adhamelgendy.nixura.domain.relapse

import com.adhamelgendy.nixura.domain.time.CivilCalendar
import com.adhamelgendy.nixura.domain.time.DayCalculator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RelapseDaysTest {

    private val cairo = DayCalculator { 2 * HOUR } // UTC+2
    private val relapses = RelapseDays(cairo)

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int) = cairo.epochMillisOf(year, month, day, hour, minute)
    private fun dayOf(year: Int, month: Int, day: Int) = CivilCalendar.dayIndexFromCivil(year, month, day)

    @Test
    fun groupsSlipsByLocalDayEarliestFirst() {
        val late = at(2026, 12, 10, 22, 15)
        val early = at(2026, 12, 10, 8, 5)
        val other = at(2026, 12, 3, 13, 0)

        val byDay = relapses.byDay(listOf(late, other, early)) // newest-first order from the UI does not matter

        assertEquals(setOf(dayOf(2026, 12, 10), dayOf(2026, 12, 3)), byDay.keys)
        assertEquals(listOf(SlipMoment(early, 8 * 60 + 5), SlipMoment(late, 22 * 60 + 15)), byDay[dayOf(2026, 12, 10)])
    }

    @Test
    fun usesTheLocalDayNotTheUtcDay() {
        // 00:30 local on 11 Dec is still 10 Dec in UTC.
        val justAfterMidnight = at(2026, 12, 11, 0, 30)

        val byDay = relapses.byDay(listOf(justAfterMidnight))

        assertEquals(30, byDay.getValue(dayOf(2026, 12, 11)).single().minuteOfDay)
    }

    @Test
    fun countsOnlyTheShownMonth() {
        val byDay = relapses.byDay(
            listOf(at(2026, 11, 30, 23, 0), at(2026, 12, 1, 9, 0), at(2026, 12, 1, 18, 0), at(2026, 12, 31, 23, 59), at(2027, 1, 1, 0, 1)),
        )

        assertEquals(3, relapses.countInMonth(byDay, dayOf(2026, 12, 1), CivilCalendar.monthLength(2026, 12)))
    }

    @Test
    fun noSlipsMeansAnEmptyMap() {
        assertTrue(relapses.byDay(emptyList()).isEmpty())
    }

    private companion object {
        const val HOUR = 3_600_000L
    }
}
