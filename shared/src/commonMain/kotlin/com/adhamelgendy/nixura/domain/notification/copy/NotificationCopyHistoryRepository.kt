package com.adhamelgendy.nixura.domain.notification.copy

/**
 * Which templates were actually **shown** lately, per type, on this device (not synced: a second phone starts fresh).
 * Feeds [NotificationCopyPicker]'s `recent`.
 *
 * Who writes: the platform, when it posts a notification that carries a `PlannedNotification.copy`.
 * - Android: `ReminderReceiver`, right after posting (and before the re-plan, so the re-plan already sees it).
 * - iOS: the scheduler is still a no-op. When it is built, record in the `UNUserNotificationCenterDelegate`
 *   (`willPresent` / `didReceive`) from the request's `userInfo`, or, if delivery cannot be observed while the app is
 *   closed, at scheduling time for the soonest request. The history format does not change either way.
 *
 * Who reads: whoever builds a plan. `NotificationSyncService` reads [recent] once per sync and passes it in as plain
 * input (badge notifications, `RewardNotificationPlanner`), keeping planners pure; it also records a reward
 * notification's message when it posts one.
 */
interface NotificationCopyHistoryRepository {
    /** Shown indices per type, newest first, at most [KEEP] each. Types never shown are absent. */
    suspend fun recent(): Map<NotificationCopyType, List<Int>>

    /** Records that [ref] was shown now (moves it to the front if it was already in the list). */
    suspend fun recordShown(ref: CopyRef)

    companion object {
        /** Kept per type: a little more than [NotificationCopyPicker.NO_REPEAT], so it can grow without a migration. */
        const val KEEP = 8
    }
}
