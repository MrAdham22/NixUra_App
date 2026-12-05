package com.adhamelgendy.nixura.data.repository

import com.adhamelgendy.nixura.data.local.dao.PreferenceDao
import com.adhamelgendy.nixura.data.local.entity.PreferenceEntity
import com.adhamelgendy.nixura.domain.reward.SeenRewardsRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Rewards whose earned moment was shown, in the local `preferences` table. Not a synced settings key, so a second
 * phone starts fresh (and takes what is already earned there as seen).
 */
class SeenRewardsRepositoryImpl(private val dao: PreferenceDao) : SeenRewardsRepository {
    private val lock = Mutex()

    override suspend fun seen(): Set<String>? =
        dao.getAll().firstOrNull { it.key == KEY }?.value?.split(',')?.filter { it.isNotBlank() }?.toSet()

    override suspend fun markSeen(keys: Collection<String>) = lock.withLock {
        val next = (seen().orEmpty() + keys).joinToString(",")
        dao.upsertAll(listOf(PreferenceEntity(KEY, next)))
    }

    companion object {
        const val KEY = "rewards.seen"
    }
}
