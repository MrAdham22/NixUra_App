package com.adhamelgendy.nixura.domain.usecase

import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.coach.HabitKnowledgeBase
import com.adhamelgendy.nixura.domain.coach.ai.AiHabitInsights
import com.adhamelgendy.nixura.domain.model.Event
import com.adhamelgendy.nixura.domain.model.EventCategory
import com.adhamelgendy.nixura.domain.model.GoodHabit
import com.adhamelgendy.nixura.domain.model.GoodHabitLog
import com.adhamelgendy.nixura.domain.model.GoodHabitWithLogs
import com.adhamelgendy.nixura.domain.model.Habit
import com.adhamelgendy.nixura.domain.model.HabitEvent
import com.adhamelgendy.nixura.domain.model.HabitEventType
import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.model.TrackingSnapshot
import com.adhamelgendy.nixura.domain.money.CostUnit
import com.adhamelgendy.nixura.domain.money.HabitCost
import com.adhamelgendy.nixura.domain.repository.EventRepository
import com.adhamelgendy.nixura.domain.repository.GoodHabitRepository
import com.adhamelgendy.nixura.domain.repository.HabitTrackingRepository
import com.adhamelgendy.nixura.domain.time.DayCalculator
import com.adhamelgendy.nixura.domain.time.TimeZoneOffsetProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

/** The AI is told where each habit stands, from the app's own data and catalog. */
class BuildAiContextUseCaseTest {
    private val days = DayCalculator(TimeZoneOffsetProvider { 0L })
    private val now = days.epochMillisOf(2026, 11, 28, 12, 0)
    private val clock = object : Clock { override fun nowEpochMillis() = now }
    private val knowledge = HabitKnowledgeBase()
    private val hour = 3_600_000L

    private fun quit(id: Long, name: String, streakHours: Long, relapseHours: List<Int> = emptyList(), cost: HabitCost? = null) = HabitTracking(
        Habit(id, name, createdAtEpochMillis = now - 30 * 24 * hour, cost = cost, hideNameOutside = id == 2L),
        relapseHours.mapIndexed { i, h -> HabitEvent(i.toLong(), id, HabitEventType.RELAPSE, days.epochMillisOf(2026, 11, 10 + i, h, 0)) },
        TrackingSnapshot(now - streakHours * hour, streakHours * hour, 200 * hour),
    )

    private class Quits(val list: List<HabitTracking>) : HabitTrackingRepository {
        override fun observeActiveHabitTracking(): Flow<List<HabitTracking>> = flowOf(list)
        override suspend fun createHabitAndStartTracking(name: String, startAtEpochMillis: Long, colorArgb: Long?, cost: HabitCost?, hideNameOutside: Boolean) = error("unused")
        override suspend fun recordRelapse(habitId: Long, atEpochMillis: Long) = error("unused")
        override suspend fun updateHabit(habitId: Long, name: String, colorArgb: Long?, hideNameOutside: Boolean) = error("unused")
        override suspend fun setHideNameOutside(habitId: Long, hidden: Boolean) = error("unused")
        override suspend fun updateCost(habitId: Long, cost: HabitCost?) = error("unused")
        override suspend fun archiveHabit(habitId: Long, atEpochMillis: Long) = error("unused")
    }

    private class Goods(val list: List<GoodHabitWithLogs>) : GoodHabitRepository {
        override fun observeGoodHabits(): Flow<List<GoodHabitWithLogs>> = flowOf(list)
        override suspend fun create(name: String, dailyTarget: Int, colorArgb: Long?, weeklyTarget: Int?, theme: com.adhamelgendy.nixura.domain.theme.HabitTheme, water: com.adhamelgendy.nixura.domain.theme.WaterGoal?, weeklyDays: Int?) = error("unused")
        override suspend fun update(id: Long, name: String, dailyTarget: Int, colorArgb: Long?, weeklyTarget: Int?, theme: com.adhamelgendy.nixura.domain.theme.HabitTheme, water: com.adhamelgendy.nixura.domain.theme.WaterGoal?, weeklyDays: Int?) = error("unused")
        override suspend fun archive(id: Long) = error("unused")
        override suspend fun setReminder(id: Long, reminder: com.adhamelgendy.nixura.domain.reminder.HabitReminderSettings) = error("unused")
        override suspend fun setCount(id: Long, dayIndex: Long, count: Int) = error("unused")
    }

    private object NoEvents : EventRepository {
        override fun observeEvents(): Flow<List<Event>> = flowOf(emptyList())
        override suspend fun create(title: String, category: EventCategory, targetAtEpochMillis: Long, reminderLeadMillis: List<Long>) = error("unused")
        override suspend fun update(id: Long, title: String, category: EventCategory, targetAtEpochMillis: Long, reminderLeadMillis: List<Long>) = error("unused")
        override suspend fun delete(id: Long) = error("unused")
    }

    private val cigarettes = HabitCost("Cigarettes", CostUnit.CIGARETTE, unitsPerDay = 20.0, pricePerPackMinor = 10_000, unitsPerPack = 20, currency = "EGP")
    private val quits = listOf(
        quit(1, "Smoking", streakHours = 50, relapseHours = listOf(20, 21, 9), cost = cigarettes),
        quit(2, "Alcohol", streakHours = 5),
        quit(3, "Zorblaxing", streakHours = 100),
    )
    private val today = days.dayIndexOf(now)
    private val water = GoodHabitWithLogs(
        GoodHabit(7, "Water", dailyTarget = 2, createdAtEpochMillis = now - 20 * 24 * hour),
        (0L..6L).filter { it != 3L }.map { GoodHabitLog(7, today - it, 2) },
    )
    private val build = BuildAiContextUseCase(Quits(quits), Goods(listOf(water)), NoEvents, clock, days, knowledge)

    @Test
    fun quitHabitsCarryTheirTimelineSlipsAndSavings() = runTest {
        val smoking = build().quit.first()
        val expected = AiHabitInsights.stage(knowledge.match("Smoking"), (50 * hour).milliseconds)
        assertEquals(expected.reached, smoking.stage)
        assertEquals(expected.next, smoking.next)
        assertEquals(expected.nextInHours, smoking.nextInHours)
        assertEquals("evening", smoking.slipTime)
        // 20 a day from a 100 EGP pack of 20, for 50 hours.
        assertEquals("EGP 208", smoking.saved)
    }

    @Test
    fun anUnknownHabitGetsNoMadeUpTimeline() = runTest {
        val unknown = build().quit.last()
        assertNull(unknown.stage)
        assertNull(unknown.next)
        assertNull(unknown.safety)
        assertNull(unknown.saved)
    }

    @Test
    fun tipsGoToTheHabitInFocusOrTheFirstTwo() = runTest {
        val plain = build().quit
        assertTrue(plain[0].tips.isNotEmpty() && plain[1].tips.isNotEmpty())
        assertTrue(plain[2].tips.isEmpty())
        assertTrue(plain.all { it.tips.size <= 2 })

        val focused = build(focusHabitId = 3).quit
        assertEquals(listOf(false, false, true), focused.map { it.tips.isNotEmpty() })
    }

    @Test
    fun aHiddenNameIsStillSentToTheAiByOwnerDecision() = runTest {
        val alcohol = build().quit[1]
        assertEquals("Alcohol", alcohol.name)
        assertNotNull(alcohol.safety, "stopping alcohol can be risky, so its safety note goes along")
    }

    @Test
    fun goodHabitsCarryBestStreakAndTheLastSevenDays() = runTest {
        val w = build().build.single()
        assertEquals(3, w.streak)
        assertEquals(3, w.best)
        assertEquals(86, w.last7Percent)
    }
}
