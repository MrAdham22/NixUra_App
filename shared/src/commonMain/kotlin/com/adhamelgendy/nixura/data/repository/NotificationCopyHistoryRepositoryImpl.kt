package com.adhamelgendy.nixura.data.repository

import com.adhamelgendy.nixura.data.local.dao.PreferenceDao
import com.adhamelgendy.nixura.data.local.entity.PreferenceEntity
import com.adhamelgendy.nixura.domain.notification.copy.CopyRef
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyHistoryRepository
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The notification copy history in the local `preferences` table, one row: `DUE_REMINDER=3,5,1;CATCH_UP=2`
 * (newest first). Not a synced settings key: what was shown is about this phone. An unreadable row reads as empty.
 */
class NotificationCopyHistoryRepositoryImpl(private val dao: PreferenceDao) : NotificationCopyHistoryRepository {
    private val lock = Mutex()

    override suspend fun recent(): Map<NotificationCopyType, List<Int>> =
        parse(dao.getAll().firstOrNull { it.key == KEY }?.value)

    override suspend fun recordShown(ref: CopyRef) = lock.withLock {
        val current = recent()
        val list = (listOf(ref.index) + current[ref.type].orEmpty().filter { it != ref.index })
            .take(NotificationCopyHistoryRepository.KEEP)
        dao.upsertAll(listOf(PreferenceEntity(KEY, format(current + (ref.type to list)))))
    }

    companion object {
        const val KEY = "notifications.copy.recent"

        internal fun format(history: Map<NotificationCopyType, List<Int>>): String =
            NotificationCopyType.entries.mapNotNull { type ->
                history[type]?.takeIf { it.isNotEmpty() }?.let { "${type.name}=${it.joinToString(",")}" }
            }.joinToString(";")

        internal fun parse(raw: String?): Map<NotificationCopyType, List<Int>> {
            if (raw.isNullOrBlank()) return emptyMap()
            return raw.split(';').mapNotNull { part ->
                val name = part.substringBefore('=', missingDelimiterValue = "")
                val type = NotificationCopyType.entries.firstOrNull { it.name == name } ?: return@mapNotNull null
                val indices = part.substringAfter('=').split(',').mapNotNull { it.trim().toIntOrNull()?.takeIf { i -> i >= 0 } }
                if (indices.isEmpty()) null else type to indices.take(NotificationCopyHistoryRepository.KEEP)
            }.toMap()
        }
    }
}
