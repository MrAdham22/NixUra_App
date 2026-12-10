package com.adhamelgendy.nixura.domain.notification

import kotlin.test.Test
import kotlin.test.assertEquals

class NotificationStaggerTest {

    private val minute = 60_000L
    private fun n(key: String, at: Long) =
        PlannedNotification(key = key, triggerAtEpochMillis = at, title = key, body = "", kind = NotificationKind.GOOD_HABIT)

    @Test fun twoAtOnceComeTwoMinutesApart() {
        val out = NotificationStagger.spread(listOf(n("b", 100 * minute), n("a", 100 * minute), n("c", 101 * minute), n("d", 200 * minute)))
        assertEquals(listOf(100L, 102L, 104L, 200L), out.map { it.triggerAtEpochMillis / minute })
        assertEquals(listOf("b", "a", "c", "d"), out.map { it.key })
    }

    @Test fun farApartNothingMoves() {
        val list = listOf(n("a", 0), n("b", 10 * minute))
        assertEquals(list, NotificationStagger.spread(list))
    }
}
