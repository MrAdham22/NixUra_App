package com.adhamelgendy.nixura.domain.notification

import com.adhamelgendy.nixura.domain.coach.CoachEngine
import com.adhamelgendy.nixura.domain.model.AppSettings
import com.adhamelgendy.nixura.domain.model.Event
import com.adhamelgendy.nixura.domain.model.EventCategory
import com.adhamelgendy.nixura.domain.model.Habit
import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.model.TrackingSnapshot
import com.adhamelgendy.nixura.domain.time.DayCalculator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import com.adhamelgendy.nixura.presentation.strings.stringsFor

class NotificationPlannerTest {
    private val dayCalc = DayCalculator { 0L }
    private val planner = NotificationPlanner(CoachEngine(), dayCalc, { stringsFor(it) })
    private val now = dayCalc.epochMillisOf(2026, 10, 20, 10, 0)

    private fun event(id: Long, daysAhead: Int, vararg leads: Long) = Event(
        id, "Trip", EventCategory.TRAVEL, now + daysAhead.days.inWholeMilliseconds, leads.toList(), now,
    )

    private fun bad(startedAgo: Long) = HabitTracking(
        Habit(7, "Smoking", 0),
        emptyList(),
        TrackingSnapshot(now - startedAgo, startedAgo, startedAgo),
    )

    private fun slipped(atMillis: Long) = HabitTracking(
        Habit(7, "Smoking", 0),
        listOf(com.adhamelgendy.nixura.domain.model.HabitEvent(1, 7, com.adhamelgendy.nixura.domain.model.HabitEventType.RELAPSE, atMillis)),
        TrackingSnapshot(atMillis, now - atMillis, 3.days.inWholeMilliseconds),
    )

    @Test
    fun theFirstCheckInAfterASlipIsAPrivateNewDayNote() {
        // Slipped at 09:00 today (it is 10:00); today's 08:30 check-in has passed, so tomorrow's 08:30 is the note.
        val slipAt = dayCalc.epochMillisOf(2026, 10, 20, 9, 0)
        val checkIns = planner.plan(now, AppSettings(), "A", listOf(slipped(slipAt)), emptyList(), emptyList())
            .filter { it.key.startsWith("daily:") }
        val note = checkIns.first()
        assertEquals(dayCalc.epochMillisOf(2026, 10, 21, 8, 30), note.triggerAtEpochMillis)
        assertTrue(com.adhamelgendy.nixura.domain.relapse.SlipComfort.all.any { it.en.first == note.title && it.id.startsWith("m") }, "a morning note, not the usual check-in")
        // Private: no habit name, no habit link, nothing about slipping.
        listOf(note.title, note.body).forEach { text ->
            assertTrue("Smoking" !in text && "slip" !in text.lowercase() && "relapse" !in text.lowercase(), text)
        }
        assertEquals(null, note.namedHabitId)
        // Only one: the day after is the usual check-in again.
        assertTrue(checkIns.drop(1).none { c -> com.adhamelgendy.nixura.domain.relapse.SlipComfort.all.any { it.en.first == c.title && it.id.startsWith("m") } })
    }

    @Test
    fun aLateNightSlipGetsTheNoteThatSameMorning() {
        val night = dayCalc.epochMillisOf(2026, 10, 20, 1, 0)
        val early = night + 30 * 60_000L
        val first = planner.plan(early, AppSettings(), "A", listOf(slipped(night)), emptyList(), emptyList())
            .first { it.key.startsWith("daily:") && it.triggerAtEpochMillis > early }
        assertEquals(dayCalc.epochMillisOf(2026, 10, 20, 8, 30), first.triggerAtEpochMillis)
        assertTrue(com.adhamelgendy.nixura.domain.relapse.SlipComfort.all.any { it.en.first == first.title && it.id.startsWith("m") })
    }

    @Test
    fun anOldSlipGetsNoNote() {
        val slipAt = now - 3.days.inWholeMilliseconds
        val checkIns = planner.plan(now, AppSettings(), "A", listOf(slipped(slipAt)), emptyList(), emptyList())
            .filter { it.key.startsWith("daily:") }
        assertTrue(checkIns.none { c -> com.adhamelgendy.nixura.domain.relapse.SlipComfort.all.any { it.en.first == c.title && it.id.startsWith("m") } })
    }

    @Test
    fun disabledNotificationsPlanNothing() {
        val plan = planner.plan(now, AppSettings(notificationsEnabled = false), "A", listOf(bad(0)), emptyList(), listOf(event(1, 3, 3_600_000)))
        assertTrue(plan.isEmpty())
    }

    @Test
    fun eventRemindersSkipPastTriggers() {
        val plan = planner.plan(
            now, AppSettings(), "A", emptyList(), emptyList(),
            listOf(event(1, 2, 1.hours.inWholeMilliseconds, 3.days.inWholeMilliseconds, 0L)),
        ).filter { it.key.startsWith("event:") }
        // 3-day lead is already in the past for an event 2 days ahead
        assertEquals(2, plan.size)
        assertTrue(plan.any { it.body == "It's time." })
        assertTrue(plan.any { it.body == "Starts in 1 hour." })
    }

