package com.adhamelgendy.nixura.presentation.components.themeanim

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WorkoutGrowthTest {

    @Test
    fun aDailyHabitGrowsOneSizePerStreakWeek() {
        assertEquals(listOf(0, 0, 1, 1, 2, 3, 3), listOf(0, 6, 7, 13, 14, 21, 400).map { WorkoutGrowth.level(it, weekly = false) })
    }

    @Test
    fun aWeeklyHabitsStreakIsAlreadyInWeeks() {
        assertEquals(listOf(0, 1, 2, 3, 3), listOf(0, 1, 2, 3, 52).map { WorkoutGrowth.level(it, weekly = true) })
        assertEquals(0, WorkoutGrowth.level(-4, weekly = true))
    }

    @Test
    fun noGrowthAtLevelZeroAndNeverSmallerAsHeGrows() {
        WorkoutGrowth.Part.entries.forEach { part ->
            assertEquals(1f, part.scaleX(0))
            assertEquals(1f, part.scaleY(0))
            (1..WorkoutGrowth.MAX_LEVEL).forEach { level ->
                assertTrue(part.scaleX(level) >= part.scaleX(level - 1) && part.scaleY(level) >= part.scaleY(level - 1), "$part shrank at $level")
            }
            assertTrue(part.scaleX(WorkoutGrowth.MAX_LEVEL) > 1f || part.scaleY(WorkoutGrowth.MAX_LEVEL) > 1f, "$part never grows")
            // Past the top level he stays the same size, and no part more than doubles.
            assertEquals(part.scaleY(WorkoutGrowth.MAX_LEVEL), part.scaleY(WorkoutGrowth.MAX_LEVEL + 5))
            assertTrue(part.scaleX(WorkoutGrowth.MAX_LEVEL) < 2f && part.scaleY(WorkoutGrowth.MAX_LEVEL) < 2f)
        }
    }

    @Test
    fun aPercentSourceComesBackAsAFactor() {
        // Compottie hands 100 (percent) and reads the answer as a factor: 115% must come back as 1.15, not 115.
        assertEquals(1.15f, WorkoutGrowth.grownAxis(100f, 1.15f), 0.0001f)
        assertEquals(1.495f, WorkoutGrowth.grownAxis(130f, 1.15f), 0.0001f)
        // Mirrored arms (-100) keep their sign; hidden parts (0) stay hidden; a source already a factor passes through.
        assertEquals(-1.15f, WorkoutGrowth.grownAxis(-100f, 1.15f), 0.0001f)
        assertEquals(0f, WorkoutGrowth.grownAxis(0f, 1.3f))
        assertEquals(1.15f, WorkoutGrowth.grownAxis(1f, 1.15f), 0.0001f)
    }
}
