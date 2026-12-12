package com.adhamelgendy.nixura.domain.notification

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LateNudgePolicyTest {
    private val min = 60_000L
    private fun nudge(slot: String, at: Long, timing: NotificationTiming = NotificationTiming.FLEXIBLE) =
        PlannedNotification(key = "habit:1:$slot", postKey = "habit:1", triggerAtEpochMillis = at, title = "Water", body = "", timing = timing)

    @Test
    fun anHourLateNudgeStillShows() {
        val item = nudge("w600", 0)
        assertTrue(LateNudgePolicy.shouldShow(item, 60 * min, listOf(item, nudge("w720", 120 * min))))
    }

    @Test
    fun aNudgeIsDroppedWhenTheNextOneIsAlreadyDue() {
        val item = nudge("w600", 0)
        assertFalse(LateNudgePolicy.shouldShow(item, 130 * min, listOf(item, nudge("w720", 120 * min))))
    }

    @Test
    fun anotherHabitsNudgeDoesNotReplaceIt() {
        val item = nudge("w600", 0)
        val other = item.copy(key = "habit:2:w720", postKey = "habit:2", triggerAtEpochMillis = 30 * min)
        assertTrue(LateNudgePolicy.shouldShow(item, 60 * min, listOf(item, other)))
    }

    @Test
    fun aNudgeHoursLateIsDropped() {
        assertFalse(LateNudgePolicy.shouldShow(nudge("w600", 0), LateNudgePolicy.MAX_LATE_MILLIS + min, emptyList()))
    }

    @Test
    fun onTimeRemindersAlwaysShow() {
        val item = nudge("d600", 0, NotificationTiming.ON_TIME)
        assertTrue(LateNudgePolicy.shouldShow(item, 10 * 60 * min, listOf(item, nudge("d720", 120 * min))))
    }
}
