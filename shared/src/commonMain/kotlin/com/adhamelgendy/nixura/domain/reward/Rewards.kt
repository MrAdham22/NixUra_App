package com.adhamelgendy.nixura.domain.reward

import com.adhamelgendy.nixura.domain.calculator.MilestoneCalculator
import com.adhamelgendy.nixura.domain.recognition.HabitTopic
import com.adhamelgendy.nixura.domain.theme.HabitTheme

/** Quit habits earn Night Journey coins; good habits earn Dawn Badges. */
enum class HabitKind { QUIT, GOOD }

/** The nine coins of a streak, the same days as the quit card's milestones (weeks for weekly good habits). */
enum class CoinTier(val units: Int) {
    HILAL(1), GHURAR(3), WEEK(7), BADR(14), MONTH(30), TWO_MONTHS(60), SEASON(90), HALF_YEAR(180), YEAR(365),
}

/**
 * Something a habit has earned, on local day [day]. Rewards are worked out from the habit's history every time
 * (never stored), so they follow the history wherever it syncs. Nothing is taken away by a slip: past runs stay.
 */
sealed class Reward {
    abstract val day: Long

    /**
     * The exact moment it was earned, when the history knows it (quit habits: the start plus whole days); `null` for
     * good habits, which are earned on a day ([day]). Used to plan its notification and to tell a reward that
     * happened before the habit was added (a backdated start) from one earned since.
     */
    abstract val atMillis: Long?

    /** Stable id, used to remember that the earned moment was shown. */
    abstract val id: String

    data class Coin(val tier: CoinTier, override val day: Long, override val atMillis: Long? = null) : Reward() {
        override val id get() = "coin:${tier.name}"
    }

    /** Suhayl (quit) or Eclipse (good): 3 days back after a slip, at most once every 30 days. */
    data class Comeback(override val day: Long, override val atMillis: Long? = null) : Reward() {
        override val id get() = "comeback:$day"
    }

    /** Further Than Ever: a streak after a slip passed the best one before it ([from] → [to]). */
    data class Record(val from: Int, val to: Int, override val day: Long, override val atMillis: Long? = null) : Reward() {
        override val id get() = "record:$to"
    }
}

/**
 * One unbroken streak: the local day on which each of its units (days, or weeks for weekly habits) was completed.
 * [unitMillis] is the exact moment of each unit when known (quit habits), else empty.
 */
data class StreakRun(val unitDays: List<Long>, val unitMillis: List<Long> = emptyList()) {
    val units: Int get() = unitDays.size

    /** The exact moment unit [index] (0-based) was completed, or `null` when the history has no moments. */
    fun momentOf(index: Int): Long? = unitMillis.getOrNull(index)
}

/**
 * A habit's history in the one shape the rules need, whatever kind of habit it is (see [HabitHistories]).
 * [runs] in time order; [currentUnits] the streak running now (0 when none).
 */
data class HabitHistory(val runs: List<StreakRun>, val currentUnits: Int)

/**
 * Everything the Journey shows for one habit. [key] is "q<id>" or "g<id>". [theme] (good habits) and [colorArgb]
 * (a quit habit's own colour, `null` for the brand gradient) and [topic] let a reward show which habit it was earned for.
 */
data class HabitJourney(
    val habitId: Long,
    val kind: HabitKind,
    val name: String,
    val weekly: Boolean,
    val rewards: List<Reward>,
    val currentUnits: Int,
    val theme: HabitTheme = HabitTheme.DEFAULT,
    val colorArgb: Long? = null,
    /** A quit habit's recognised topic (its card's icon); `null` when unknown. Good habits use [theme]. */
    val topic: HabitTopic? = null,
    /** When the habit was added to the app. Rewards dated before it came from a backdated start (see [RewardQueue]). */
    val addedAtMillis: Long? = null,
) {
    val key: String get() = RewardKeys.habitKey(kind, habitId)
    val coins: List<Reward.Coin> get() = rewards.filterIsInstance<Reward.Coin>()

    /** The next coin not earned yet, and how many units are left to it on the current streak. */
    val nextCoin: Pair<CoinTier, Int>? get() {
        val earned = coins.map { it.tier }.toSet()
        val tier = CoinTier.entries.firstOrNull { it !in earned && it.units > currentUnits } ?: return null
        return tier to tier.units - currentUnits
    }

    /** Key of one reward, unique across habits: what "seen" remembers. */
    fun keyOf(reward: Reward): String = RewardKeys.of(kind, habitId, reward)
}

/** The one spelling of a reward's key ("q12:coin:WEEK"), shared by the rewards screen and the notifications. */
object RewardKeys {
    fun habitKey(kind: HabitKind, habitId: Long): String = (if (kind == HabitKind.QUIT) "q" else "g") + habitId

    fun of(kind: HabitKind, habitId: Long, reward: Reward): String = "${habitKey(kind, habitId)}:${reward.id}"
}

/** The reward rules (docs/STREAK_REWARDS_DESIGN.md, sections 7 and 8). Pure: same history, same rewards. */
object RewardRules {
    const val COMEBACK_UNITS = 3
    const val COMEBACK_GAP_DAYS = 30
    const val RECORD_MIN_BEST = 3

    init {
        check(CoinTier.entries.map { it.units } == MilestoneCalculator.MILESTONE_DAYS) { "coins follow the card's milestones" }
    }

    fun rewardsOf(history: HabitHistory): List<Reward> =
        (coins(history.runs) + comebacks(history.runs) + records(history.runs)).sortedBy { it.day }

    /** Each coin once per habit, on the day the first streak reached it. */
    fun coins(runs: List<StreakRun>): List<Reward.Coin> = CoinTier.entries.mapNotNull { tier ->
        runs.firstOrNull { it.units >= tier.units }?.let { Reward.Coin(tier, it.unitDays[tier.units - 1], it.momentOf(tier.units - 1)) }
    }

    fun comebacks(runs: List<StreakRun>): List<Reward.Comeback> {
        var last: Long? = null
        return runs.drop(1).mapNotNull { run ->
            val day = run.unitDays.getOrNull(COMEBACK_UNITS - 1) ?: return@mapNotNull null
            if (last != null && day - last!! < COMEBACK_GAP_DAYS) return@mapNotNull null
            last = day
            Reward.Comeback(day, run.momentOf(COMEBACK_UNITS - 1))
        }
    }

    /** Further Than Ever: earned again with each new best after a slip, so it can never be farmed. */
    fun records(runs: List<StreakRun>): List<Reward.Record> {
        var best = runs.firstOrNull()?.units ?: return emptyList()
        return runs.drop(1).mapNotNull { run ->
            val record = if (best >= RECORD_MIN_BEST && run.units > best) Reward.Record(best, best + 1, run.unitDays[best], run.momentOf(best)) else null
            best = maxOf(best, run.units)
            record
        }
    }
}
