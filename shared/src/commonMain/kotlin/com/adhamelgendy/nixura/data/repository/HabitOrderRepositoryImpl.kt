package com.adhamelgendy.nixura.data.repository

import com.adhamelgendy.nixura.data.local.dao.GoodHabitDao
import com.adhamelgendy.nixura.data.local.dao.HabitDao
import com.adhamelgendy.nixura.domain.repository.HabitOrderRepository
import com.adhamelgendy.nixura.domain.clock.Clock

/** Writes positions 0..n-1; rows already in place are left alone, so only moved cards are marked for sync. */
class HabitOrderRepositoryImpl(
    private val habitDao: HabitDao,
    private val goodHabitDao: GoodHabitDao,
    private val clock: Clock,
) : HabitOrderRepository {

    override suspend fun reorderQuitHabits(idsInOrder: List<Long>) {
        val now = clock.nowEpochMillis()
        idsInOrder.forEachIndexed { index, id -> habitDao.setSortOrder(id, index, now) }
    }

    override suspend fun reorderGoodHabits(idsInOrder: List<Long>) {
        val now = clock.nowEpochMillis()
        idsInOrder.forEachIndexed { index, id -> goodHabitDao.setSortOrder(id, index, now) }
    }
}
