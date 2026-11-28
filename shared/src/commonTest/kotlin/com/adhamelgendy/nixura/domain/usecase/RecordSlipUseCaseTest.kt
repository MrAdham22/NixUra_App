package com.adhamelgendy.nixura.domain.usecase

import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.model.Habit
import com.adhamelgendy.nixura.domain.model.HabitEvent
import com.adhamelgendy.nixura.domain.model.HabitEventType
import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.model.TrackingSnapshot
import com.adhamelgendy.nixura.domain.money.HabitCost
import com.adhamelgendy.nixura.domain.relapse.SlipSituation
import com.adhamelgendy.nixura.domain.repository.HabitTrackingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

/** The numbers are read before the slip is saved: once saved, the counter is back at 0. */
class RecordSlipUseCaseTest {
    private val hour = 3_600_000L
    private val now = 1_000 * 24 * hour
    private val clock = object : Clock { override fun nowEpochMillis() = now }

    private class Repo(val item: HabitTracking) : HabitTrackingRepository {
        val recorded = mutableListOf<Pair<Long, Long>>()
        override fun observeActiveHabitTracking(): Flow<List<HabitTracking>> = flowOf(listOf(item))
        override suspend fun recordRelapse(habitId: Long, atEpochMillis: Long) { recorded += habitId to atEpochMillis }
        override suspend fun createHabitAndStartTracking(name: String, startAtEpochMillis: Long, colorArgb: Long?, cost: HabitCost?, hideNameOutside: Boolean) = error("unused")
        override suspend fun updateHabit(habitId: Long, name: String, colorArgb: Long?, hideNameOutside: Boolean) = error("unused")
        override suspend fun setHideNameOutside(habitId: Long, hidden: Boolean) = error("unused")
        override suspend fun updateCost(habitId: Long, cost: HabitCost?) = error("unused")
        override suspend fun archiveHabit(habitId: Long, atEpochMillis: Long) = error("unused")
    }

    private fun relapse(hoursAgo: Long) = HabitEvent(hoursAgo, 3, HabitEventType.RELAPSE, now - hoursAgo * hour)

    @Test
    fun readsTheEndedStreakThenRecords() = runTest {
        val repo = Repo(HabitTracking(Habit(3, "Smoking", 0), listOf(relapse(30), relapse(100), relapse(400)), TrackingSnapshot(now - 30 * hour, 30 * hour, 72 * hour)))
        val slip = RecordSlipUseCase(repo, RecordRelapseUseCase(repo), clock)(3).getOrThrow()
        assertEquals("Smoking", slip.habitName)
        assertEquals(30.hours, slip.facts.endedStreak)
        assertEquals(72.hours, slip.facts.best)
        assertEquals(3, slip.facts.earlierRelapses)
        // 30 h and 100 h ago are inside the week, 400 h ago is not, plus this one.
        assertEquals(3, slip.facts.lastSevenDays)
        assertEquals(SlipSituation.FREQUENT, slip.facts.situation)
        assertEquals(listOf(3L to now), repo.recorded)
    }

    @Test
    fun anUnknownHabitRecordsNothing() = runTest {
        val repo = Repo(HabitTracking(Habit(3, "Smoking", 0), emptyList(), TrackingSnapshot(now, 0, 0)))
        assertTrue(RecordSlipUseCase(repo, RecordRelapseUseCase(repo), clock)(99).isFailure)
        assertTrue(repo.recorded.isEmpty())
    }
}
