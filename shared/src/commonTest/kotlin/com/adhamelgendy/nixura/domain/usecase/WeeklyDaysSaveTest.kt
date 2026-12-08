package com.adhamelgendy.nixura.domain.usecase

import com.adhamelgendy.nixura.data.local.entity.GoodHabitEntity
import com.adhamelgendy.nixura.data.mapper.toDomain
import com.adhamelgendy.nixura.data.sync.GoodHabitPayload
import com.adhamelgendy.nixura.data.sync.SyncJson
import com.adhamelgendy.nixura.domain.calculator.WeekDays
import com.adhamelgendy.nixura.domain.coach.HabitKnowledgeBase
import com.adhamelgendy.nixura.domain.model.GoodHabitWithLogs
import com.adhamelgendy.nixura.domain.repository.GoodHabitRepository
import com.adhamelgendy.nixura.domain.theme.HabitTheme
import com.adhamelgendy.nixura.domain.theme.HabitThemeDetector
import com.adhamelgendy.nixura.domain.theme.WaterGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The weekly "Advanced" days: stored with the habit, keeping the weekly target equal to the days picked (Room v11). */
class WeeklyDaysSaveTest {

    private class Repo : GoodHabitRepository {
        var weeklyTarget: Int? = null
        var weeklyDays: Int? = -1
        override fun observeGoodHabits(): Flow<List<GoodHabitWithLogs>> = emptyFlow()
        override suspend fun create(name: String, dailyTarget: Int, colorArgb: Long?, weeklyTarget: Int?, theme: HabitTheme, water: WaterGoal?, weeklyDays: Int?): Long {
            this.weeklyTarget = weeklyTarget
            this.weeklyDays = weeklyDays
            return 1
        }
        override suspend fun update(id: Long, name: String, dailyTarget: Int, colorArgb: Long?, weeklyTarget: Int?, theme: HabitTheme, water: WaterGoal?, weeklyDays: Int?) {
            this.weeklyTarget = weeklyTarget
            this.weeklyDays = weeklyDays
        }
        override suspend fun archive(id: Long) = Unit
        override suspend fun setReminder(id: Long, reminder: com.adhamelgendy.nixura.domain.reminder.HabitReminderSettings) = Unit
        override suspend fun setCount(id: Long, dayIndex: Long, count: Int) = Unit
    }

    private val themes = HabitThemeDetector(HabitKnowledgeBase())
    private val repo = Repo()
    private val satTueThu = WeekDays.toggle(WeekDays.toggle(WeekDays.toggle(0, 0), 3), 5)

    @Test fun pickedDaysSetTheWeeklyTarget() = runTest {
        CreateGoodHabitUseCase(repo, themes)("Dandruff shampoo", 1, null, weeklyTarget = 5, weeklyDays = satTueThu)
        assertEquals(3, repo.weeklyTarget)
        assertEquals(satTueThu, repo.weeklyDays)
        UpdateGoodHabitUseCase(repo, themes)(1, "Dandruff shampoo", 1, null, weeklyTarget = 3, weeklyDays = WeekDays.toggle(satTueThu, 5))
        assertEquals(2, repo.weeklyTarget)
    }

    @Test fun automaticDaysStoreNothing() = runTest {
        CreateGoodHabitUseCase(repo, themes)("Gym", 1, null, weeklyTarget = 3)
        assertEquals(3, repo.weeklyTarget)
        assertNull(repo.weeklyDays)
        // A daily habit never stores days, even if some were passed.
        CreateGoodHabitUseCase(repo, themes)("Read", 1, null, weeklyTarget = null, weeklyDays = satTueThu)
        assertNull(repo.weeklyTarget)
        assertNull(repo.weeklyDays)
    }

    @Test fun noDayPickedIsRefused() = runTest {
        val result = CreateGoodHabitUseCase(repo, themes)("Gym", 1, null, weeklyTarget = 3, weeklyDays = 0)
        assertTrue(result.isFailure)
    }

    /** Rows migrated from v10 have `weekly_days` null: daily and weekly habits read as automatic days. */
    @Test fun migratedRowsAreAutomatic() {
        val weekly = GoodHabitEntity(id = 1, name = "Gym", dailyTarget = 1, createdAtEpochMillis = 0, weeklyTarget = 3)
        val daily = GoodHabitEntity(id = 2, name = "Read", dailyTarget = 1, createdAtEpochMillis = 0)
        assertNull(weekly.toDomain(HabitTheme.DEFAULT).weeklyDays)
        assertNull(daily.toDomain(HabitTheme.DEFAULT).weeklyDays)
        // Stored days read back; a daily row with stray days, or out-of-range bits, is cleaned.
        assertEquals(satTueThu, weekly.copy(weeklyDays = satTueThu).toDomain(HabitTheme.DEFAULT).weeklyDays)
        assertNull(daily.copy(weeklyDays = satTueThu).toDomain(HabitTheme.DEFAULT).weeklyDays)
        assertEquals(WeekDays.ALL, weekly.copy(weeklyDays = 0xFFFF).toDomain(HabitTheme.DEFAULT).weeklyDays)
        assertNull(weekly.copy(weeklyDays = 0).toDomain(HabitTheme.DEFAULT).weeklyDays)
    }

    /** The picked days travel with the habit's synced record; a record from an older build has none (automatic). */
    @Test fun pickedDaysAreSynced() {
        val json = SyncJson.encodeToString(GoodHabitPayload.serializer(), GoodHabitPayload("Gym", 1, createdAt = 0, weeklyTarget = 3, weeklyDays = satTueThu))
        assertEquals(satTueThu, SyncJson.decodeFromString(GoodHabitPayload.serializer(), json).weeklyDays)
        val old = """{"name":"Gym","dailyTarget":1,"createdAt":0,"weeklyTarget":3}"""
        assertNull(SyncJson.decodeFromString(GoodHabitPayload.serializer(), old).weeklyDays)
    }
}
