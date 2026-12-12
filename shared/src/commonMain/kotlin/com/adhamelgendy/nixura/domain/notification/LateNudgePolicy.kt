package com.adhamelgendy.nixura.domain.notification

/**
 * Whether a [NotificationTiming.FLEXIBLE] nudge (water) that the phone delivered late is still worth showing.
 *
 * Phones hold alarms while they sleep and hand them over when the screen wakes; ColorOS can stretch that to an hour
 * or more. The old rule (drop anything over 45 min late) silently threw away most daytime water nudges. Now a late
 * nudge still shows, unless a newer nudge for the same notification is already due (that one is the right moment and
 * replaces it on screen anyway), or it is so late it belongs to another part of the day. Never shown as "you missed it".
 * On-time reminders (events, other habits) always show.
 */
object LateNudgePolicy {

    /** Later than this, a nudge belongs to another part of the day and is dropped. */
    const val MAX_LATE_MILLIS: Long = 3 * 60 * 60_000L

    fun shouldShow(item: PlannedNotification, nowMillis: Long, plan: List<PlannedNotification>): Boolean {
        if (item.timing != NotificationTiming.FLEXIBLE) return true
        if (nowMillis - item.triggerAtEpochMillis > MAX_LATE_MILLIS) return false
        return plan.none {
            it.postKey == item.postKey && it.key != item.key &&
                it.triggerAtEpochMillis > item.triggerAtEpochMillis && it.triggerAtEpochMillis <= nowMillis
        }
    }
}
