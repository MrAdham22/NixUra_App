package com.adhamelgendy.nixura.domain.review

import kotlin.time.Duration.Companion.days

/**
 * The store's rating card. Android: Google Play In-App Review. iOS: StoreKit's review request.
 *
 * Store rules: never ask "Do you like the app?" before it, never offer a reward, and never ask often. The store also
 * decides by itself whether the card really appears (it has its own quota) and never tells the app if the user rated,
 * so the app only chooses a good moment ([ReviewPromptPolicy]) and asks rarely.
 */
interface AppReviewGateway {
    /** False where the app has no store page to open yet (Settings hides "Rate NixUra" then). */
    val storeAvailable: Boolean

    /** Asks the store to show its rating card over the app. Silent when the store says no or is not there. */
    suspend fun requestInAppReview()

    /** Opens NixUra's page in the store app (or the web store). False if it cannot be opened. */
    fun openStoreListing(): Boolean
}

/** Builds without a store (tests, iOS until the App Store id exists for the listing link). */
object NoAppReview : AppReviewGateway {
    override val storeAvailable: Boolean = false
    override suspend fun requestInAppReview() = Unit
    override fun openStoreListing(): Boolean = false
}

/** What the phone remembers about rating prompts. Local only, never synced (each phone asks on its own). */
data class ReviewPromptState(
    /** When the phone first counted a good moment; the waiting period starts here. */
    val firstSeenAtEpochMillis: Long? = null,
    /** Good-habit goals reached so far (a habit's goal for the day, counted once per habit per day). */
    val goalsReached: Int = 0,
    val timesAsked: Int = 0,
    val lastAskedAtEpochMillis: Long? = null,
    /** The user opened the store from Settings: no automatic asks after that. */
    val ratedFromSettings: Boolean = false,
)

interface ReviewPromptRepository {
    suspend fun load(): ReviewPromptState
    suspend fun save(state: ReviewPromptState)
}

/**
 * When to show the rating card: only right after a good moment (a goal reached), never soon after a slip, only once
 * the user has used the app for a week, and at most [MAX_ASKS] times, [BETWEEN_ASKS] apart.
 */
object ReviewPromptPolicy {
    const val MIN_GOALS: Int = 5
    const val MAX_ASKS: Int = 3
    val MIN_DAYS_USING = 7.days
    val QUIET_AFTER_SLIP = 3.days
    val BETWEEN_ASKS = 120.days

    /** [lastSlipAtEpochMillis]: the latest slip on any active quit habit, null if there was none. */
    fun shouldAsk(state: ReviewPromptState, nowEpochMillis: Long, lastSlipAtEpochMillis: Long?): Boolean {
        if (state.ratedFromSettings || state.timesAsked >= MAX_ASKS) return false
        if (state.goalsReached < MIN_GOALS) return false
        val firstSeen = state.firstSeenAtEpochMillis ?: return false
        if (nowEpochMillis - firstSeen < MIN_DAYS_USING.inWholeMilliseconds) return false
        if (lastSlipAtEpochMillis != null && nowEpochMillis - lastSlipAtEpochMillis < QUIET_AFTER_SLIP.inWholeMilliseconds) return false
        val lastAsked = state.lastAskedAtEpochMillis
        return lastAsked == null || nowEpochMillis - lastAsked >= BETWEEN_ASKS.inWholeMilliseconds
    }
}
