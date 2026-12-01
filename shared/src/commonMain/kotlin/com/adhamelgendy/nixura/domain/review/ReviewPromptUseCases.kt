package com.adhamelgendy.nixura.domain.review

import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.model.HabitEventType
import com.adhamelgendy.nixura.domain.repository.HabitTrackingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Counts a good moment (a good habit's goal reached today) and says whether the store's rating card should show now.
 * When it says yes, the ask is already recorded; the caller shows the card a moment later, after the goal animation.
 */
class NoteGoalReachedUseCase(
    private val prompts: ReviewPromptRepository,
    private val tracking: HabitTrackingRepository,
    private val clock: Clock,
) {
    private val lock = Mutex()

    suspend operator fun invoke(): Boolean = lock.withLock {
        val now = clock.nowEpochMillis()
        val before = prompts.load()
        val counted = before.copy(
            firstSeenAtEpochMillis = before.firstSeenAtEpochMillis ?: now,
            goalsReached = before.goalsReached + 1,
        )
        val ask = ReviewPromptPolicy.shouldAsk(counted, now, lastSlipAt())
        prompts.save(if (ask) counted.copy(timesAsked = counted.timesAsked + 1, lastAskedAtEpochMillis = now) else counted)
        ask
    }

    private suspend fun lastSlipAt(): Long? = tracking.observeActiveHabitTracking().first()
        .flatMap { it.events }
        .filter { it.type == HabitEventType.RELAPSE }
        .maxOfOrNull { it.occurredAtEpochMillis }
}

/** Settings → "Rate NixUra": opens the store page and stops the automatic asks. False if no store could be opened. */
class OpenStoreListingUseCase(
    private val prompts: ReviewPromptRepository,
    private val gateway: AppReviewGateway,
) {
    suspend operator fun invoke(): Boolean {
        val opened = gateway.openStoreListing()
        if (opened) prompts.save(prompts.load().copy(ratedFromSettings = true))
        return opened
    }
}
