package com.adhamelgendy.nixura.domain.reward

import com.adhamelgendy.nixura.domain.model.GoodHabit
import com.adhamelgendy.nixura.domain.model.GoodHabitLog
import com.adhamelgendy.nixura.domain.model.GoodHabitWithLogs
import com.adhamelgendy.nixura.domain.model.HabitEvent
import com.adhamelgendy.nixura.domain.model.HabitEventType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RewardRulesTest {
    private val day = 86_400_000L
    private val dayOf = { millis: Long -> millis / day }

    /** Runs of [lengths] days, each one starting the day after the previous one ended. */
    private fun runs(vararg lengths: Int): List<StreakRun> {
        var next = 100L
        return lengths.map { n -> StreakRun(List(n) { next + it }).also { next += n + 1 } }
    }

    @Test
    fun coinsAreEarnedOnceOnTheDayTheFirstStreakReachedThem() {
        val coins = RewardRules.coins(runs(8, 20))
        assertEquals(listOf(CoinTier.HILAL, CoinTier.GHURAR, CoinTier.WEEK, CoinTier.BADR), coins.map { it.tier })
        assertEquals(106L, coins[2].day) // the 7th day of the first run
        assertEquals(122L, coins[3].day) // 14th day of the second run (starts on day 109)
    }

    @Test
    fun comebackNeedsThreeDaysBackAndThirtyDaysBetween() {
        val got = RewardRules.comebacks(runs(5, 3, 2, 4))
        assertEquals(1, got.size, "the 4-day run comes too soon after the first comeback")
        assertEquals(108L, got.single().day)
        assertTrue(RewardRules.comebacks(runs(10)).isEmpty(), "the first streak is not a comeback")
        assertEquals(2, RewardRules.comebacks(runs(5, 3, 40, 3)).size)
    }

    @Test
    fun furtherThanEverNeedsAnOldBestOfThreeAndRepeatsWithEachNewBest() {
        assertTrue(RewardRules.records(runs(2, 9)).isEmpty(), "an old best under 3 days does not count")
        val got = RewardRules.records(runs(12, 5, 14, 20))
        assertEquals(listOf(12 to 13, 14 to 15), got.map { it.from to it.to })
        assertEquals(runs(12, 5, 14)[2].unitDays[12], got.first().day)
    }

    @Test
    fun starsFillTheFiguresInOrderAndFinishOnTheLastStar() {
        val quitSky = ConstellationCatalog.quitSky
        val days = (1L..quitSky[0].size + 2L).toList()
        val (sky, figures) = RewardRules.sky(days, HabitKind.QUIT, firstComeback = null)
        assertEquals(listOf(quitSky[0]), sky.finished)
        assertEquals(quitSky[1], sky.current)
        assertEquals(2, sky.lit)
        assertEquals(quitSky[0].size.toLong(), figures.single().day)
    }

    @Test
    fun theFirstComebackLightsThePhoenixForQuitHabitsOnly() {
        assertEquals(listOf(ConstellationId.PHOENIX), RewardRules.sky(emptyList(), HabitKind.QUIT, 7L).first.finished)
        assertTrue(RewardRules.sky(emptyList(), HabitKind.GOOD, 7L).first.finished.isEmpty())
    }

    @Test
    fun everyConstellationIsOneConnectedFigureAndTheSkiesNeverShare() {
        ConstellationId.entries.forEach { c ->
            assertEquals(c.size, c.lightingOrder.toSet().size, "${c.name} has stars no painted line reaches")
            assertTrue(c.stars.all { it.x in 0f..100f && it.y in 0f..100f })
        }
        val quit = ConstellationCatalog.quitSky + ConstellationCatalog.comeback
        assertTrue(quit.intersect(ConstellationCatalog.goodSky.toSet()).isEmpty())
        assertEquals(ConstellationId.entries.toSet(), (quit + ConstellationCatalog.goodSky).toSet())
    }

    @Test
    fun quitHistoryCountsWholeDaysPerCleanPeriod() {
        val events = listOf(
            HabitEvent(1, 1, HabitEventType.TRACKING_START, 0),
            HabitEvent(2, 1, HabitEventType.RELAPSE, 3 * day + 5),
        )
        val history = HabitHistories.quit(events, nowMillis = 5 * day, dayOf = dayOf)
        assertEquals(listOf(3, 1), history.runs.map { it.units })
        assertEquals(1, history.currentUnits)
        assertEquals(4, history.starDays.size)
    }

    @Test
    fun goodDailyHistoryRunsOnDaysTheTargetWasMet() {
        val habit = GoodHabit(1, "Read", dailyTarget = 2, createdAtEpochMillis = 0)
        val logs = listOf(10L to 2, 11L to 3, 12L to 1, 13L to 2, 14L to 2).map { (d, c) -> GoodHabitLog(1, d, c) }
        val history = HabitHistories.goodDaily(GoodHabitWithLogs(habit, logs), today = 15)
        assertEquals(listOf(2, 2), history.runs.map { it.units })
        assertEquals(2, history.currentUnits, "yesterday still keeps the streak alive")
        assertEquals(0, HabitHistories.goodDaily(GoodHabitWithLogs(habit, logs), today = 20).currentUnits)
    }

    @Test
    fun theNextCoinSkipsCoinsAlreadyEarned() {
        val journey = HabitJourney(1, HabitKind.QUIT, "x", false, listOf(Reward.Coin(CoinTier.HILAL, 1), Reward.Coin(CoinTier.GHURAR, 3)), Sky(emptyList(), null, 0), currentUnits = 1)
        assertEquals(CoinTier.WEEK to 6, journey.nextCoin)
        assertNull(journey.copy(rewards = CoinTier.entries.map { Reward.Coin(it, 0) }, currentUnits = 400).nextCoin)
        assertEquals("q1:coin:HILAL", journey.keyOf(journey.rewards.first()))
    }
}
