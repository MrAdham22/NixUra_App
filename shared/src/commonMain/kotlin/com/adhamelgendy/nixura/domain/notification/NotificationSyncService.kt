package com.adhamelgendy.nixura.domain.notification

import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.locale.ContentLanguage
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyHistoryRepository
import com.adhamelgendy.nixura.domain.reward.JourneyBuilder
import com.adhamelgendy.nixura.domain.reward.RewardNotifiedRepository
import com.adhamelgendy.nixura.domain.reward.SeenRewardsRepository
import com.adhamelgendy.nixura.domain.reminder.HabitReminderPlanner
import com.adhamelgendy.nixura.domain.reminder.ReminderDeviceRepository
import com.adhamelgendy.nixura.domain.reminder.ReminderDeviceState
import com.adhamelgendy.nixura.domain.repository.EventRepository
import com.adhamelgendy.nixura.domain.repository.GoodHabitRepository
import com.adhamelgendy.nixura.domain.repository.HabitTrackingRepository
import com.adhamelgendy.nixura.domain.repository.PreferencesRepository
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf

/**
 * Keeps the OS-level scheduled notifications in sync with app data.
 * Runs while the app UI is open ([run]); background paths (a widget "+", a notification button, a delivered good-habit
 * reminder, the daily refresh, boot / clock changes) call [syncOnce]. The OS then fires the notifications on its own.
 */
