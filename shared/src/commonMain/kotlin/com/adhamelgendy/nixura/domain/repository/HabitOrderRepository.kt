package com.adhamelgendy.nixura.domain.repository

/**
 * The order the user drags habit cards into (long-press on the Quit and Build tabs). Kept apart from the habit
 * repositories so screens that only read habits never depend on it.
 */
interface HabitOrderRepository {
    /** Saves [idsInOrder] as the Quit tab's order (first id on top). Ids not in the list keep their place. */
    suspend fun reorderQuitHabits(idsInOrder: List<Long>)

    /** Saves [idsInOrder] as the Build tab's (and Home's "Building" list's) order. */
    suspend fun reorderGoodHabits(idsInOrder: List<Long>)
}
