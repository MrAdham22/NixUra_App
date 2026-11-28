package com.adhamelgendy.nixura.data.repository

import com.adhamelgendy.nixura.data.local.dao.PreferenceDao
import com.adhamelgendy.nixura.data.local.entity.PreferenceEntity
import com.adhamelgendy.nixura.domain.relapse.ComfortHistory
import com.adhamelgendy.nixura.domain.relapse.ComfortHistoryRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The comfort lines shown lately, in the local `preferences` table. Not one of the synced settings keys
 * ([PreferencesRepositoryImpl.saveSettings] uploads only its own), so it never leaves the phone.
 */
class ComfortHistoryRepositoryImpl(private val dao: PreferenceDao) : ComfortHistoryRepository {
    private val lock = Mutex()

    override suspend fun recent(): List<String> = read(dao.getAll())

    override suspend fun remember(id: String) = lock.withLock {
        val next = ComfortHistory.add(read(dao.getAll()), id)
        dao.upsertAll(listOf(PreferenceEntity(KEY, next.joinToString(","))))
    }

    private fun read(rows: List<PreferenceEntity>): List<String> =
        rows.firstOrNull { it.key == KEY }?.value?.split(',')?.filter { it.isNotBlank() }.orEmpty()

    companion object {
        const val KEY = "comfort.shown"
    }
}
