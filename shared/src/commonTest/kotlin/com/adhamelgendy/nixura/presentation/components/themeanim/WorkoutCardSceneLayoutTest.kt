package com.adhamelgendy.nixura.presentation.components.themeanim

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class WorkoutCardSceneLayoutTest {

    private val L = WorkoutCardSceneLayout

    /** Card width x height (dp): Build card on a phone, Home row on a phone, a tablet card, a short wide row. */
    private val cards = listOf(360f to 190f, 340f to 62f, 800f to 200f, 900f to 60f)

    @Test
    fun everySceneStartsAndEndsFullyOutsideEveryCard() {
        WorkoutCardScene.entries.forEach { s ->
            cards.forEach { (w, h) ->
                val canvas = h * L.ASPECT
                assertEquals(0f, L.visibleShare(0f, s.walkOutStart, w, canvas), "$s first frame on $w x $h")
                assertEquals(0f, L.visibleShare(s.frames - 1f, s.walkOutStart, w, canvas), "$s last frame on $w x $h")
            }
        }
    }

    @Test
    fun workoutPartIsFullyOnTheCardAndNotShifted() {
        WorkoutCardScene.entries.forEach { s ->
            cards.forEach { (w, h) ->
                val canvas = h * L.ASPECT
                val st = L.stretch(w, canvas)
                // Props (the bench, flying dumbbells) only show from frame 40 to the walk-off: nothing may shift then.
                var f = 40f
                while (f <= s.walkOutStart) {
                    assertEquals(1f, L.visibleShare(f, s.walkOutStart, w, canvas), 1e-4f, "$s frame $f on $w x $h")
                    assertEquals(0f, L.extraShift(f, s.walkOutStart, canvas, st), "$s frame $f on $w x $h")
                    f += 4f
                }
            }
        }
    }

    @Test
    fun noStretchWhenTheSceneIsWiderThanTheCard() {
        assertEquals(1f, L.stretch(300f, 400f))
    }

    @Test
    fun walkNeverGoesBackwards() {
        WorkoutCardScene.entries.forEach { s ->
            var last = L.centerX(0f, s.walkOutStart)
            var f = 0f
            while (f < s.frames) {
                val x = L.centerX(f, s.walkOutStart)
                assertTrue(x >= last, "$s frame $f")
                last = x
                f += 0.5f
            }
        }
    }

    @Test
    fun scenesTakeTurnsAndNeverRepeatBackToBack() {
        assertEquals(WorkoutCardScene.BARBELL, WorkoutCardScene.forLog(1))
        val n = WorkoutCardScene.entries.size
        (1..3 * n).forEach { t -> assertNotEquals(WorkoutCardScene.forLog(t), WorkoutCardScene.forLog(t + 1), "log $t") }
        assertEquals(WorkoutCardScene.forLog(1), WorkoutCardScene.forLog(1 + n))
        assertEquals(WorkoutCardScene.entries.last(), WorkoutCardScene.forLog(0))   // never crashes on a 0 total
    }
}
