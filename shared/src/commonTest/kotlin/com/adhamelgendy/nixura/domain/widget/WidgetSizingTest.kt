package com.adhamelgendy.nixura.domain.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WidgetSizingTest {

    @Test
    fun portraitUsesMinWidthAndMaxHeight() {
        // Pixel-style launcher, 3x2 widget: the landscape height (min) is much shorter than the upright one (max).
        assertEquals(276 to 203, WidgetSizing.currentSizeDp(minWidth = 276, minHeight = 110, maxWidth = 440, maxHeight = 203, landscape = false))
    }

    @Test
    fun landscapeUsesMaxWidthAndMinHeight() {
        assertEquals(440 to 110, WidgetSizing.currentSizeDp(minWidth = 276, minHeight = 110, maxWidth = 440, maxHeight = 203, landscape = true))
    }

    @Test
    fun launchersThatReportOneSizeAreUnchanged() {
        // Some launchers (e.g. the Oppo one) report the same min and max: nothing changes for them.
        assertEquals(286 to 186, WidgetSizing.currentSizeDp(286, 186, 286, 186, landscape = false))
        assertEquals(286 to 186, WidgetSizing.currentSizeDp(286, 186, 286, 186, landscape = true))
    }

    @Test
    fun missingValuesFallBackToTheirPartnerThenToDefaults() {
        assertEquals(276 to 150, WidgetSizing.currentSizeDp(minWidth = 276, minHeight = 150, maxWidth = 0, maxHeight = 0, landscape = false))
        assertEquals(300 to 200, WidgetSizing.currentSizeDp(minWidth = 0, minHeight = 0, maxWidth = 300, maxHeight = 200, landscape = false))
        assertEquals(
            WidgetSizing.FALLBACK_WIDTH_DP to WidgetSizing.FALLBACK_HEIGHT_DP,
            WidgetSizing.currentSizeDp(0, 0, 0, 0, landscape = false),
        )
    }

    @Test
    fun prayerWidgetGetsItsArchesAtTheRealUprightHeight() {
        // The bug: a 3x2 prayer widget planned with the landscape height lost its arches; upright it has room.
        val (wLand, hLand) = 276 to 110
        val (w, h) = WidgetSizing.currentSizeDp(276, 110, 440, 203, landscape = false)
        val before = WidgetLayoutPlanner.plan(WidgetKind.GOOD_QUICK_LOG, wLand, hLand, title = "Pray", prayerMarks = 5, prayer = true)
        val after = WidgetLayoutPlanner.plan(WidgetKind.GOOD_QUICK_LOG, w, h, title = "Pray", prayerMarks = 5, prayer = true)
        assertTrue(!before.showPrayerMarks, "planned with the landscape height, the arches did not fit")
        assertTrue(after.showPrayerMarks, "planned with the upright height, the arches show")
    }
}
