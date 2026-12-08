package com.adhamelgendy.nixura.domain.notification

import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.coach.CoachEngine
import com.adhamelgendy.nixura.domain.model.AppSettings
import com.adhamelgendy.nixura.domain.model.UserProfile
import com.adhamelgendy.nixura.domain.notification.copy.CopyRef
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyHistoryRepository
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyProvider
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyType
import com.adhamelgendy.nixura.domain.repository.PreferencesRepository
import com.adhamelgendy.nixura.domain.reward.FakeNotifiedRewards
import com.adhamelgendy.nixura.domain.reward.FakeQuitHabits
import com.adhamelgendy.nixura.domain.reward.FakeSeenRewards
import com.adhamelgendy.nixura.domain.reward.JourneyBuilder
import com.adhamelgendy.nixura.domain.widget.DAY
import com.adhamelgendy.nixura.domain.widget.FakeEventRepository
import com.adhamelgendy.nixura.domain.widget.FakeGoodHabitRepository
import com.adhamelgendy.nixura.domain.widget.goodHabit
import com.adhamelgendy.nixura.domain.widget.habitTracking
import com.adhamelgendy.nixura.domain.widget.utcDays
import com.adhamelgendy.nixura.presentation.journey.rewardNotificationText
import com.adhamelgendy.nixura.presentation.strings.stringsFor
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Rewards earned with no screen open are posted once from the sync; never while the app is on screen. */
class RewardSyncTest {
    private val days = utcDays()
    private val now = days.epochMillisOf(2026, 12, 7, 10, 0)
    private val today = days.dayIndexOf(now)

    private class Prefs : PreferencesRepository {
        override fun observeProfile() = flowOf(UserProfile())
        override fun observeSettings() = flowOf(AppSettings())
        override suspend fun saveProfile(profile: UserProfile) = error("unused")
        override suspend fun saveSettings(settings: AppSettings) = error("unused")
    }

    private class Scheduler : NotificationScheduler {
        var armed = emptyList<PlannedNotification>()
        val posted = mutableListOf<PlannedNotification>()
        override fun replaceAll(planned: List<PlannedNotification>) { armed = planned }
        override fun postNow(item: PlannedNotification) { posted += item }
    }

    private class History : NotificationCopyHistoryRepository {
        val shown = mutableListOf<CopyRef>()
        override suspend fun recent() = shown.groupBy({ it.type }, { it.index }).mapValues { it.value.reversed() }
        override suspend fun recordShown(ref: CopyRef) { shown += ref }
    }

    private fun service(
        good: FakeGoodHabitRepository,
        scheduler: Scheduler,
        notified: FakeNotifiedRewards,
        history: History = History(),
        foreground: Boolean = false,
        seen: FakeSeenRewards = FakeSeenRewards(emptySet()),
        quit: FakeQuitHabits = FakeQuitHabits(emptyList()),
    ) = NotificationSyncService(
        quit, good, FakeEventRepository(emptyList()), Prefs(),
        NotificationPlanner(CoachEngine(), days, { stringsFor(it) }), scheduler,
        object : Clock { override fun nowEpochMillis() = now },
        rewardPlanner = RewardNotificationPlanner(days, NotificationCopyProvider { stringsFor(it) }, { rewardNotificationText(stringsFor(it)) }),
        journeys = JourneyBuilder(days),
        seenRewards = seen,
        notifiedRewards = notified,
        copyHistory = history,
        foreground = { foreground },
    )

    /** Two habits, both just logged for the first time (from widgets, then one background sync). */
    private fun twoFirstLogs() = FakeGoodHabitRepository(
        listOf(
            goodHabit(5, 1, today to 1, created = now - 10 * DAY),
            goodHabit(6, 1, today to 1, created = now - 10 * DAY, name = "Read"),
        ),
    )

    @Test fun aBadgeEarnedFromAWidgetIsPostedOnceAcrossSyncsAndRestarts() = runTest {
        val scheduler = Scheduler()
        val notified = FakeNotifiedRewards()
        val history = History()
        val good = twoFirstLogs()
        service(good, scheduler, notified, history).syncOnce()
        assertEquals(1, scheduler.posted.size, "two badges in one sync: one notification")
        assertEquals(NotificationCopyType.BADGES_EARNED, scheduler.posted.single().copy?.type)
        assertEquals(setOf("g5:coin:HILAL", "g6:coin:HILAL"), notified.keys)
        assertEquals(listOf(scheduler.posted.single().copy), history.shown, "its message goes into the no-repeat history")

        service(good, scheduler, notified, history).syncOnce() // another widget tap, or the app restarted
        assertEquals(1, scheduler.posted.size, "never posted twice")
    }

    @Test fun nothingIsPushedWhileTheAppIsOnScreen() = runTest {
        val scheduler = Scheduler()
        val notified = FakeNotifiedRewards()
        service(twoFirstLogs(), scheduler, notified, foreground = true).syncOnce()
        assertEquals(emptyList(), scheduler.posted)
        // The app plays them from its own queue (not seen yet); as notified, no later sync pushes them after it closes.
        assertEquals(setOf("g5:coin:HILAL", "g6:coin:HILAL"), notified.keys)
    }

    @Test fun quitCoinsAreArmedAndReplaceTheirMilestones() = runTest {
        val scheduler = Scheduler()
        val start = now - 3_600_000L
        val quit = FakeQuitHabits(listOf(habitTracking(1, "Smoking", start)))
        service(FakeGoodHabitRepository(emptyList()), scheduler, FakeNotifiedRewards(), quit = quit).syncOnce()
        val rewards = scheduler.armed.filter { it.kind == NotificationKind.REWARD }
        assertEquals(listOf(start + DAY, start + 3 * DAY), rewards.map { it.triggerAtEpochMillis })
        val milestoneTimes = scheduler.armed.filter { it.kind == NotificationKind.QUIT_MILESTONE }.map { it.triggerAtEpochMillis }.toSet()
        assertTrue(rewards.none { it.triggerAtEpochMillis in milestoneTimes }, "one notification per moment, never both")
        assertEquals(emptyList(), scheduler.posted, "quit coins come from their alarms, not from the sync")
    }

    /**
     * A clock change (or a phone waking from deep sleep) delivers two habits' coin alarms at once while the re-plan
     * runs: whichever comes first posts both rewards as one notification; the others find nothing left to post.
     */
    @Test fun coinAlarmsDeliveredTogetherPostOneNotificationOnce() = runTest {
        val scheduler = Scheduler()
        val notified = FakeNotifiedRewards()
        val quit = FakeQuitHabits(
            listOf(habitTracking(1, "Smoking", now - DAY - 40 * 60_000L), habitTracking(2, "Vaping", now - DAY - 5 * 60_000L)),
        )
        val none = FakeGoodHabitRepository(emptyList())
        val runs = List(3) { launch { service(none, scheduler, notified, quit = quit).syncOnce() } }
        runs.joinAll()
        assertEquals(1, scheduler.posted.size, "one notification for both coins, posted once")
        assertEquals(NotificationCopyType.BADGES_EARNED, scheduler.posted.single().copy?.type)
        assertEquals(setOf("q1:coin:HILAL", "q2:coin:HILAL"), notified.keys)
        assertTrue(scheduler.armed.none { it.kind == NotificationKind.REWARD && it.triggerAtEpochMillis <= now }, "nothing due is armed again")
    }
}
