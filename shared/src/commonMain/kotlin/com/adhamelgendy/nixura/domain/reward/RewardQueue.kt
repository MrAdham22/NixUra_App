package com.adhamelgendy.nixura.domain.reward

/** A reward whose earned moment has not been shown yet. [key] is what "seen" and "notified" remember. */
data class EarnedMoment(val journey: HabitJourney, val reward: Reward) {
    val key: String get() = journey.keyOf(reward)
}

/** One screen of the reward animation: a single reward, or the short summary of a backdated habit. */
sealed class MomentScreen {
    /** The rewards this screen stands for: all of them are marked seen when it is kept. */
    abstract val moments: List<EarnedMoment>

    val keys: List<String> get() = moments.map { it.key }

    /** One reward, with the full animation. */
    data class Single(val moment: EarnedMoment) : MomentScreen() {
        override val moments: List<EarnedMoment> get() = listOf(moment)
    }

    /**
     * Several rewards of one habit that were already earned when it was added (a start date in the past): one short
     * summary ("You're already 7 days in, 3 badges unlocked!") instead of one animation each. [highest] is shown
     * large, [others] as small icons beside it.
     */
    data class Summary(val journey: HabitJourney, override val moments: List<EarnedMoment>) : MomentScreen() {
        /** The biggest coin, or the newest reward when there is no coin. */
        val highest: EarnedMoment
            get() = moments.filter { it.reward is Reward.Coin }.maxByOrNull { (it.reward as Reward.Coin).tier.units }
                ?: moments.maxBy { it.reward.day }

        val others: List<EarnedMoment> get() = moments.filter { it != highest }
    }
}

/**
 * Turns the unseen rewards into the screens the app plays, in order. Pure.
 *
 * **Backdated detection.** A reward is *retroactive* when it was earned before its habit was added to the app: a quit
 * habit started "a week ago" has its 1, 3 and 7 day coins dated at or before the moment it was saved. That can only
 * come from a start in the past, never from time passing, so it does not depend on when the app happens to look.
 * Quit rewards compare exact moments ([Reward.atMillis], with [ADDED_GRACE_MILLIS] for the save itself); good-habit
 * rewards, which only have a day, count when their day is before the day the habit was added.
 *
 * Two or more retroactive rewards of one habit become one [MomentScreen.Summary]; a single one stays a normal
 * [MomentScreen.Single]. Everything else (earned since the last visit, any habits) is one Single each, oldest first.
 * Summaries come first: they are about the habit just added.
 */
object RewardQueue {
    /** Saving a habit takes a moment after its start was picked: a reward up to this long after it is still "before". */
    const val ADDED_GRACE_MILLIS = 2 * 60_000L

    fun isRetroactive(journey: HabitJourney, reward: Reward, dayOf: (Long) -> Long): Boolean {
        val added = journey.addedAtMillis ?: return false
        val at = reward.atMillis
        return if (at != null) at <= added + ADDED_GRACE_MILLIS else reward.day < dayOf(added)
    }

    fun build(moments: List<EarnedMoment>, dayOf: (Long) -> Long): List<MomentScreen> {
        val (retro, recent) = moments.partition { isRetroactive(it.journey, it.reward, dayOf) }
        val summaries = mutableListOf<MomentScreen>()
        val singles = recent.toMutableList()
        retro.groupBy { it.journey.key }.values.forEach { group ->
            if (group.size >= 2) summaries += MomentScreen.Summary(group.first().journey, group.sortedBy { it.reward.day }) else singles += group
        }
        return summaries + singles.sortedWith(compareBy({ it.reward.day }, { it.reward.atMillis ?: 0L })).map { MomentScreen.Single(it) }
    }
}
