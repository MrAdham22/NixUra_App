package com.adhamelgendy.nixura.domain.reward

import com.adhamelgendy.nixura.domain.calculator.MilestoneCalculator
import com.adhamelgendy.nixura.domain.reward.ConstellationId.*

/** Quit habits earn Night Journey coins; good habits earn Moon Dinar coins. Each kind has its own sky. */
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

    /** Stable id, used to remember that the earned moment was shown. */
    abstract val id: String

    data class Coin(val tier: CoinTier, override val day: Long) : Reward() {
        override val id get() = "coin:${tier.name}"
    }

    /** Suhayl (quit) or Eclipse (good): 3 days back after a slip, at most once every 30 days. */
    data class Comeback(override val day: Long) : Reward() {
        override val id get() = "comeback:$day"
    }

    /** Further Than Ever: a streak after a slip passed the best one before it ([from] → [to]). */
    data class Record(val from: Int, val to: Int, override val day: Long) : Reward() {
        override val id get() = "record:$to"
    }

    /** A constellation whose last star connected (or the Phoenix, lit by the first comeback). */
    data class Constellation(val constellation: ConstellationId, override val day: Long) : Reward() {
        override val id get() = "sky:${constellation.name}"
    }
}

/** One unbroken streak: the local day on which each of its units (days, or weeks for weekly habits) was completed. */
data class StreakRun(val unitDays: List<Long>) {
    val units: Int get() = unitDays.size
}

/**
 * A habit's history in the one shape the rules need, whatever kind of habit it is (see [HabitHistories]).
 * [runs] in time order; [starDays] the day of every clean or completed day (one star each); [currentUnits] the
 * streak running now (0 when none).
 */
data class HabitHistory(val runs: List<StreakRun>, val starDays: List<Long>, val currentUnits: Int)

/** The sky of one habit: finished figures in the order they were finished, and the one being drawn. */
data class Sky(val finished: List<ConstellationId>, val current: ConstellationId?, val lit: Int)

/** Everything the Journey shows for one habit. [key] is "q<id>" or "g<id>". */
data class HabitJourney(
    val habitId: Long,
    val kind: HabitKind,
    val name: String,
    val weekly: Boolean,
    val rewards: List<Reward>,
    val sky: Sky,
    val currentUnits: Int,
) {
    val key: String get() = (if (kind == HabitKind.QUIT) "q" else "g") + habitId
    val coins: List<Reward.Coin> get() = rewards.filterIsInstance<Reward.Coin>()

    /** The next coin not earned yet, and how many units are left to it on the current streak. */
    val nextCoin: Pair<CoinTier, Int>? get() {
        val earned = coins.map { it.tier }.toSet()
        val tier = CoinTier.entries.firstOrNull { it !in earned && it.units > currentUnits } ?: return null
        return tier to tier.units - currentUnits
    }

    /** Key of one reward, unique across habits: what "seen" remembers. */
    fun keyOf(reward: Reward): String = "$key:${reward.id}"
}

/** The order constellations appear in each sky. Quit and good habits never share figures. */
object ConstellationCatalog {
    val quitSky: List<ConstellationId> = listOf(LITTLE_BEAR, NORTHERN_CROWN, EAGLE, SWAN, ANDROMEDA, PERSEUS, HEALER, HERCULES)
    val goodSky: List<ConstellationId> = listOf(LYRE, ARROW, DOVE, PLEIADES, LION, PEGASUS, DOLPHIN, BOOTES, ARCHER)

    /** Lit all at once by a quit habit's first comeback: rising again. */
    val comeback: ConstellationId = ConstellationId.PHOENIX

    fun skyFor(kind: HabitKind) = if (kind == HabitKind.QUIT) quitSky else goodSky
}

/** The reward rules (docs/STREAK_REWARDS_DESIGN.md, sections 7 and 8). Pure: same history, same rewards. */
object RewardRules {
    const val COMEBACK_UNITS = 3
    const val COMEBACK_GAP_DAYS = 30
    const val RECORD_MIN_BEST = 3

    init {
        check(CoinTier.entries.map { it.units } == MilestoneCalculator.MILESTONE_DAYS) { "coins follow the card's milestones" }
    }

    fun rewardsOf(history: HabitHistory, kind: HabitKind): Pair<List<Reward>, Sky> {
        val comebacks = comebacks(history.runs)
        val (sky, figures) = sky(history.starDays, kind, comebacks.firstOrNull()?.day)
        val all = coins(history.runs) + comebacks + records(history.runs) + figures
        return all.sortedBy { it.day } to sky
    }

    /** Each coin once per habit, on the day the first streak reached it. */
    fun coins(runs: List<StreakRun>): List<Reward.Coin> = CoinTier.entries.mapNotNull { tier ->
        runs.firstOrNull { it.units >= tier.units }?.let { Reward.Coin(tier, it.unitDays[tier.units - 1]) }
    }

    fun comebacks(runs: List<StreakRun>): List<Reward.Comeback> {
        var last: Long? = null
        return runs.drop(1).mapNotNull { run ->
            val day = run.unitDays.getOrNull(COMEBACK_UNITS - 1) ?: return@mapNotNull null
            if (last != null && day - last!! < COMEBACK_GAP_DAYS) return@mapNotNull null
            last = day
            Reward.Comeback(day)
        }
    }

    /** Further Than Ever: earned again with each new best after a slip, so it can never be farmed. */
    fun records(runs: List<StreakRun>): List<Reward.Record> {
        var best = runs.firstOrNull()?.units ?: return emptyList()
        return runs.drop(1).mapNotNull { run ->
            val record = if (best >= RECORD_MIN_BEST && run.units > best) Reward.Record(best, best + 1, run.unitDays[best]) else null
            best = maxOf(best, run.units)
            record
        }
    }

    /** One star per day fills the figures in order; a figure is finished on the day of its last star. */
    fun sky(starDays: List<Long>, kind: HabitKind, firstComeback: Long?): Pair<Sky, List<Reward.Constellation>> {
        val figures = mutableListOf<Reward.Constellation>()
        if (kind == HabitKind.QUIT && firstComeback != null) figures += Reward.Constellation(ConstellationCatalog.comeback, firstComeback)
        var used = 0
        for (id in ConstellationCatalog.skyFor(kind)) {
            if (starDays.size - used < id.size) {
                return Sky(figures.sortedBy { it.day }.map { it.constellation }, id, starDays.size - used) to figures
            }
            used += id.size
            figures += Reward.Constellation(id, starDays[used - 1])
        }
        return Sky(figures.sortedBy { it.day }.map { it.constellation }, null, 0) to figures
    }
}
