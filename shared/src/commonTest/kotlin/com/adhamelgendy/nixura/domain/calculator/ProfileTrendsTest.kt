package com.adhamelgendy.nixura.domain.calculator

import com.adhamelgendy.nixura.domain.model.GoodHabit
import com.adhamelgendy.nixura.domain.model.GoodHabitLog
import com.adhamelgendy.nixura.domain.model.GoodHabitWithLogs
import com.adhamelgendy.nixura.domain.model.Habit
import com.adhamelgendy.nixura.domain.model.HabitEvent
import com.adhamelgendy.nixura.domain.model.HabitEventType
import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.model.TrackingSnapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProfileTrendsTest {

    private val day = 86_400_000L
    private val now = 100 * day

    private fun quitHabit(vararg events: Pair<HabitEventType, Long>) = HabitTracking(
        Habit(1, "x", 0),
        events.mapIndexed { i, (type, at) -> HabitEvent(i.toLong(), 1, type, at) },
        TrackingSnapshot(0, 0, 0),
    )

    @Test fun samplesThirtyDaysEveryThreeDaysOldestFirst() {
        assertEquals(11, ProfileTrends.sampleOffsets.size)
        assertEquals(30, ProfileTrends.sampleOffsets.first())
        assertEquals(0, ProfileTrends.sampleOffsets.last())
    }

    @Test fun quitTrendClimbsWhileClearAndSkipsDaysBeforeTheStart() {
        val trend = ProfileTrends.quit(listOf(quitHabit(HabitEventType.TRACKING_START to now - 15 * day)), now)
        assertNull(trend.points.first()) // 30 days ago the habit did not exist yet
        assertEquals(50, trend.points.last()) // 15 of 30 days clear
        assertEquals(50, trend.change)
    }

    @Test fun aRelapseDropsTheQuitTrend() {
        val habit = quitHabit(HabitEventType.TRACKING_START to now - 40 * day, HabitEventType.RELAPSE to now - 3 * day)
        val trend = ProfileTrends.quit(listOf(habit), now)
        assertEquals(100, trend.points[trend.points.size - 3]) // 6 days ago: 34 days clear
        assertEquals(0, trend.points[trend.points.size - 2]) // the moment of the slip
        assertEquals(10, trend.points.last()) // 3 of 30 days since the slip
    }

    @Test fun disciplineTrendScoresEachSampleDay() {
        val today = 100L
        val logs = ((today - 6)..today).map { GoodHabitLog(1, it, 1) } // only the last week done
        val h = GoodHabitWithLogs(GoodHabit(1, "w", 1, null, 0), logs)
        val trend = ProfileTrends.discipline(listOf(h), today) { 0L }
        assertEquals(0, trend.points.first())
        assertEquals(100, trend.points.last())
        assertEquals(100, trend.change)
    }

    @Test fun daysWithAppCountsTodayAsDayOne() {
        assertEquals(0, ProfileTrends.daysWithApp(null, 50))
        assertEquals(1, ProfileTrends.daysWithApp(50, 50))
        assertEquals(27, ProfileTrends.daysWithApp(24, 50))
    }
}
