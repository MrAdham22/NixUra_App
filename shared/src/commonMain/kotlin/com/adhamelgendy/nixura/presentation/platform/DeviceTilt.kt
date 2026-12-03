package com.adhamelgendy.nixura.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State

/**
 * The phone's sideways tilt (roll), smoothed, in -1..1 (0 = held upright, ±1 = about 45° to a side; positive = the
 * right edge lower). Reads the accelerometer at a low rate and only while [enabled] and the screen is shown, so it
 * costs almost no battery. Stays 0 where there is no sensor.
 */
@Composable
expect fun rememberDeviceTilt(enabled: Boolean): State<Float>

/** Low-pass filter shared by both platforms: moves [previous] a step towards [raw]. */
internal fun smoothTilt(previous: Float, raw: Float, factor: Float = 0.15f): Float =
    previous + (raw.coerceIn(-1f, 1f) - previous) * factor

/**
 * The phone's tilt on both axes for the night sky's depth, smoothed: x = sideways roll, y = forward/back pitch, each
 * in -1..1 where ±1 is about 30° away from holding the phone at 45° (0, 0). Same low rate, pause and no-sensor rules
 * as [rememberDeviceTilt]; a new value is published only when it moved enough to see, so a phone lying still costs no
 * frames.
 */
@Composable
expect fun rememberDeviceTilt2D(enabled: Boolean): State<TiltXY>

/** A two-axis tilt, see [rememberDeviceTilt2D]. */
data class TiltXY(val x: Float, val y: Float) {
    companion object {
        val Zero = TiltXY(0f, 0f)
    }
}

/** Pure tilt math shared by both platforms (tested in commonTest). */
object TiltMath {
    /** Smallest change worth a new frame: 0.01 is about a third of a degree, a fraction of a dp on the nearest layer. */
    const val PUBLISH_STEP = 0.01f

    /**
     * Tilt from gravity in the phone's own axes, in any unit: [right] grows as the right edge goes down, [up] as the
     * top edge goes up (phone upright), [out] as the screen faces the sky (phone flat). Roll and pitch are measured
     * in degrees; 30° maps to 1.
     */
    fun fromGravity(right: Float, up: Float, out: Float): TiltXY {
        val roll = kotlin.math.atan2(right, kotlin.math.sqrt(up * up + out * out)) * RAD_TO_DEG
        val pitch = kotlin.math.atan2(up, out) * RAD_TO_DEG
        return TiltXY((roll / 30f).coerceIn(-1f, 1f), ((pitch - 45f) / 30f).coerceIn(-1f, 1f))
    }

    /** Low-pass step from [previous] towards [raw]. */
    fun smooth(previous: TiltXY, raw: TiltXY, factor: Float = 0.12f): TiltXY =
        TiltXY(previous.x + (raw.x - previous.x) * factor, previous.y + (raw.y - previous.y) * factor)

    /** Whether [next] moved far enough from the last published [shown] to be worth drawing. */
    fun worthPublishing(shown: TiltXY, next: TiltXY): Boolean =
        kotlin.math.abs(next.x - shown.x) >= PUBLISH_STEP || kotlin.math.abs(next.y - shown.y) >= PUBLISH_STEP

    private const val RAD_TO_DEG = (180.0 / kotlin.math.PI).toFloat()
}
