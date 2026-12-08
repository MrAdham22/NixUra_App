package com.adhamelgendy.nixura.domain.calculator

import com.adhamelgendy.nixura.domain.calculator.WeeklySchedule.Status
import com.adhamelgendy.nixura.domain.model.GoodHabit
import com.adhamelgendy.nixura.domain.model.GoodHabitLog
import com.adhamelgendy.nixura.domain.model.GoodHabitWithLogs
import com.adhamelgendy.nixura.domain.time.CivilCalendar
import com.adhamelgendy.nixura.presentation.goodhabits.GoodHabitUi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** "Today: x of y done" counts a weekly habit only on its due days or when it was done today. */
class WeeklyCountsTodayTest {

    /** Saturday 2026-01-10 to Friday 2026-01-16. */
    private val sat = CivilCalendar.dayIndexFromCivil(2026, 1, 10)
    private val sun = sat + 1
    private val mon = sat + 2

    /** Sat, Mon, Wed picked: Sunday is a rest day. */
    private val picked = (1 shl 0) or (1 shl 2) or (1 shl 4)

    private fun weekly(vararg done: Long, days: Int? = picked) = GoodHabitWithLogs(
        GoodHabit(1, "Run", 1, createdAtEpochMillis = 0, weeklyTarget = 3, weeklyDays = days),
        done.map { GoodHabitLog(1, it, 1) },
    )

    private fun stats(item: GoodHabitWithLogs, today: Long) = GoodHabitStatsCalculator.compute(item, today, sat - 100)

    @Test fun aRestDayIsNotCounted() {
        val s = stats(weekly(sat), sun)
        assertEquals(Status.REST_DAY, s.weekStatus)
        assertFalse(s.countsToday)
    }

    @Test fun aDueDayIsCountedAsPending() {
        val s = stats(weekly(sat), mon)
        assertEquals(Status.DUE_TODAY, s.weekStatus)
        assertTrue(s.countsToday)
        assertFalse(s.settledToday)
    }

    @Test fun doneTodayIsCountedAsDoneEvenOnARestDay() {
        val s = stats(weekly(sat, sun), sun)
        assertTrue(s.countsToday)
        assertTrue(s.settledToday)
    }

    @Test fun theDayThatMeetsTheGoalStaysCountedAsDone() {
        val s = stats(weekly(sat, sun, mon), mon)
        assertEquals(Status.GOAL_MET, s.weekStatus)
        assertTrue(s.countsToday)
        assertTrue(s.settledToday)
    }

    @Test fun aGoalMetEarlierInTheWeekAndOutOfReachDropOut() {
        assertFalse(stats(weekly(sat, sun, mon), mon + 1).countsToday)
        val lost = stats(weekly(days = null), sat + 5) // Thursday, nothing done, 3 needed
        assertEquals(Status.OUT_OF_REACH, lost.weekStatus)
        assertFalse(lost.countsToday)
    }

    @Test fun aDailyHabitAlwaysCounts() {
        val daily = GoodHabitWithLogs(GoodHabit(2, "Read", 1, createdAtEpochMillis = 0), emptyList())
        assertTrue(stats(daily, sun).countsToday)
    }

    @Test fun theBuildTabModelUsesTheSameRule() {
        fun ui(status: Status?, done: Boolean = false) = GoodHabitUi(
            id = 1, name = "Run", dailyTarget = 1, colorArgb = null, todayCount = if (done) 1 else 0, doneToday = done,
            currentStreak = 0, bestStreak = 0, totalTimesDone = 0, daysCompleted = 0, completion7 = 0f, completion30 = 0f,
            countsByDay = emptyMap(), createdDayIndex = 0, weeklyTarget = 3, weekStatus = status,
        )
        assertFalse(ui(Status.REST_DAY).countsToday)
        assertTrue(ui(Status.DUE_TODAY).countsToday)
        assertTrue(ui(Status.DONE_TODAY, done = true).countsToday)
        assertFalse(ui(Status.GOAL_MET).countsToday)
        assertFalse(ui(Status.OUT_OF_REACH).countsToday)
    }
}
