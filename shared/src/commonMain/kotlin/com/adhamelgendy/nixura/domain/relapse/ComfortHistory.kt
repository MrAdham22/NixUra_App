package com.adhamelgendy.nixura.domain.relapse

/** Which comfort lines were shown lately on this phone (newest first), so [SlipComfort.pick] does not repeat them. */
interface ComfortHistoryRepository {
    suspend fun recent(): List<String>

    suspend fun remember(id: String)
}

/** The history kept: about the size of the largest pool a slip draws from, so nothing comes back too soon. */
object ComfortHistory {
    const val KEEP = 24

    fun add(history: List<String>, id: String): List<String> = (listOf(id) + history.filter { it != id }).take(KEEP)
}
