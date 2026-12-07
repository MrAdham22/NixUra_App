package com.adhamelgendy.nixura.domain.reward

import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.money.HabitCost
import com.adhamelgendy.nixura.domain.repository.HabitTrackingRepository
import kotlinx.coroutines.flow.MutableStateFlow

/** In-memory quit habits for the reward tests. */
class FakeQuitHabits(initial: List<HabitTracking>) : HabitTrackingRepository {
    val state = MutableStateFlow(initial)
    override fun observeActiveHabitTracking() = state
    override suspend fun createHabitAndStartTracking(name: String, startAtEpochMillis: Long, colorArgb: Long?, cost: HabitCost?, hideNameOutside: Boolean): Long = error("unused")
    override suspend fun recordRelapse(habitId: Long, atEpochMillis: Long) = error("unused")
    override suspend fun updateHabit(habitId: Long, name: String, colorArgb: Long?, hideNameOutside: Boolean) = error("unused")
    override suspend fun setHideNameOutside(habitId: Long, hidden: Boolean) = error("unused")
    override suspend fun updateCost(habitId: Long, cost: HabitCost?) = error("unused")
    override suspend fun archiveHabit(habitId: Long, atEpochMillis: Long) = error("unused")
}

class FakeSeenRewards(var keys: Set<String>? = null) : SeenRewardsRepository {
    override suspend fun seen(): Set<String>? = keys
    override suspend fun markSeen(keys: Collection<String>) {
        this.keys = this.keys.orEmpty() + keys
    }
}

class FakeNotifiedRewards(var keys: Set<String> = emptySet()) : RewardNotifiedRepository {
    override suspend fun notified(): Set<String> = keys
    override suspend fun markNotified(keys: Collection<String>) {
        this.keys = this.keys + keys
    }
}
