package com.adhamelgendy.nixura.presentation.components.themeanim

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WorkoutFigureLayoutTest {

    // Page width, page height, empty space under the form: narrow phone, tall phone, tablet, landscape, a big gap.
    private val pages = listOf(
        Triple(360f, 800f, 180f), Triple(412f, 915f, 320f), Triple(800f, 1280f, 500f),
        Triple(915f, 412f, 120f), Triple(360f, 800f, 700f),
    )

    private fun canvasWidth(h: Float, g: Float) = WorkoutFigureLayout.canvasHeight(g, h) / WorkoutFigureLayout.ASPECT

    @Test
    fun heStartsAndEndsFullyOffScreenAtAnySize() {
        pages.forEach { (w, h, g) ->
            val canvas = canvasWidth(h, g)
            assertEquals(0f, WorkoutFigureLayout.visibleShare(0f, w, canvas), "first frame, $w x $h, gap $g")
            assertEquals(0f, WorkoutFigureLayout.visibleShare(WorkoutFigureLayout.FRAMES - 1f, w, canvas), "last frame, $w x $h, gap $g")
        }
    }

    @Test
    fun heIsFullyOnScreenWhileWorkingOut() {
        pages.forEach { (w, h, g) ->
            val canvas = canvasWidth(h, g)
            listOf(77f, 150f, 217f, 276f).forEach { f ->
                assertEquals(1f, WorkoutFigureLayout.visibleShare(f, w, canvas), "frame $f, $w x $h, gap $g")
                assertEquals(0f, WorkoutFigureLayout.extraShift(f, canvas, WorkoutFigureLayout.stretch(w, canvas)))
            }
        }
    }

    @Test
    fun heFitsTheGapButNeverPassesTwoThirdsOfThePage() {
        // Body from 10% to 95% of the canvas: a 170 px gap gives a 200 px canvas.
        assertEquals(200f, WorkoutFigureLayout.canvasHeight(170f, 800f), 0.01f)
        assertEquals(800f * 2f / 3f, WorkoutFigureLayout.canvasHeight(5000f, 800f), 0.01f)
        assertEquals(0f, WorkoutFigureLayout.canvasHeight(-40f, 800f))
    }

    @Test
    fun aBigFigureIsNotStretched() {
        assertEquals(1f, WorkoutFigureLayout.stretch(360f, 600f))
        assertTrue(WorkoutFigureLayout.stretch(360f, 150f) > 1f)
    }

    @Test
    fun theWalkMovesSteadilyForward() {
        var last = WorkoutFigureLayout.centerX(0f)
        var f = 1f
        while (f < WorkoutFigureLayout.FRAMES) {
            val x = WorkoutFigureLayout.centerX(f)
            assertTrue(x >= last, "frame $f went back")
            last = x
            f += 1f
        }
    }
}