class NotificationSyncService(
    private val tracking: HabitTrackingRepository,
    private val goodHabits: GoodHabitRepository,
    private val events: EventRepository,
    private val preferences: PreferencesRepository,
    private val planner: NotificationPlanner,
    private val scheduler: NotificationScheduler,
    private val clock: Clock,
    /** Re-plans when the shown language changes (the texts are written in it). */
    private val language: ContentLanguage = ContentLanguage.English,
    /** Good-habit reminders (phase C); `null` in tests that only cover events, milestones and the check-in. */
    private val reminderPlanner: HabitReminderPlanner? = null,
    private val reminderDevice: ReminderDeviceRepository? = null,
    /** The opt-in "Today" notification (phase D). It follows every re-plan. */
    private val todayBuilder: TodaySummaryBuilder? = null,
    private val today: TodayPresenter = NoOpTodayPresenter,
    /**
     * Where [run] plans and arms. Planning writes every reminder's text (habit name matching included) and arming is
     * one system call per alarm, so it stays off the main thread: on a cold start it held the first screen back.
     */
    private val workContext: CoroutineContext = Dispatchers.Default,
    /** Badge notifications; `null` in tests that do not cover them. With it come the four below. */
    private val rewardPlanner: RewardNotificationPlanner? = null,
    private val journeys: JourneyBuilder? = null,
    private val seenRewards: SeenRewardsRepository? = null,
    private val notifiedRewards: RewardNotifiedRepository? = null,
    /** What the copy pools showed lately on this phone (no repeats); `null` = nothing known. */
    private val copyHistory: NotificationCopyHistoryRepository? = null,
    /** A reward earned while the app is on screen plays in the app: [syncOnce] posts nothing then. */
    private val foreground: AppForeground = NeverInForeground,
) {
    suspend fun run() = withContext(workContext) {
        plans().distinctUntilChanged().collect(::apply)
    }

    /**
     * Re-arms once, for background work that changed data while no screen is open (alarms are per device), and posts
     * the rewards that are due now as one notification ([deliverDueRewards]). A reward alarm runs it too, so whichever
     * comes first (the alarm, a batch of late alarms, the clock-change re-plan) posts them all and the rest post nothing.
     */
    suspend fun syncOnce() = withContext(workContext) {
        deliveryLock.withLock {
            val plan = plans().first()
            if (deliverDueRewards(plan)) apply(plans().first()) else apply(plan)
        }
    }

    /**
     * Posts every reward due now, quit coins whose moment has passed and good-habit rewards earned in the background
     * (a widget "+", a notification button), as ONE notification, unless the app is on screen (it plays them itself).
     * Either way they are remembered as notified, so no re-plan, restart, reboot or second alarm posts them again.
     * Returns whether anything was due (then the plan is built again without them).
     */
    private suspend fun deliverDueRewards(plan: SyncPlan): Boolean {
        val planner = rewardPlanner ?: return false
        val now = clock.nowEpochMillis()
        val due = plan.notifications.filter { it.kind == NotificationKind.REWARD && it.triggerAtEpochMillis <= now } +
            listOfNotNull(plan.dueReward)
        val item = planner.merge(due, plan.language, plan.recentCopy) ?: return false
        val keys = RewardNotificationPlanner.rewardKeysOf(item.key)
        if (RewardNotificationPlanner.shouldPost(keys, plan.seenRewards, foreground.isInForeground())) {
            scheduler.postNow(item)
            item.copy?.let { copyHistory?.recordShown(it) }
        }
        notifiedRewards?.markNotified(keys)
        return true
    }

    /** Only redraws "Today" (its refresh moment, boot, coming back to the app, "Hide today"). Arms nothing. */
    suspend fun refreshToday() = withContext(workContext) {
        today.show(plans().first().today)
    }

    private data class SyncPlan(
        val notifications: List<PlannedNotification>,
        val hiddenHabitIds: Set<Long>,
        val today: TodayState,
        /** Good-habit rewards to post now ([syncOnce] only: while the app is open it plays them itself). */
        val dueReward: PlannedNotification? = null,
        val language: String = com.adhamelgendy.nixura.domain.locale.AppLocales.ENGLISH,
        val seenRewards: Set<String>? = null,
        val recentCopy: Map<NotificationCopyType, List<Int>> = emptyMap(),
    )

    private companion object {
        /** One delivery at a time in the process: alarms delivered together must not post the same rewards twice. */
        val deliveryLock = Mutex()
    }

    private fun apply(plan: SyncPlan) {
        scheduler.replaceAll(plan.notifications)
        scheduler.withdrawNamesOf(plan.hiddenHabitIds)
        today.show(plan.today)
    }

    private fun plans(): Flow<SyncPlan> = combine(
        tracking.observeActiveHabitTracking(),
        goodHabits.observeGoodHabits(),
        events.observeEvents(),
        combine(preferences.observeSettings(), language.current) { settings, _ -> settings },
        combine(preferences.observeProfile(), reminderDevice?.observe() ?: flowOf(ReminderDeviceState())) { profile, device -> profile to device },
    ) { bad, good, upcoming, settings, (profile, device) ->
        val now = clock.nowEpochMillis()
        val shownLanguage = language.update(settings.languageCode)
        // Badge notifications (read once per plan, so the planners stay pure). Off with the app-wide switch.
        val rewardsOn = settings.notificationsEnabled && rewardPlanner != null
        val seen = if (rewardsOn) seenRewards?.seen() else null
        val notified = if (rewardsOn) notifiedRewards?.notified().orEmpty() else emptySet()
        val recent = if (rewardsOn) copyHistory?.recent().orEmpty() else emptyMap()
        val rewardMoments = if (rewardsOn) rewardPlanner!!.momentsByHabit(now, bad) else emptyMap()
        val rewards = if (rewardsOn) rewardPlanner!!.planAhead(now, shownLanguage, bad, seen, notified, recent) else emptyList()
        val dueReward = if (rewardsOn && journeys != null) {
            rewardPlanner!!.dueNow(now, shownLanguage, journeys.build(now, bad, good), seen, notified, recent)
        } else {
            null
        }
        val base = planner.plan(now, settings, profile.name, bad, good, upcoming, rewardMoments) + rewards
        // The app-wide switch in Settings turns habit reminders off too.
        val reminders = if (settings.notificationsEnabled && reminderPlanner != null) {
            reminderPlanner.plan(now, shownLanguage, good, device)
        } else {
            emptyList()
        }
        // Two moments that fall together come a couple of minutes apart instead of at once.
        val notifications = NotificationStagger.spread(base + reminders)
        SyncPlan(
            notifications = notifications,
            hiddenHabitIds = bad.filter { it.habit.hideNameOutside }.map { it.habit.id }.toSet(),
            today = todayBuilder?.build(now, shownLanguage, settings, good, bad, upcoming, notifications.filter { it.kind == NotificationKind.GOOD_HABIT }, device) ?: TodayState.Off,
            dueReward = dueReward,
            language = shownLanguage,
            seenRewards = seen,
            recentCopy = recent,
        )
    }
}
