package com.adhamelgendy.nixura.domain.calculator

import com.adhamelgendy.nixura.domain.model.Habit
import com.adhamelgendy.nixura.domain.model.HabitEvent
import com.adhamelgendy.nixura.domain.model.HabitEventType
import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.model.TrackingSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StreakAtTimeCalculatorTest {
    private val day = 24L * 60 * 60 * 1000
    private val now = 100 * day

    private fun tracking(id: Long, vararg events: Pair<HabitEventType, Long>, archived: Boolean = false) = HabitTracking(
        Habit(id, "Habit $id", 0L, archivedAtEpochMillis = if (archived) 1L else null),
        events.mapIndexed { i, (type, at) -> HabitEvent(i.toLong(), id, type, at) },
        TrackingSnapshot(null, 0L, 0L),
    )

    @Test
    fun runningStreakIsCountedUpToTheEvent() {
        val smoking = tracking(1, HabitEventType.TRACKING_START to now - 4 * day)
        val result = StreakAtTimeCalculator.longestAt(listOf(smoking), now + 7 * day, now)
        assertEquals(11L, result?.days)
    }

    @Test
    fun aSlipRestartsFromTheSlip() {
        val habit = tracking(1, HabitEventType.TRACKING_START to now - 50 * day, HabitEventType.RELAPSE to now - 2 * day)
        assertEquals(5L, StreakAtTimeCalculator.longestAt(listOf(habit), now + 3 * day, now)?.days)
    }

    @Test
    fun picksTheHabitWithTheLongestStreakThen() {
        val young = tracking(1, HabitEventType.TRACKING_START to now - 1 * day)
        val old = tracking(2, HabitEventType.TRACKING_START to now - 30 * day)
        assertEquals(2L, StreakAtTimeCalculator.longestAt(listOf(young, old), now + day, now)?.habit?.id)
    }

    @Test
    fun archivedHabitsAndPastEventsAreLeftOut() {
        val archived = tracking(1, HabitEventType.TRACKING_START to now - 30 * day, archived = true)
        assertNull(StreakAtTimeCalculator.longestAt(listOf(archived), now + day, now))
        val active = tracking(2, HabitEventType.TRACKING_START to now - 30 * day)
        assertNull(StreakAtTimeCalculator.longestAt(listOf(active), now - 1, now))
    }

    @Test
    fun underADayIsNotShown() {
        val fresh = tracking(1, HabitEventType.TRACKING_START to now - 60_000)
        assertNull(StreakAtTimeCalculator.longestAt(listOf(fresh), now + 3_600_000, now))
    }
}