    @Test
    fun remindersALittleLateStayPlannedSoAReplanDoesNotCancelThem() {
        // The event started 5 minutes ago: its "at event time" reminder (5 min late) and its 10-min reminder
        // (15 min late) are still planned; NotificationArming re-arms them only if the OS has not delivered them.
        val event = Event(1, "Trip", EventCategory.TRAVEL, now - 5 * 60_000L, listOf(0L, 600_000L, 2.hours.inWholeMilliseconds), now)
        val plan = planner.plan(now, AppSettings(), "A", emptyList(), emptyList(), listOf(event)).filter { it.key.startsWith("event:") }
        assertEquals(setOf("event:1:0", "event:1:600000"), plan.map { it.key }.toSet()) // the 2-hour one is too late
    }

    @Test
    fun aMilestoneJustReachedStaysPlannedNextToTheNextTwo() {
        val started = 1.days.inWholeMilliseconds + 10 * 60_000L // the 1-day milestone was 10 minutes ago
        val plan = planner.plan(now, AppSettings(), "A", listOf(bad(started)), emptyList(), emptyList())
            .filter { it.key.startsWith("milestone:") }
        assertEquals(listOf(1L, 3L, 7L), plan.map { it.key.split(":")[2].toLong() })
    }

    @Test
    fun aCheckInJustPassedStaysPlanned() {
        val plan = planner.plan(now, AppSettings(dailyCheckInMinutes = 9 * 60 + 50), "A", emptyList(), emptyList(), emptyList())
        val daily = plan.filter { it.key.startsWith("daily:") }
        assertEquals(NotificationPlanner.DAILY_HORIZON_DAYS, daily.size) // today 09:50 (10 min ago) + 13 more days
        assertEquals(now - 10 * 60_000L, daily.first().triggerAtEpochMillis)
    }

    @Test
    fun nextTwoMilestonesAreScheduledAtStartPlusThreshold() {
        val started = 2.days.inWholeMilliseconds + 1
        val plan = planner.plan(now, AppSettings(), "A", listOf(bad(started)), emptyList(), emptyList())
            .filter { it.key.startsWith("milestone:") }
        assertEquals(2, plan.size) // 3d and 7d
        assertEquals(now - started + 3.days.inWholeMilliseconds, plan.first().triggerAtEpochMillis)
    }

    @Test
    fun dailyCheckInsCoverTwoWeeksAtChosenTimeAndAreSorted() {
        val plan = planner.plan(now, AppSettings(dailyCheckInMinutes = 18 * 60), "A", emptyList(), emptyList(), emptyList())
        val daily = plan.filter { it.key.startsWith("daily:") }
        assertEquals(NotificationPlanner.DAILY_HORIZON_DAYS, daily.size)
        assertTrue(daily.all { dayCalc.millisOfDay(it.triggerAtEpochMillis) == 18 * 3_600_000L })
        assertEquals(plan.map { it.triggerAtEpochMillis }.sorted(), plan.map { it.triggerAtEpochMillis })
        assertTrue(plan.all { it.triggerAtEpochMillis > now })
    }

    @Test
    fun checkInAlreadyPassedTodayStartsTomorrow() {
        val plan = planner.plan(now, AppSettings(dailyCheckInMinutes = 8 * 60), "A", emptyList(), emptyList(), emptyList())
        val daily = plan.filter { it.key.startsWith("daily:") }
        assertEquals(NotificationPlanner.DAILY_HORIZON_DAYS - 1, daily.size)
    }

    @Test
    fun keysAreUnique() {
        val plan = planner.plan(now, AppSettings(), "A", listOf(bad(0)), emptyList(), listOf(event(1, 5, 0L, 3_600_000L)))
        assertEquals(plan.size, plan.map { it.key }.toSet().size)
    }

    @Test
    fun notificationsAreWrittenInTheSavedLanguage() {
        val arabic = com.adhamelgendy.nixura.domain.locale.ContentLanguage { "en-US" }
        val kb = com.adhamelgendy.nixura.domain.coach.HabitKnowledgeBase(arabic)
        val arPlanner = NotificationPlanner(CoachEngine(kb, arabic), dayCalc, { stringsFor(it) }, arabic)
        val settings = AppSettings(languageCode = "ar")
        val plan = arPlanner.plan(now, settings, "A", listOf(bad(0)), emptyList(), listOf(event(1, 3, 3_600_000L, 0L)))
        assertTrue(plan.any { it.body == "تبدأ بعد ساعة واحدة." }, plan.toString())
        assertTrue(plan.any { it.body == "حان الوقت." })
        assertTrue(plan.first { it.key.startsWith("daily:") }.title.startsWith("رسالة اليوم"))
        assertTrue(plan.first { it.key.startsWith("milestone:") }.title.startsWith("صامد منذ"))
        // "System default" on an English phone is English.
        val en = arPlanner.plan(now, AppSettings(languageCode = "system"), "A", emptyList(), emptyList(), listOf(event(1, 3, 0L)))
        assertTrue(en.any { it.body == "It's time." })
    }
}
