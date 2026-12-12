package com.adhamelgendy.nixura.presentation.habits

import com.adhamelgendy.nixura.domain.money.MoneySaved
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class QuitListSummaryTest {
    private fun habit(id: Long, name: String, elapsed: Duration, saved: MoneySaved? = null) = HabitCardUiModel(
        habitId = id, name = name, activeElapsed = elapsed, longestStreakLabel = "", activeStageIndex = 0, stageCount = 6,
        moneySaved = saved,
    )

    @Test
    fun addsClearTimeAndPicksTheLongest() {
        val s = QuitListSummary.of(listOf(habit(1, "Sugar", 3.days), habit(2, "Smoking", 7.days + 1.hours)))
        assertEquals(10.days + 1.hours, s.totalClear)
        assertEquals("Smoking", s.longest?.name)
        assertNull(s.savedMinor)
    }

    @Test
    fun sumsMoneyInMinorUnitsOnlyForOneCurrency() {
        val one = QuitListSummary.of(listOf(habit(1, "A", 1.days, MoneySaved(196_814, 5, "EGP")), habit(2, "B", 1.days, MoneySaved(6, 1, "EGP"))))
        assertEquals(196_820, one.savedMinor)
        assertEquals("EGP", one.currency)
        val mixed = QuitListSummary.of(listOf(habit(1, "A", 1.days, MoneySaved(1, 1, "EGP")), habit(2, "B", 1.days, MoneySaved(1, 1, "USD"))))
        assertNull(mixed.savedMinor)
    }

    @Test
    fun duplicateMatchesNameIgnoringCaseAndCategoryOnlyWhenConfident() {
        val habits = listOf(habit(1, "Smoking ", 1.days), habit(2, "Sugar", 1.days))
        val category = mapOf("Smoking " to "smoking", "Sugar" to "sugar")::get
        assertEquals(1L, duplicateQuitHabit("  smoking", habits, null, category)?.habitId)
        assertEquals(1L, duplicateQuitHabit("cigarettes", habits, "smoking", category)?.habitId)
        assertNull(duplicateQuitHabit("cigarettes", habits, null, category))
        assertNull(duplicateQuitHabit(" ", habits, "smoking", category))
    }
}
