package com.adhamelgendy.nixura.data.repository

import com.adhamelgendy.nixura.data.local.dao.PreferenceDao
import com.adhamelgendy.nixura.data.local.entity.PreferenceEntity
import com.adhamelgendy.nixura.domain.guide.GettingStartedStep
import com.adhamelgendy.nixura.domain.guide.GuideProgress
import com.adhamelgendy.nixura.domain.guide.GuideRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Guide progress in the key/value preferences table (no schema change). Per device: the sync never reads these keys. */
class GuideRepositoryImpl(private val dao: PreferenceDao) : GuideRepository {

    private val writes = Mutex()

    override fun observe(): Flow<GuideProgress> = dao.observeAll().map { items ->
        val map = items.associate { it.key to it.value }
        GuideProgress(
            seenTips = split(map[KEY_TIPS]),
            doneSteps = split(map[KEY_STEPS]).mapNotNull { name -> GettingStartedStep.entries.firstOrNull { it.name == name } }.toSet(),
            checklistHidden = map[KEY_HIDDEN] == "1",
        )
    }.distinctUntilChanged()

    override suspend fun markTipSeen(id: String) = edit(KEY_TIPS) { it + id }

    override suspend fun forgetTips(ids: Collection<String>) = edit(KEY_TIPS) { if (ids.isEmpty()) emptySet() else it - ids.toSet() }

    override suspend fun markStepDone(step: GettingStartedStep) = edit(KEY_STEPS) { it + step.name }

    override suspend fun setChecklistHidden(hidden: Boolean) {
        dao.upsertAll(listOf(PreferenceEntity(KEY_HIDDEN, if (hidden) "1" else "0")))
    }

    private suspend fun edit(key: String, change: (Set<String>) -> Set<String>) = writes.withLock {
        val before = split(dao.getAll().firstOrNull { it.key == key }?.value)
        val after = change(before)
        if (after != before) dao.upsertAll(listOf(PreferenceEntity(key, after.sorted().joinToString(","))))
    }

    private fun split(value: String?): Set<String> = value.orEmpty().split(',').filter { it.isNotBlank() }.toSet()

    internal companion object {
        const val KEY_TIPS = "guide.tips_seen"
        const val KEY_STEPS = "guide.steps_done"
        const val KEY_HIDDEN = "guide.checklist_hidden"
    }
}
