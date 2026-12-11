package com.adhamelgendy.nixura.domain.notification

/**
 * Two notifications planned for (nearly) the same moment come one after the other: each one closer than [GAP_MILLIS]
 * to the one before it moves to [GAP_MILLIS] after it. Pure; the order of equal times follows the list.
 */
object NotificationStagger {
    const val GAP_MILLIS: Long = 2 * 60_000L

    fun spread(notifications: List<PlannedNotification>): List<PlannedNotification> {
        var previous: Long? = null
        return notifications.sortedBy { it.triggerAtEpochMillis }.map { n ->
            val at = previous?.let { maxOf(n.triggerAtEpochMillis, it + GAP_MILLIS) } ?: n.triggerAtEpochMillis
            previous = at
            if (at == n.triggerAtEpochMillis) n else n.copy(triggerAtEpochMillis = at)
        }
    }
}
