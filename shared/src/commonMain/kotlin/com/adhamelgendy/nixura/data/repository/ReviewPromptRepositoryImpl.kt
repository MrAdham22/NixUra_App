package com.adhamelgendy.nixura.data.repository

import com.adhamelgendy.nixura.data.local.dao.PreferenceDao
import com.adhamelgendy.nixura.data.local.entity.PreferenceEntity
import com.adhamelgendy.nixura.domain.review.ReviewPromptRepository
import com.adhamelgendy.nixura.domain.review.ReviewPromptState

/**
 * Rating-prompt counters in the local `preferences` table under `review.*`. Not one of the synced settings keys
 * ([PreferencesRepositoryImpl.saveSettings] uploads only its own), so they never leave the phone.
 */
class ReviewPromptRepositoryImpl(private val dao: PreferenceDao) : ReviewPromptRepository {

    override suspend fun load(): ReviewPromptState {
        val rows = dao.getAll().associate { it.key to it.value }
        return ReviewPromptState(
            firstSeenAtEpochMillis = rows[FIRST_SEEN]?.toLongOrNull(),
            goalsReached = rows[GOALS]?.toIntOrNull() ?: 0,
            timesAsked = rows[ASKED]?.toIntOrNull() ?: 0,
            lastAskedAtEpochMillis = rows[LAST_ASKED]?.toLongOrNull(),
            ratedFromSettings = rows[RATED] == "true",
        )
    }

    override suspend fun save(state: ReviewPromptState) {
        dao.upsertAll(
            listOfNotNull(
                state.firstSeenAtEpochMillis?.let { PreferenceEntity(FIRST_SEEN, it.toString()) },
                PreferenceEntity(GOALS, state.goalsReached.toString()),
                PreferenceEntity(ASKED, state.timesAsked.toString()),
                state.lastAskedAtEpochMillis?.let { PreferenceEntity(LAST_ASKED, it.toString()) },
                PreferenceEntity(RATED, state.ratedFromSettings.toString()),
            ),
        )
    }

    companion object {
        const val FIRST_SEEN = "review.firstSeen"
        const val GOALS = "review.goals"
        const val ASKED = "review.asked"
        const val LAST_ASKED = "review.lastAsked"
        const val RATED = "review.rated"
    }
}
