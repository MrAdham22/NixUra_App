package com.adhamelgendy.nixura.domain.review

import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.model.Habit
import com.adhamelgendy.nixura.domain.model.HabitEvent
import com.adhamelgendy.nixura.domain.model.HabitEventType
import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.model.TrackingSnapshot
import com.adhamelgendy.nixura.domain.money.HabitCost
import com.adhamelgendy.nixura.domain.repository.HabitTrackingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReviewPromptTest {
    private val day = 86_400_000L
    private val now = 1_000 * day

    /** Ready to ask: used for 8 days, 5 goals, never asked. */
    private val ready = ReviewPromptState(firstSeenAtEpochMillis = now - 8 * day, goalsReached = 5)

    @Test
    fun asksAfterAWeekAndFiveGoals() {
        assertTrue(ReviewPromptPolicy.shouldAsk(ready, now, lastSlipAtEpochMillis = null))
    }

    @Test
    fun waitsForAWeekOfUse() {
        assertFalse(ReviewPromptPolicy.shouldAsk(ready.copy(firstSeenAtEpochMillis = now - 6 * day), now, null))
    }

    @Test
    fun waitsForFiveGoals() {
        assertFalse(ReviewPromptPolicy.shouldAsk(ready.copy(goalsReached = 4), now, null))
    }

    @Test
    fun staysQuietForThreeDaysAfterASlip() {
        assertFalse(ReviewPromptPolicy.shouldAsk(ready, now, lastSlipAtEpochMillis = now - 2 * day))
        assertTrue(ReviewPromptPolicy.shouldAsk(ready, now, lastSlipAtEpochMillis = now - 4 * day))
    }

    @Test
    fun asksAgainOnlyAfter120DaysAndAtMostThreeTimes() {
        val asked = ready.copy(timesAsked = 1, lastAskedAtEpochMillis = now - 100 * day)
        assertFalse(ReviewPromptPolicy.shouldAsk(asked, now, null))
        assertTrue(ReviewPromptPolicy.shouldAsk(asked.copy(lastAskedAtEpochMillis = now - 121 * day), now, null))
        assertFalse(ReviewPromptPolicy.shouldAsk(asked.copy(timesAsked = 3, lastAskedAtEpochMillis = now - 400 * day), now, null))
    }

    @Test
    fun neverAsksAfterRatingFromSettings() {
        assertFalse(ReviewPromptPolicy.shouldAsk(ready.copy(ratedFromSettings = true), now, null))
    }

    // --- NoteGoalReachedUseCase ---

    private class Prompts(var state: ReviewPromptState) : ReviewPromptRepository {
        override suspend fun load() = state
        override suspend fun save(state: ReviewPromptState) { this.state = state }
    }

    private class Tracking(private val events: List<HabitEvent>) : HabitTrackingRepository {
        override fun observeActiveHabitTracking(): Flow<List<HabitTracking>> = flowOf(
            listOf(HabitTracking(Habit(1, "Smoking", 0), events, TrackingSnapshot(0, 0, 0))),
        )
        override suspend fun recordRelapse(habitId: Long, atEpochMillis: Long) = error("unused")
        override suspend fun createHabitAndStartTracking(name: String, startAtEpochMillis: Long, colorArgb: Long?, cost: HabitCost?, hideNameOutside: Boolean) = error("unused")
        override suspend fun updateHabit(habitId: Long, name: String, colorArgb: Long?, hideNameOutside: Boolean) = error("unused")
        override suspend fun setHideNameOutside(habitId: Long, hidden: Boolean) = error("unused")
        override suspend fun updateCost(habitId: Long, cost: HabitCost?) = error("unused")
        override suspend fun archiveHabit(habitId: Long, atEpochMillis: Long) = error("unused")
    }

    private val clock = object : Clock { override fun nowEpochMillis() = now }

    @Test
    fun firstGoalStartsTheClockAndDoesNotAsk() = runTest {
        val prompts = Prompts(ReviewPromptState())
        assertFalse(NoteGoalReachedUseCase(prompts, Tracking(emptyList()), clock)())
        assertEquals(ReviewPromptState(firstSeenAtEpochMillis = now, goalsReached = 1), prompts.state)
    }

    @Test
    fun theFifthGoalAfterAWeekAsksAndRecordsIt() = runTest {
        val prompts = Prompts(ready.copy(goalsReached = 4))
        assertTrue(NoteGoalReachedUseCase(prompts, Tracking(emptyList()), clock)())
        assertEquals(1, prompts.state.timesAsked)
        assertEquals(now, prompts.state.lastAskedAtEpochMillis)
    }

    @Test
    fun aRecentSlipOnAnyQuitHabitHoldsTheAsk() = runTest {
        val slip = HabitEvent(9, 1, HabitEventType.RELAPSE, now - day)
        val prompts = Prompts(ready.copy(goalsReached = 4))
        assertFalse(NoteGoalReachedUseCase(prompts, Tracking(listOf(slip)), clock)())
        assertEquals(0, prompts.state.timesAsked)
        assertEquals(5, prompts.state.goalsReached)
    }
}
