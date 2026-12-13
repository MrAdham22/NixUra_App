package com.adhamelgendy.nixura.presentation.components.themeanim

import kotlin.math.max

/**
 * Where the man in a workout card scene ([WorkoutCardScene]) stands, and how far his walk is stretched so he enters and
 * leaves fully outside any card. The scene is drawn at the card's height, centred; on a card wider than the scene (Home's short row) his
 * walk-in and walk-out are stretched sideways, while the workout in the middle stays put. Pure math, unit-tested.
 */
internal object WorkoutCardSceneLayout {

    const val FPS = 30f

    /** Canvas width / height. */
    const val ASPECT = 2f
    private const val CANVAS_W = 720f
    private const val CENTER = CANVAS_W / 2f

    /** Half his width, swinging arms included, in canvas px, plus a little air so no pixel is left on the card. */
    private const val HALF_BODY = 48f
    private const val EDGE_AIR = 6f

    /** His x (canvas px) every 4 frames: walk-in 0..52, and walk-out from the scene's own start. In between he stands at the centre. */
    private val WALK_IN = floatArrayOf(-60f, -11.3f, 51f, 91.4f, 153.6f, 202.4f, 251.1f, 310.6f, 338.3f, 357.2f, 360f, 360f, 360f, 360f)
    private val WALK_OUT = floatArrayOf(360f, 362f, 377.4f, 399.9f, 444.4f, 499.5f, 535.7f, 591f, 640.3f, 678.3f, 737.1f, 780f)

    /** His centre in canvas px at [frame] of a scene whose walk-off starts at [outStart]. */
    fun centerX(frame: Float, outStart: Int): Float = when {
        frame <= 52f -> lookup(WALK_IN, frame / 4f)
        frame < outStart -> CENTER
        else -> lookup(WALK_OUT, (frame - outStart) / 4f)
    }

    /** How much the walk is widened on a card [cardWidth] wide, the scene drawn [canvasWidth] wide (1 = not at all). */
    fun stretch(cardWidth: Float, canvasWidth: Float): Float {
        val s = canvasWidth / CANVAS_W
        return max(1f, (cardWidth / 2f + (HALF_BODY + EDGE_AIR) * s) / ((CENTER - WALK_IN[0]) * s))
    }

    /** Extra sideways shift (card px, toward the end side) at [frame]. */
    fun extraShift(frame: Float, outStart: Int, canvasWidth: Float, stretch: Float): Float =
        (centerX(frame, outStart) - CENTER) * (canvasWidth / CANVAS_W) * (stretch - 1f)

    /** Share of his width (0..1) inside a card [cardWidth] wide at [frame]; for tests. */
    fun visibleShare(frame: Float, outStart: Int, cardWidth: Float, canvasWidth: Float): Float {
        val s = canvasWidth / CANVAS_W
        val st = stretch(cardWidth, canvasWidth)
        val mid = cardWidth / 2f + (centerX(frame, outStart) - CENTER) * s + extraShift(frame, outStart, canvasWidth, st)
        val half = HALF_BODY * s
        val visible = minOf(mid + half, cardWidth) - maxOf(mid - half, 0f)
        return (visible / (2f * half)).coerceIn(0f, 1f)
    }

    private fun lookup(table: FloatArray, at: Float): Float {
        val i = at.toInt().coerceIn(0, table.size - 1)
        if (i >= table.size - 1) return table.last()
        return table[i] + (table[i + 1] - table[i]) * (at - i)
    }
}
