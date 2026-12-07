package com.adhamelgendy.nixura.data.repository

import com.adhamelgendy.nixura.data.local.dao.PreferenceDao
import com.adhamelgendy.nixura.data.local.entity.PreferenceEntity
import com.adhamelgendy.nixura.domain.reward.RewardNotifiedRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Rewards that already had a notification, in the local `preferences` table (one row, keys joined by commas), like
 * [SeenRewardsRepositoryImpl]. Not synced: notifications are about this phone. Survives restarts and reboots.
 */
class RewardNotifiedRepositoryImpl(private val dao: PreferenceDao) : RewardNotifiedRepository {
    private val lock = Mutex()

    override suspend fun notified(): Set<String> =
        dao.getAll().firstOrNull { it.key == KEY }?.value?.split(',')?.filter { it.isNotBlank() }?.toSet().orEmpty()

    override suspend fun markNotified(keys: Collection<String>) {
        if (keys.isEmpty()) return
        lock.withLock {
            val current = notified()
            if (current.containsAll(keys)) return
            dao.upsertAll(listOf(PreferenceEntity(KEY, (current + keys).joinToString(","))))
        }
    }

    companion object {
        const val KEY = "rewards.notified"
    }
}
