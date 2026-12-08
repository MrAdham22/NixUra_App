package com.adhamelgendy.nixura.domain.notification

import com.adhamelgendy.nixura.domain.coach.CoachEngine
import com.adhamelgendy.nixura.domain.model.AppSettings
import com.adhamelgendy.nixura.domain.model.Habit
import com.adhamelgendy.nixura.domain.model.HabitEvent
import com.adhamelgendy.nixura.domain.model.HabitEventType
import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.model.TrackingSnapshot
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyProvider
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyType
import com.adhamelgendy.nixura.domain.reward.CoinTier
import com.adhamelgendy.nixura.domain.reward.HabitKind
import com.adhamelgendy.nixura.domain.reward.JourneyBuilder
import com.adhamelgendy.nixura.domain.reward.Reward
import com.adhamelgendy.nixura.domain.widget.DAY
import com.adhamelgendy.nixura.domain.widget.goodHabit
import com.adhamelgendy.nixura.domain.widget.utcDays
import com.adhamelgendy.nixura.presentation.journey.rewardNotificationText
import com.adhamelgendy.nixura.presentation.strings.stringsFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RewardNotificationPlannerTest {
    private val days = utcDays()
    private val now = days.epochMillisOf(2026, 12, 7, 10, 0)
    private val copies = NotificationCopyProvider { stringsFor(it) }
    private val texts = RewardNotificationTextProvider { rewardNotificationText(stringsFor(it)) }
    private val planner = RewardNotificationPlanner(days, copies, texts)
    private val en = stringsFor("en")

    /** A quit habit tracked since [start], added to the app at [added] (the same moment unless backdated). */
    private fun quit(id: Long, start: Long, added: Long = start, name: String = "Smoking", hidden: Boolean = false, vararg slips: Long) =
        HabitTracking(
            Habit(id, name, added, hideNameOutside = hidden),
            listOf(HabitEvent(id * 100, id, HabitEventType.TRACKING_START, start)) +
                slips.mapIndexed { i, at -> HabitEvent(id * 100 + i + 1, id, HabitEventType.RELAPSE, at) },
            TrackingSnapshot(slips.maxOrNull() ?: start, 0, 0),
        )

    private fun plan(vararg habits: HabitTracking, seen: Set<String>? = emptySet(), notified: Set<String> = emptySet(), at: Long = now, language: String = "en") =
        planner.planAhead(at, language, habits.toList(), seen, notified, emptyMap())

    @Test fun theNextTwoCoinsArePlannedAtTheirExactMoments() {
        val start = now - 2 * 3_600_000L // started two hours ago
        val planned = plan(quit(1, start))
        assertEquals(listOf(start + DAY, start + 3 * DAY), planned.map { it.triggerAtEpochMillis })
        assertEquals(listOf("reward:q1:coin:HILAL", "reward:q1:coin:GHURAR"), planned.map { it.key })
        assertTrue(planned.all { it.kind == NotificationKind.REWARD && it.targetId == 1L })
        // A day later (the first one shown), the window moves on.
        val later = plan(quit(1, start), notified = setOf("q1:coin:HILAL"), at = start + DAY + 60_000L)
        assertEquals(listOf(start + 3 * DAY, start + 7 * DAY), later.map { it.triggerAtEpochMillis })
    }

    @Test fun replanningTheSameDataGivesTheSameNotifications() {
        val start = now - 3_600_000L
        assertEquals(plan(quit(1, start)), plan(quit(1, start)))
    }

    @Test fun aRewardAlreadyNotifiedOrSeenIsNeverPlannedAgain() {
        val start = now - DAY - 60_000L // the 1-day coin came a minute ago: still due (late grace)
        assertEquals("reward:q1:coin:HILAL", plan(quit(1, start)).first().key)
        assertTrue(plan(quit(1, start), notified = setOf("q1:coin:HILAL")).none { "HILAL" in it.key })
        assertTrue(plan(quit(1, start), seen = setOf("q1:coin:HILAL")).none { "HILAL" in it.key })
    }

    @Test fun beforeTheFirstRunNothingPastIsAnnounced() {
        // An existing user right after the update: seen is still unknown, so only what is still to come is planned.
        val start = now - DAY - 60_000L
        assertTrue(plan(quit(1, start), seen = null).all { it.triggerAtEpochMillis > now })
    }

    @Test fun rewardsCloseTogetherMakeOneNotification() {
        // Two habits started two minutes apart: their 1-day coins come two minutes apart.
        val a = now - 3_600_000L
        val planned = plan(quit(1, a), quit(2, a + 2 * 60_000L, name = "Vaping"))
        val first = planned.first()
        assertEquals(RewardNotificationPlanner.keyOf(listOf("q1:coin:HILAL", "q2:coin:HILAL")), first.key)
        assertEquals(a + DAY + 2 * 60_000L, first.triggerAtEpochMillis, "fires when both are earned")
        assertEquals(NotificationCopyType.BADGES_EARNED, first.copy?.type)
        assertNull(first.targetId, "two habits: a tap opens the queue, not one habit")
        // Their 3-day coins are two minutes apart as well: one notification again.
        assertEquals(2, planned.count { it.copy?.type == NotificationCopyType.BADGES_EARNED })
        // Far apart (an hour): one notification each.
        val apart = plan(quit(1, a), quit(2, a + 3_600_000L))
        assertTrue(apart.all { it.copy?.type == NotificationCopyType.BADGE_EARNED })
    }

    @Test fun theGroupCountIsFilledAsAWholePhrase() {
        val a = now - 3_600_000L
        val group = plan(quit(1, a), quit(2, a), quit(3, a)).first()
        assertEquals(3, RewardNotificationPlanner.rewardKeysOf(group.key).size)
        val template = en.copyPool(NotificationCopyType.BADGES_EARNED)[group.copy!!.index]
        if ("{count}" in template.title + template.body) assertTrue("3 badges" in group.title + group.body, group.toString())
        assertFalse("{" in group.title + group.body)
    }

    @Test fun aSingleRewardNamesTheBadgeAndRotates() {
        val start = now - 3_600_000L
        val first = plan(quit(1, start)).first()
        val template = en.copyPool(NotificationCopyType.BADGE_EARNED)[first.copy!!.index]
        val name = en.coinName(HabitKind.QUIT, CoinTier.HILAL)
        if ("{badge}" in template.title + template.body) assertTrue(name in first.title + first.body, first.toString())
        // Once that message was shown, the next plan picks another one.
        val again = planner.planAhead(now, "en", listOf(quit(1, start)), emptySet(), emptySet(), mapOf(NotificationCopyType.BADGE_EARNED to listOf(first.copy!!.index)))
        assertNotEquals(first.copy!!.index, again.first().copy!!.index)
    }

    @Test fun aHiddenQuitNameNeverReachesARewardNotification() {
        val start = now - 3_600_000L
        for (language in listOf("en", "ar")) {
            val planned = plan(quit(1, start, name = "Smoking", hidden = true), quit(2, start + 60_000L, name = "Smoking", hidden = true), language = language)
            assertTrue(planned.isNotEmpty())
            planned.forEach {
                assertFalse("Smoking" in it.toString(), it.toString())
                assertNull(it.namedHabitId)
                assertEquals(stringsFor(language).rewardLockScreenTitle, it.publicTitle)
            }
        }
    }

    @Test fun aShownNameIsMarkedSoHidingItWithdrawsTheNotification() {
        // Over many seeds, whenever the text names the habit, namedHabitId says whose name it is.
        for (id in 1L..40L) {
            val item = plan(quit(id, now - 3_600_000L, name = "Smoking")).first()
            val named = "Smoking" in item.title + item.body
            assertEquals(if (named) id else null, item.namedHabitId, item.toString())
            assertEquals(en.rewardLockScreenTitle, item.publicTitle)
        }
    }

    @Test fun aBackdatedHabitsPastRewardsAreNeverNotifiedButTheNextOneIs() {
        // Added now, started 7 days ago: the 1, 3 and 7 day coins are already earned (the app shows a summary).
        val habit = quit(1, now - 7 * DAY, added = now)
        val planned = plan(habit)
        assertEquals(listOf("reward:q1:coin:BADR", "reward:q1:coin:MONTH"), planned.map { it.key })
        assertEquals(now + 7 * DAY, planned.first().triggerAtEpochMillis)
    }

    @Test fun milestonesGiveWayToRewardsButStayForARunAfterASlip() {
        val milestones = NotificationPlanner(CoachEngine(), days, { stringsFor(it) })
        val start = now - 3_600_000L
        val fresh = quit(1, start)
        val moments = planner.momentsByHabit(now, listOf(fresh))
        val plan = milestones.plan(now, AppSettings(), "", listOf(fresh), emptyList(), emptyList(), moments)
        assertTrue(plan.none { it.kind == NotificationKind.QUIT_MILESTONE }, "the first streak's milestones are all coins")

        // A slip after 10 days: the new streak's day 1 earns no coin (already earned), so its milestone stays;
        // its day 3 is the comeback reward, so that milestone gives way.
        val slip = now - 3_600_000L
        val after = quit(1, slip - 10 * DAY, slip - 10 * DAY, "Smoking", false, slip)
        val again = milestones.plan(now, AppSettings(), "", listOf(after), emptyList(), emptyList(), planner.momentsByHabit(now, listOf(after)))
        val kept = again.filter { it.kind == NotificationKind.QUIT_MILESTONE }.map { it.triggerAtEpochMillis }
        assertTrue(slip + DAY in kept, "day 1 again: no coin, the milestone stays")
        assertFalse(slip + 3 * DAY in kept, "day 3 is the comeback reward")
        val rewards = plan(after)
        assertEquals("reward:q1:comeback:${days.dayIndexOf(slip + 3 * DAY)}", rewards.first().key)
        assertEquals(slip + 3 * DAY, rewards.first().triggerAtEpochMillis)
    }

    @Test fun aGoodHabitRewardEarnedInTheBackgroundIsDueOnceAsOneNotification() {
        val today = days.dayIndexOf(now)
        val builder = JourneyBuilder(days)
        // Water done three days in a row: the 1-day badge was seen two days ago, today's 3-day badge is new.
        val water = goodHabit(5, 1, today - 2 to 1, today - 1 to 1, today to 1, created = now - 10 * DAY)
        val journeys = builder.build(now, emptyList(), listOf(water))
        val seenBefore = setOf("g5:coin:HILAL") // seen in the app two days ago
        val due = planner.dueNow(now, "en", journeys, seenBefore, emptySet(), emptyMap())!!
        assertEquals(listOf("g5:coin:GHURAR"), RewardNotificationPlanner.rewardKeysOf(due.key))
        assertEquals(now, due.triggerAtEpochMillis)
        assertNull(planner.dueNow(now, "en", journeys, seenBefore, setOf("g5:coin:GHURAR"), emptyMap()), "never twice")
        assertNull(planner.dueNow(now, "en", journeys, null, emptySet(), emptyMap()), "before the first run: no flood")
    }

    @Test fun rewardAlarmsDeliveredTogetherBecomeOneNotification() {
        // Two habits added six minutes apart: two alarms, but Android delivered them in one batch.
        val a = now - 3_600_000L
        val separate = plan(quit(1, a, name = "Smoking"), quit(2, a + 6 * 60_000L, name = "Vaping")).filter { "HILAL" in it.key }
        assertEquals(2, separate.size)
        val merged = planner.merge(separate, "en", emptyMap())!!
        assertEquals(listOf("q1:coin:HILAL", "q2:coin:HILAL"), RewardNotificationPlanner.rewardKeysOf(merged.key))
        assertEquals(NotificationCopyType.BADGES_EARNED, merged.copy?.type)
        assertNull(merged.namedHabitId)
        assertFalse("Smoking" in merged.title + merged.body || "Vaping" in merged.title + merged.body, "no name: two habits")
        assertEquals(separate.first(), planner.merge(separate.take(1), "en", emptyMap()), "one stays as it is")
    }

    @Test fun theDeliveryRules() {
        val keys = listOf("q1:coin:HILAL")
        assertTrue(RewardNotificationPlanner.shouldPost(keys, emptySet(), inForeground = false))
        assertFalse(RewardNotificationPlanner.shouldPost(keys, emptySet(), inForeground = true), "the app plays it itself")
        assertFalse(RewardNotificationPlanner.shouldPost(keys, setOf("q1:coin:HILAL"), inForeground = false), "already seen in the app")
        assertFalse(RewardNotificationPlanner.shouldPost(keys, null, inForeground = false))
        assertEquals(NotificationKind.REWARD, NotificationKind.fromKey(RewardNotificationPlanner.keyOf(keys)))
        assertEquals(emptyList(), RewardNotificationPlanner.rewardKeysOf("milestone:1:1:0"))
    }

    @Test fun aRewardNamesItsCoin() {
        assertEquals(en.coinName(HabitKind.QUIT, CoinTier.WEEK), texts.forLanguage("en").rewardName(HabitKind.QUIT, Reward.Coin(CoinTier.WEEK, 0)))
    }
}
