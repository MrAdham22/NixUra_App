package com.adhamelgendy.nixura.domain.coach.ai

import com.adhamelgendy.nixura.domain.coach.BodyMilestone
import com.adhamelgendy.nixura.domain.coach.HabitCategory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class AiHabitInsightsTest {
    private val category = HabitCategory(
        id = "test", label = "Test", keywords = emptyList(), whyItMatters = "",
        // Out of order on purpose: the stage works on the sorted timeline.
        milestones = listOf(BodyMilestone(3.days, "Third", ""), BodyMilestone(12.hours, "First", ""), BodyMilestone(1.days, "Second", "")),
        cravingTips = emptyList(),
    )

    @Test
    fun stageIsTheLastMilestoneReachedAndTheNextOne() {
        assertEquals(AiHabitInsights.Stage(null, "First", 12), AiHabitInsights.stage(category, 0.hours))
        assertEquals(AiHabitInsights.Stage("First", "Second", 4), AiHabitInsights.stage(category, 20.hours))
        assertEquals(AiHabitInsights.Stage("Second", "Third", 48), AiHabitInsights.stage(category, 1.days))
        assertEquals(AiHabitInsights.Stage("Third", null, null), AiHabitInsights.stage(category, 30.days))
    }

    @Test
    fun slipTimeNeedsAClearMajority() {
        val evening = 19 * 60
        val morning = 8 * 60
        assertNull(AiHabitInsights.slipTime(emptyList()))
        assertNull(AiHabitInsights.slipTime(listOf(evening)), "one slip is not a pattern")
        assertEquals("evening", AiHabitInsights.slipTime(listOf(evening, evening + 90)))
        assertEquals("evening", AiHabitInsights.slipTime(listOf(evening, morning, evening)))
        assertNull(AiHabitInsights.slipTime(listOf(evening, evening, morning, morning)), "a tie is not a pattern")
    }

    @Test
    fun partsOfTheDayWrapAroundMidnight() {
        assertEquals("night", AiHabitInsights.slipTime(listOf(23 * 60, 2 * 60)))
        assertEquals("morning", AiHabitInsights.slipTime(listOf(5 * 60, 11 * 60 + 59)))
        assertEquals("afternoon", AiHabitInsights.slipTime(listOf(12 * 60, 16 * 60 + 59)))
        assertEquals("evening", AiHabitInsights.slipTime(listOf(17 * 60, 21 * 60 + 59)))
    }
}
