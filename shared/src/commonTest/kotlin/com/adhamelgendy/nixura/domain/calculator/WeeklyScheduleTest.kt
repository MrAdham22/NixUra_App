package com.adhamelgendy.nixura.domain.calculator

import com.adhamelgendy.nixura.domain.calculator.WeeklySchedule.Status
import com.adhamelgendy.nixura.domain.time.CivilCalendar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeeklyScheduleTest {

    /** Saturday 2026-01-10 to Friday 2026-01-16. */
    private val sat = CivilCalendar.dayIndexFromCivil(2026, 1, 10)
    private val sun = sat + 1
    private val mon = sat + 2
    private val tue = sat + 3
    private val wed = sat + 4
    private val thu = sat + 5
    private val fri = sat + 6
    private val longAgo = sat - 100

    private fun plan(target: Int, today: Long, vararg done: Long, created: Long = longAgo, picked: Int? = null) =
        WeeklySchedule.plan(target, created, done.associateWith { 1 }, today, picked)

    @Test fun theWeekStartsOnSaturday() {
        assertEquals(sat, WeeklyGoalCalculator.weekStartOf(thu))
        assertEquals(0, WeekDays.positionOf(sat))
        assertEquals(6, WeekDays.positionOf(fri))
    }

    @Test fun aFreshWeekSpreadsTheDaysEvenly() {
        val expected = mapOf(
            1 to listOf(sat),
            2 to listOf(sat, tue),
            3 to listOf(sat, mon, wed),
            4 to listOf(sat, sun, tue, thu),
            5 to listOf(sat, sun, mon, wed, thu),
            6 to listOf(sat, sun, mon, tue, wed, thu),
            7 to listOf(sat, sun, mon, tue, wed, thu, fri),
        )
        for ((n, days) in expected) {
            val p = plan(n, sat)
            assertEquals(days, p.dueDays, "$n a week")
            assertEquals(Status.DUE_TODAY, p.status)
            assertFalse(p.isBehind)
        }
    }

    @Test fun createdOnAnyWeekdayItStartsThatDayWithTheSmallerGoal() {
        for (createdOn in sat..fri) {
            for (n in 1..7) {
                val p = plan(n, createdOn, created = createdOn)
                val goal = WeeklyGoalCalculator.goalFor(sat, n, createdOn)
                assertEquals(goal, p.dueDays.size, "created ${createdOn - sat}, $n a week")
                assertEquals(createdOn, p.dueDays.first())
                assertTrue(p.dueDays.all { it in createdOn..fri })
                assertEquals(p.dueDays.distinct(), p.dueDays)
            }
        }
    }

    /** Someone who does it every due day (and only then) gets exactly the plan of the week's first day: it never moves. */
    @Test fun followingThePlanNeverMovesIt() {
        for (n in 1..7) {
            val first = plan(n, sat).dueDays
            val done = mutableListOf<Long>()
            for (day in sat..fri) {
                val p = plan(n, day, *done.toLongArray())
                if (day in first) {
                    assertEquals(Status.DUE_TODAY, p.status, "$n a week, day ${day - sat}")
                    done += day
                    val after = plan(n, day, *done.toLongArray())
                    if (done.size < n) {
                        assertEquals(Status.DONE_TODAY, after.status)
                        assertEquals(first.first { it > day }, after.nextDueDay, "next after a completion")
                    } else {
                        assertEquals(Status.GOAL_MET, after.status)
                    }
                } else if (done.size < n) {
                    assertEquals(Status.REST_DAY, p.status, "$n a week, day ${day - sat}")
                    assertEquals(first.first { it > day }, p.nextDueDay)
                } else {
                    assertEquals(Status.GOAL_MET, p.status)
                }
            }
            assertEquals(first, done)
        }
    }

    @Test fun afterACompletionItRestsUntilTheNextDueDay() {
        val saturday = plan(3, sat, sat)
        assertEquals(Status.DONE_TODAY, saturday.status)
        assertEquals(listOf(mon, wed), saturday.dueDays)
        val sunday = plan(3, sun, sat)
        assertEquals(Status.REST_DAY, sunday.status)
        assertEquals(mon, sunday.nextDueDay)
        assertTrue(sunday.dueDays.none { it == sun })
    }

    @Test fun anExtraDayPushesTheNextOneFurther() {
        // Done Saturday and (not due) Sunday: one left, spread over Monday to Friday.
        val p = plan(3, sun, sat, sun)
        assertEquals(Status.DONE_TODAY, p.status)
        assertEquals(listOf(wed), p.dueDays)
    }

    @Test fun aMissedDayIsRecalculatedFromTheRealState() {
        // Monday was due and missed: on Tuesday the two left go on Tuesday and Thursday.
        val p = plan(3, tue, sat)
        assertEquals(Status.DUE_TODAY, p.status)
        assertEquals(listOf(tue, thu), p.dueDays)
        assertFalse(p.isBehind, "2 left with 4 days to go is not behind")
    }

    @Test fun catchUpStartsWhenOnlyOneSpareDayIsLeftAfterAMiss() {
        // Thursday, 1 of 3 done, due days missed: 2 left, 2 days to go.
        val thursday = plan(3, thu, sat)
        assertEquals(Status.DUE_TODAY, thursday.status)
        assertEquals(listOf(thu, fri), thursday.dueDays)
        assertEquals(2, thursday.remaining)
        assertEquals(2, thursday.daysLeft)
        assertTrue(thursday.isBehind)
        // Wednesday: 2 left, 3 days to go (one spare) after a miss: behind as well.
        assertTrue(plan(3, wed, sat).isBehind)
        // Nothing missed yet: a 7-a-week habit on Saturday has no spare day, but it is not behind.
        assertFalse(plan(7, sat).isBehind)
    }

    @Test fun outOfReachIsSilent() {
        val p = plan(3, thu)
        assertEquals(Status.OUT_OF_REACH, p.status)
        assertTrue(p.dueDays.isEmpty())
        assertFalse(p.isBehind)
        assertNull(p.nextDueDay)
    }

    @Test fun aMetGoalIsSilentAllWeek() {
        for (day in tue..fri) {
            val p = plan(3, day, sat, mon, tue)
            assertEquals(Status.GOAL_MET, p.status)
            assertTrue(p.dueDays.isEmpty())
        }
    }

    @Test fun twiceOnOneDayCountsOnce() {
        val p = WeeklySchedule.plan(3, longAgo, mapOf(sat to 3), sun, null)
        assertEquals(1, p.done)
        assertEquals(2, p.remaining)
    }

    @Test fun sevenAWeekIsEveryDay() {
        assertEquals((sat..fri).toList(), plan(7, sat).dueDays)
        assertEquals((tue..fri).toList(), plan(7, tue, sat, sun, mon).dueDays)
    }

    @Test fun pickedDaysOnly() {
        val picked = WeekDays.toggle(WeekDays.toggle(WeekDays.toggle(0, 0), 3), 5) // Sat, Tue, Thu
        assertEquals(3, WeekDays.count(picked))
        assertEquals(listOf(sat, tue, thu), plan(3, sat, picked = picked).dueDays)
        val sunday = plan(3, sun, sat, picked = picked)
        assertEquals(Status.REST_DAY, sunday.status)
        assertEquals(tue, sunday.nextDueDay)
        assertEquals(Status.DUE_TODAY, plan(3, tue, sat, picked = picked).status)
        val tuesdayDone = plan(3, tue, sat, tue, picked = picked)
        assertEquals(Status.DONE_TODAY, tuesdayDone.status)
        assertEquals(listOf(thu), tuesdayDone.dueDays)
        assertEquals(Status.GOAL_MET, plan(3, fri, sat, tue, thu, picked = picked).status)
        // Done on a day that was not picked still counts toward the goal.
        assertEquals(Status.GOAL_MET, plan(3, thu, sat, sun, tue, picked = picked).status)
    }

    /**
     * Every pattern of logs (2^7) for every target and every day of the week: never two due days on one day, never a
     * due day in the past or on a done today, always exactly the days needed while reachable, silent otherwise.
     */
    @Test fun everyPatternGivesASaneSchedule() {
        for (n in 1..7) {
            for (today in sat..fri) {
                for (bits in 0 until 128) {
                    val done = (0 until 7).filter { bits and (1 shl it) != 0 }.map { sat + it }.filter { it <= today }
                    val p = plan(n, today, *done.toLongArray())
                    val doneToday = today in done
                    val label = "n=$n today=${today - sat} done=${done.map { it - sat }}"
                    assertEquals(p.dueDays.distinct(), p.dueDays, label)
                    assertEquals(p.dueDays.sorted(), p.dueDays, label)
                    assertTrue(p.dueDays.all { it in (if (doneToday) today + 1 else today)..fri }, label)
                    when {
                        p.remaining == 0 -> assertEquals(Status.GOAL_MET, p.status, label)
                        p.remaining > p.daysLeft -> assertEquals(Status.OUT_OF_REACH, p.status, label)
                        else -> assertEquals(p.remaining, p.dueDays.size, label)
                    }
                    if (p.status == Status.GOAL_MET || p.status == Status.OUT_OF_REACH) assertTrue(p.dueDays.isEmpty(), label)
                    if (p.isBehind) assertTrue(p.remaining >= p.daysLeft - 1 && p.remaining <= p.daysLeft, label)
                }
            }
        }
    }

    @Test fun storedDaysAreSanitised() {
        assertNull(WeekDays.sanitize(0))
        assertNull(WeekDays.sanitize(null))
        assertEquals(WeekDays.ALL, WeekDays.sanitize(0xFFFF))
    }
}
