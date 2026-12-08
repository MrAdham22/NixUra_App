package com.adhamelgendy.nixura.domain.reward

import com.adhamelgendy.nixura.domain.model.Habit
import com.adhamelgendy.nixura.domain.model.HabitEvent
import com.adhamelgendy.nixura.domain.model.HabitEventType
import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.model.TrackingSnapshot
import com.adhamelgendy.nixura.domain.widget.DAY
import com.adhamelgendy.nixura.domain.widget.goodHabit
import com.adhamelgendy.nixura.domain.widget.utcDays
import com.adhamelgendy.nixura.presentation.strings.stringsFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RewardQueueTest {
    private val days = utcDays()
    private val now = days.epochMillisOf(2026, 12, 7, 10, 0)
    private val builder = JourneyBuilder(days)

    private fun quit(id: Long, start: Long, added: Long) = HabitTracking(
        Habit(id, "Smoking", added),
        listOf(HabitEvent(id * 100, id, HabitEventType.TRACKING_START, start)),
        TrackingSnapshot(start, 0, 0),
    )

    private fun unseen(journeys: List<HabitJourney>, seen: Set<String> = emptySet()) =
        journeys.flatMap { j -> j.rewards.filter { j.keyOf(it) !in seen }.map { EarnedMoment(j, it) } }

    @Test fun aHabitStartedSevenDaysAgoGetsOneSummaryOfItsThreeCoins() {
        // "Quit smoking 7 days ago": the 1, 3 and 7 day coins (the coins come at 1, 3, 7, 14... days).
        val journeys = builder.build(now + 1_000L, listOf(quit(1, now - 7 * DAY, added = now)), emptyList())
        val screens = RewardQueue.build(unseen(journeys), days::dayIndexOf)
        val summary = assertIs<MomentScreen.Summary>(screens.single())
        assertEquals(3, summary.moments.size)
        assertEquals(CoinTier.WEEK, (summary.highest.reward as Reward.Coin).tier, "the highest one is shown large")
        assertEquals(listOf(CoinTier.HILAL, CoinTier.GHURAR), summary.others.map { (it.reward as Reward.Coin).tier })
        assertEquals(7, summary.journey.currentUnits)
        val en = stringsFor("en")
        assertEquals("You're already 7 days in", en.rewardSummaryHeadline(en.daysCount(summary.journey.currentUnits)))
        assertEquals("3 badges unlocked!", en.rewardSummaryUnlocked(summary.moments.size))
    }

    @Test fun fourteenDaysInIsFourBadgesAndArabicCountsThemRight() {
        val journeys = builder.build(now + 1_000L, listOf(quit(1, now - 14 * DAY, added = now)), emptyList())
        val summary = assertIs<MomentScreen.Summary>(RewardQueue.build(unseen(journeys), days::dayIndexOf).single())
        assertEquals(4, summary.moments.size)
        assertEquals(CoinTier.BADR, (summary.highest.reward as Reward.Coin).tier)
        val ar = stringsFor("ar")
        assertEquals("فُتحت لك 4 شارات!", ar.rewardSummaryUnlocked(4))
        assertEquals("فُتحت لك شارتان!", ar.rewardSummaryUnlocked(2))
        assertEquals("مرّ على بدايتك 7 أيام بالفعل", ar.rewardSummaryHeadline(ar.daysCount(7)))
        assertEquals("مرّ على بدايتك 14 يومًا بالفعل", ar.rewardSummaryHeadline(ar.daysCount(14)))
    }

    @Test fun theBadgeAfterTheSummaryIsANormalMoment() {
        val habit = quit(1, now - 7 * DAY, added = now)
        val before = builder.build(now + 1_000L, listOf(habit), emptyList())
        val seen = unseen(before).map { it.key }.toSet() // the summary was kept
        // A week later the 14-day coin comes: one full moment of its own.
        val after = builder.build(now + 7 * DAY + 1_000L, listOf(habit), emptyList())
        val screen = assertIs<MomentScreen.Single>(RewardQueue.build(unseen(after, seen), days::dayIndexOf).single())
        assertEquals(CoinTier.BADR, (screen.moment.reward as Reward.Coin).tier)
    }

    @Test fun aSingleBackdatedRewardIsANormalMoment() {
        // Started 25 hours ago: only the 1-day coin, no summary for one.
        val journeys = builder.build(now + 1_000L, listOf(quit(1, now - 25 * 3_600_000L, added = now)), emptyList())
        assertIs<MomentScreen.Single>(RewardQueue.build(unseen(journeys), days::dayIndexOf).single())
    }

    @Test fun rewardsSinceTheLastVisitFromSeveralHabitsAreAQueueOldestFirst() {
        val today = days.dayIndexOf(now)
        val quitHabit = quit(1, now - 3 * DAY - 3_600_000L, added = now - 3 * DAY - 3_600_000L)
        val water = goodHabit(5, 1, today - 1 to 1, created = now - 10 * DAY)
        val journeys = builder.build(now, listOf(quitHabit), listOf(water))
        val screens = RewardQueue.build(unseen(journeys), days::dayIndexOf)
        assertTrue(screens.all { it is MomentScreen.Single }, "earned over time, not backdated: no summary")
        assertEquals(listOf("q1:coin:HILAL", "g5:coin:HILAL", "q1:coin:GHURAR"), screens.flatMap { it.keys })
    }
}
