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

    @Test fun everyDayIsDueUntilTheFirstTime() {
        for (n in 1..7) {
            val p = plan(n, sat)
            assertEquals((sat..fri).toList(), p.dueDays, "$n a week")
            assertEquals(Status.DUE_TODAY, p.status)
            assertFalse(p.isBehind)
        }
        // Monday, nothing done yet: still due today (3 a week), with every day after it.
        val monday = plan(3, mon)
        assertEquals(Status.DUE_TODAY, monday.status)
        assertEquals((mon..fri).toList(), monday.dueDays)
    }

    @Test fun createdOnAnyWeekdayItIsDueThatDay() {
        for (createdOn in sat..fri) {
            for (n in 1..7) {
                val p = plan(n, createdOn, created = createdOn)
                assertEquals(Status.DUE_TODAY, p.status, "created ${createdOn - sat}, $n a week")
                assertEquals((createdOn..fri).toList(), p.dueDays)
            }
        }
    }

    @Test fun restDaysCountFromTheFirstTimeItIsDone() {
        assertEquals(listOf(mon, wed), plan(3, sat, sat).dueDays)
        // First done on Tuesday: the two left go on Wednesday and Thursday.
        val tuesday = plan(3, tue, tue)
        assertEquals(Status.DONE_TODAY, tuesday.status)
        assertEquals(listOf(wed, thu), tuesday.dueDays)
    }

    /** Once it is done the first time, doing it on every due day (and only then) never moves the plan. */
    @Test fun followingThePlanNeverMovesIt() {
        for (n in 2..7) {
            val first = plan(n, sat, sat).dueDays
            val done = mutableListOf(sat)
            for (day in sun..fri) {
                val p = plan(n, day, *done.toLongArray())
                if (done.size >= n) {
                    assertEquals(Status.GOAL_MET, p.status)
                } else if (day in first) {
                    assertEquals(Status.DUE_TODAY, p.status, "$n a week, day ${day - sat}")
                    done += day
                    val after = plan(n, day, *done.toLongArray())
                    if (done.size < n) assertEquals(first.first { it > day }, after.nextDueDay, "next after a completion")
                } else {
                    assertEquals(Status.REST_DAY, p.status, "$n a week, day ${day - sat}")
                    assertEquals(first.first { it > day }, p.nextDueDay)
                }
            }
            assertEquals(listOf(sat) + first, done)
        }
    }

    @Test fun afterACompletionItRestsUntilTheNextDueDay() {
        val saturday = plan(3, sat, sat)
        assertEquals(Status.DONE_TODAY, saturday.status)
        assertEquals(listOf(mon, wed), saturday.dueDays)
        val sunday = plan(3, sun, sat)
        assertEquals(Status.REST_DAY, sunday.status)
        assertEquals(mon, sunday.nextDueDay)
    }

    @Test fun anExtraDayPushesTheNextOneFurther() {
        // Done Saturday and (not due) Sunday: one left, spread over Monday to Friday.
        val p = plan(3, sun, sat, sun)
        assertEquals(Status.DONE_TODAY, p.status)
        assertEquals(listOf(wed), p.dueDays)
    }

    @Test fun aMissedDueDayBringsBackEveryDayUntilItIsDone() {
        // Monday was due and missed: from Tuesday every day is due again.
        val tuesday = plan(3, tue, sat)
        assertEquals(Status.DUE_TODAY, tuesday.status)
        assertEquals((tue..fri).toList(), tuesday.dueDays)
        assertEquals(Status.DUE_TODAY, plan(3, wed, sat).status)
        // Done on Tuesday: rest days count from Tuesday again (one left over Wednesday to Friday → Thursday).
        val done = plan(3, tue, sat, tue)
        assertEquals(Status.DONE_TODAY, done.status)
        assertEquals(listOf(thu), done.dueDays)
        assertEquals(Status.REST_DAY, plan(3, wed, sat, tue).status)
    }

    @Test fun catchUpStartsWhenOnlyOneSpareDayIsLeftAfterAMiss() {
        val thursday = plan(3, thu, sat)
        assertEquals(Status.DUE_TODAY, thursday.status)
        assertEquals(listOf(thu, fri), thursday.dueDays)
        assertEquals(2, thursday.remaining)
        assertEquals(2, thursday.daysLeft)
        assertTrue(thursday.isBehind)
        assertFalse(thursday.isLost)
        assertTrue(plan(3, wed, sat).isBehind)
        assertFalse(plan(7, sat).isBehind)
    }

    @Test fun aWeekThatCanNoLongerBeFinishedIsStillDueEveryDay() {
        val p = plan(3, thu)
        assertEquals(Status.DUE_TODAY, p.status)
        assertTrue(p.isLost)
        assertFalse(p.isBehind)
        assertEquals(listOf(thu, fri), p.dueDays)
        // Done today anyway: tomorrow is due too.
        val doneToday = plan(3, thu, thu)
        assertEquals(Status.DONE_TODAY, doneToday.status)
        assertTrue(doneToday.isLost)
        assertEquals(listOf(fri), doneToday.dueDays)
    }

    @Test fun aMetGoalIsSilentAllWeek() {
        for (day in tue..fri) {
            val p = plan(3, day, sat, mon, tue)
            assertEquals(Status.GOAL_MET, p.status)
            assertTrue(p.dueDays.isEmpty())
            assertFalse(p.isLost)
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
        assertEquals(Status.GOAL_MET, plan(3, thu, sat, sun, tue, picked = picked).status)
    }

    @Test fun aPickedDayLeftUndoneGetsOneHeadsUpTheNextDay() {
        val picked = WeekDays.toggle(WeekDays.toggle(WeekDays.toggle(0, 0), 3), 5) // Sat, Tue, Thu
        // Saturday passed undone: Sunday (not picked) is due once, as a heads-up.
        val sunday = plan(3, sun, picked = picked)
        assertEquals(Status.DUE_TODAY, sunday.status)
        assertTrue(sunday.isHeadsUp)
        assertEquals(listOf(sun, tue, thu), sunday.dueDays)
        // Only once: Monday rests until Tuesday.
        val monday = plan(3, mon, picked = picked)
        assertEquals(Status.REST_DAY, monday.status)
        assertFalse(monday.isHeadsUp)
        assertEquals(tue, monday.nextDueDay)
        // Done on the heads-up day: it counts, and nothing more until Tuesday.
        val doneSunday = plan(3, sun, sun, picked = picked)
        assertEquals(Status.DONE_TODAY, doneSunday.status)
        assertEquals(listOf(tue, thu), doneSunday.dueDays)
        // A picked day right after a missed one is the heads-up day too.
        val monTue = WeekDays.toggle(WeekDays.toggle(0, 2), 3)
        assertTrue(plan(2, tue, picked = monTue).isHeadsUp)
        // No heads-up while the picked days are being done.
        assertFalse(plan(3, sun, sat, picked = picked).isHeadsUp)
    }

    /**
     * Every pattern of logs (2^7) for every target and every day of the week: never two due days on one day, never a
     * due day in the past or on a done today; every day due until the first time; every day due once the week is lost.
     */
    @Test fun everyPatternGivesASaneSchedule() {
        for (n in 1..7) {
            for (today in sat..fri) {
                for (bits in 0 until 128) {
                    val done = (0 until 7).filter { bits and (1 shl it) != 0 }.map { sat + it }.filter { it <= today }
                    val p = plan(n, today, *done.toLongArray())
                    val doneToday = today in done
                    val open = ((if (doneToday) today + 1 else today)..fri).toList()
                    val label = "n=$n today=${today - sat} done=${done.map { it - sat }}"
                    assertEquals(p.dueDays.distinct(), p.dueDays, label)
                    assertEquals(p.dueDays.sorted(), p.dueDays, label)
                    assertTrue(p.dueDays.all { it in open }, label)
                    when {
                        p.remaining == 0 -> {
                            assertEquals(Status.GOAL_MET, p.status, label)
                            assertTrue(p.dueDays.isEmpty(), label)
                        }
                        p.isLost -> assertEquals(open, p.dueDays, label)
                        else -> assertTrue(p.dueDays.size >= p.remaining, label)
                    }
                    if (done.isEmpty()) assertEquals(Status.DUE_TODAY, p.status, label)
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
