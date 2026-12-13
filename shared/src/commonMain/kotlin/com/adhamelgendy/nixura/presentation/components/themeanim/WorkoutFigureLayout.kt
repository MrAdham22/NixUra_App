package com.adhamelgendy.nixura.presentation.components.themeanim

import kotlin.math.max
import kotlin.math.min

/**
 * Where the workout man goes on the page, as pure math. The Lottie canvas is 400 x 500 px; he walks in from 290 px
 * left of its centre, works out at its centre and walks off to 300 px right of it. He stands in the empty space under
 * the form, so he is often small: his walk is then stretched sideways so he still starts and ends off screen.
 * Sizes are in page px.
 */
internal object WorkoutFigureLayout {

    const val FRAMES = 362f
    const val ASPECT = 500f / 400f

    /** His floor shadow ends near 95% of the canvas height: that line sits on the page's visible bottom. */
    const val FLOOR = 0.95f

    /** His head (or raised fists) starts near 10% of the canvas height. */
    private const val BODY_TOP = 0.10f

    /** Never taller than this share of the page, however much room there is. */
    private const val MAX_HEIGHT_SHARE = 2f / 3f

    private const val CANVAS_W = 400f

    /** Half his width in canvas px, arms and dumbbells included, plus a little air. */
    private const val HALF_BODY = 52f

    /** How far past the screen edge (canvas px) his first and last frames end up, so not a sliver of him shows. */
    private const val EDGE_AIR = 6f

    /** His centre (canvas px) every 6 frames of the walk-in (frames 0..60; he stands at 200 until frame 277). */
    private val WALK_IN = floatArrayOf(-90f, -59f, -25f, 3f, 40f, 66f, 104f, 130f, 167f, 187f, 199f)
    private const val WALK_IN_STEP = 6f

    /** His centre every 7 frames of the walk-out (frames 277..361). */
    private val WALK_OUT = floatArrayOf(200f, 203f, 215f, 241f, 269f, 298f, 327f, 356f, 385f, 413f, 442f, 471f, 500f)
    private const val WALK_OUT_START = 277f
    private const val WALK_OUT_STEP = 7f

    /** Canvas height that fits his body into a [gap] px tall empty space. */
    fun canvasHeight(gap: Float, pageHeight: Float): Float =
        min(max(gap, 0f) / (FLOOR - BODY_TOP), pageHeight * MAX_HEIGHT_SHARE)

    /** How much his walk is stretched sideways (1 = as drawn) so his first and last frames are off the page. */
    fun stretch(pageWidth: Float, canvasWidth: Float): Float {
        val s = canvasWidth / CANVAS_W
        return max(1f, (pageWidth / 2f + (HALF_BODY + EDGE_AIR) * s) / ((CANVAS_W / 2f - WALK_IN.first()) * s))
    }

    /** Extra sideways shift (page px) at [frame] that stretches his walk by [stretch]. Zero while he works out. */
    fun extraShift(frame: Float, canvasWidth: Float, stretch: Float): Float =
        (centerX(frame) - CANVAS_W / 2f) * (canvasWidth / CANVAS_W) * (stretch - 1f)

    /** His centre in canvas px at [frame]. */
    fun centerX(frame: Float): Float = when {
        frame <= 0f -> WALK_IN.first()
        frame < WALK_IN_STEP * (WALK_IN.size - 1) -> sample(WALK_IN, frame / WALK_IN_STEP)
        frame < WALK_OUT_START -> CANVAS_W / 2f
        else -> sample(WALK_OUT, ((frame - WALK_OUT_START) / WALK_OUT_STEP).coerceAtMost(WALK_OUT.size - 1f))
    }

    /** 0..1: how much of his width is inside the page at [frame], with the canvas centred and the walk stretched. */
    fun visibleShare(frame: Float, pageWidth: Float, canvasWidth: Float): Float {
        val s = canvasWidth / CANVAS_W
        val k = stretch(pageWidth, canvasWidth)
        val centre = pageWidth / 2f + (centerX(frame) - CANVAS_W / 2f) * s * k
        val start = centre - HALF_BODY * s
        val end = centre + HALF_BODY * s
        return ((min(end, pageWidth) - max(start, 0f)) / (end - start)).coerceIn(0f, 1f)
    }

    private fun sample(table: FloatArray, at: Float): Float {
        val i = at.toInt().coerceIn(0, table.size - 2)
        val f = at - i
        return table[i] + (table[i + 1] - table[i]) * f
    }
}
