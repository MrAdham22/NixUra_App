package com.adhamelgendy.nixura.domain.guide

import kotlinx.coroutines.flow.Flow

/**
 * The "Getting started" checklist on Home: real actions that teach the app by doing them. Quitting leads, so the
 * quit counter comes first. Order here is the order on screen.
 */
enum class GettingStartedStep {
    /** Start a quit counter. Done when any quit habit exists. */
    QUIT,

    /** Log a good habit once. Done the first time any good habit has a count. */
    LOG_GOOD,

    /** Count down to an event. Done when any event exists. */
    EVENT,

    /** Open a card to see its timeline or calendar. Marked when a habit's analysis screen opens. */
    TIMELINE,

    /** Say what you want, and the AI adds it. Marked when a voice note adds something. */
    SAY_IT,

    /** Talk to the coach. Marked when the coach opens. */
    COACH,

    /** Put a counter on the home screen. Marked when the user asks the launcher to place a widget. Android only. */
    HOME_WIDGET,
}

/** What the user has already learned. Per device, never synced: a new phone is a good moment to see the tips again. */
data class GuideProgress(
    val seenTips: Set<String> = emptySet(),
    val doneSteps: Set<GettingStartedStep> = emptySet(),
    val checklistHidden: Boolean = false,
)

interface GuideRepository {
    fun observe(): Flow<GuideProgress>
    suspend fun markTipSeen(id: String)

    /** Shows these tips again ("Show me" in Help). An empty collection forgets every tip. */
    suspend fun forgetTips(ids: Collection<String>)
    suspend fun markStepDone(step: GettingStartedStep)
    suspend fun setChecklistHidden(hidden: Boolean)
}

/** Pure rules of the checklist. */
object GettingStarted {

    /** What the app knows right now, read from the user's own data. */
    data class Facts(
        val hasQuitHabit: Boolean,
        val hasEvent: Boolean,
        val anyGoodHabitLogged: Boolean,
    )

    /** The rows this phone shows: the widget row only where widgets exist, "say it" only where voice notes work. */
    fun steps(widgetsAvailable: Boolean, voiceAvailable: Boolean): List<GettingStartedStep> =
        GettingStartedStep.entries.filter {
            when (it) {
                GettingStartedStep.HOME_WIDGET -> widgetsAvailable
                GettingStartedStep.SAY_IT -> voiceAvailable
                else -> true
            }
        }

    /** Steps the data itself proves done. They are saved, so deleting the habit later does not un-tick them. */
    fun provenByData(facts: Facts): Set<GettingStartedStep> = buildSet {
        if (facts.hasQuitHabit) add(GettingStartedStep.QUIT)
        if (facts.hasEvent) add(GettingStartedStep.EVENT)
        if (facts.anyGoodHabitLogged) add(GettingStartedStep.LOG_GOOD)
    }

    fun done(progress: GuideProgress, facts: Facts): Set<GettingStartedStep> = progress.doneSteps + provenByData(facts)

    /** The card shows until every row is ticked or the user hides it. */
    fun isVisible(progress: GuideProgress, facts: Facts, steps: List<GettingStartedStep>): Boolean =
        !progress.checklistHidden && !done(progress, facts).containsAll(steps)
}

/** Which first-visit tip to show next on a screen: the first one not seen yet whose target is on screen now. */
object TipQueue {
    fun <T> next(tips: List<T>, idOf: (T) -> String, seen: Set<String>, isOnScreen: (T) -> Boolean): T? =
        tips.firstOrNull { idOf(it) !in seen && isOnScreen(it) }
}

/** Search in Help: every word of the query must appear somewhere in the item's text (case and accents of Latin aside). */
object HelpSearch {
    fun matches(query: String, texts: List<String>): Boolean {
        val words = normalize(query).split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return true
        val haystack = texts.joinToString(" ") { normalize(it) }
        return words.all { it in haystack }
    }

    /** Lower case; Arabic letters that people type interchangeably are folded together (أ إ آ → ا, ة → ه, ى → ي). */
    internal fun normalize(text: String): String = buildString(text.length) {
        for (ch in text.lowercase()) {
            append(
                when (ch) {
                    'أ', 'إ', 'آ' -> 'ا'
                    'ة' -> 'ه'
                    'ى' -> 'ي'
                    'ً', 'ٌ', 'ٍ', 'َ', 'ُ', 'ِ', 'ّ', 'ْ' -> continue // harakat
                    else -> ch
                },
            )
        }
    }
}
