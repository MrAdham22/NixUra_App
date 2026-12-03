package com.adhamelgendy.nixura.presentation.components.sky

import kotlin.math.PI
import kotlin.math.cos

/**
 * How much sky a screen shows (owner decision 2026-12-04): [BALANCED] on Home and the other tab pages, [QUIET] on
 * text-heavy screens (Coach chat, Settings, forms, details) and while a sheet is open.
 */
enum class SkyStrength { QUIET, BALANCED }

/** The numbers of the approved mock (docs/design/night-sky-background-mock.html) for one strength. */
data class SkyParams(
    val farStars: Int,
    val midStars: Int,
    val nearStars: Int,
    /** Plum nebula strength, 0..1. */
    val nebula: Float,
    /** Dawn glow at the bottom edge, 0..1. */
    val horizon: Float,
    /** Faint hill silhouettes in the dawn glow, 0..1. */
    val hills: Float,
) {
    companion object {
        val Quiet = SkyParams(farStars = 70, midStars = 16, nearStars = 3, nebula = 0.22f, horizon = 0.12f, hills = 0f)
        val Balanced = SkyParams(farStars = 170, midStars = 40, nearStars = 8, nebula = 0.5f, horizon = 0.32f, hills = 0.55f)

        fun of(strength: SkyStrength): SkyParams = if (strength == SkyStrength.BALANCED) Balanced else Quiet
    }
}

/** The same small seeded generator as the mock (mulberry32), so the sky looks the same on every start. */
class SkyRandom(seed: Int) {
    private var state = seed

    /** Next value in 0..1 (1 excluded). */
    fun next(): Float {
        state += 0x6D2B79F5
        var t = state
        t = (t xor (t ushr 15)) * (1 or t)
        t = (t + ((t xor (t ushr 7)) * (61 or t))) xor t
        return ((t xor (t ushr 14)).toUInt().toDouble() / 4294967296.0).toFloat()
    }
}

/** A dot of the far layer, in pixels of the layer; [radiusDp] in dp. */
data class SkyDot(val x: Float, val y: Float, val radiusDp: Float, val alpha: Float)

/** A star of the middle layer, at 0..1 of the layer's width and height. */
data class MidStar(val x: Float, val y: Float, val radiusDp: Float, val alpha: Float, val warm: Boolean, val glow: Boolean)

/** A near twinkling star, at 0..1 of the layer; it breathes between [low] and full light every [periodMillis]. */
data class NearStar(val x: Float, val y: Float, val sizeDp: Float, val low: Float, val periodMillis: Int, val phaseMillis: Int)

/** A nebula cloud of the far layer: centre at 0..1, radius as a share of the layer width, colour as RGB. */
data class NebulaBlob(val x: Float, val y: Float, val radius: Float, val rgb: Int)

/** Everything on the far layer, except its gradient. */
data class FarField(val blobs: List<NebulaBlob>, val dust: List<SkyDot>, val stars: List<SkyDot>)

object SkyField {
    /** Seeds per layer: fixed, so the sky never reshuffles between screens or starts. */
    const val FAR_SEED = 11
    const val MID_SEED = 18
    const val NEAR_SEED = 42

    /** The plum and rose clouds of the mock. */
    val blobs = listOf(
        NebulaBlob(0.15f, 0.22f, 0.55f, 0x451952),
        NebulaBlob(0.80f, 0.38f, 0.50f, 0x862549),
        NebulaBlob(0.45f, 0.60f, 0.65f, 0x451952),
        NebulaBlob(0.90f, 0.08f, 0.35f, 0xAE445A),
    )

    /**
     * The far layer for a [width] × [height] layer (pixels): a faint milky band of dust along a diagonal, then
     * scattered dim stars. Dust brightness follows the nebula strength, as in the mock.
     */
    fun far(params: SkyParams, width: Float, height: Float, seed: Int = FAR_SEED): FarField {
        val r = SkyRandom(seed)
        val dustLight = minOf(1f, params.nebula * 1.6f)
        val dust = List((params.farStars * 1.4f).toInt()) {
            val t = r.next()
            val off = (r.next() - 0.5f) * (r.next() - 0.5f) * 2f * width * 0.5f
            val x = t * width * 1.3f - width * 0.15f + off * 0.6f
            val y = height * 0.05f + t * height * 0.55f + off
            SkyDot(x, y, radiusDp = 0.4f, alpha = (0.05f + r.next() * 0.18f) * dustLight)
        }
        val stars = List(params.farStars) {
            val alpha = 0.18f + r.next() * 0.35f
            val radius = 0.5f + r.next() * 0.5f
            SkyDot(r.next() * width, r.next() * height, radius, alpha)
        }
        return FarField(blobs, dust, stars)
    }

    /**
     * The middle layer: brighter stars, a quarter of them warm, a third with a soft blush glow. Every star takes the
     * same number of draws, so the Quiet stars are exactly the first Balanced ones and the two strengths cross-fade.
     */
    fun mid(count: Int, seed: Int = MID_SEED): List<MidStar> {
        val r = SkyRandom(seed)
        return List(count) {
            val x = r.next()
            val y = r.next()
            val radius = 0.8f + r.next() * 0.7f
            val alpha = 0.45f + r.next() * 0.45f
            val warm = r.next() < 0.25f
            val glow = r.next() < 0.3f
            MidStar(x, y, radius, alpha, warm, glow)
        }
    }

    /** The near twinkling stars, in the top 80% of the layer. Same first-N rule as [mid]. */
    fun near(count: Int, seed: Int = NEAR_SEED): List<NearStar> {
        val r = SkyRandom(seed)
        return List(count) {
            val x = r.next()
            val y = r.next() * 0.8f
            val size = 1.6f + r.next() * 1.4f
            val low = 0.25f + r.next() * 0.3f
            val period = ((2.2f + r.next() * 3f) * 1000f).toInt()
            val phase = (r.next() * 4f * 1000f).toInt()
            NearStar(x, y, size, low, period, phase)
        }
    }
}

object SkyMotion {
    /** Share of the scroll offset each layer moves by (owner decision 2026-12-04). */
    const val FAR_SCROLL = 0.04f
    const val MID_SCROLL = 0.11f
    const val NEAR_SCROLL = 0.22f

    /** How far each layer moves at full tilt, in dp. */
    const val FAR_TILT_DP = 3f
    const val MID_TILT_DP = 7f
    const val NEAR_TILT_DP = 14f

    /** Opacity of a still near star (reduced motion or battery saver), as in the mock. */
    const val STILL_TWINKLE = 0.8f

    /**
     * How far the far layer has moved up for [scroll] pixels, never more than [maxShift] (its spare height under the
     * screen): the far layer holds the nebula, which cannot repeat.
     */
    fun farShift(scroll: Float, maxShift: Float): Float = (scroll * FAR_SCROLL).coerceIn(0f, maxShift.coerceAtLeast(0f))

    /**
     * How far a repeating star layer ([factor]) has moved up, wrapped into 0 until [period]: the layer is drawn twice,
     * one copy under the other, so long lists never run out of stars.
     */
    fun wrappedShift(scroll: Float, factor: Float, period: Float): Float {
        if (period <= 0f) return 0f
        val shift = (scroll * factor) % period
        return if (shift < 0f) shift + period else shift
    }

    /** A near star's light at [timeMillis]: ease-in-out between its low and full light, back and forth. */
    fun twinkle(star: NearStar, timeMillis: Long): Float {
        val phase = ((timeMillis + star.phaseMillis).toDouble() / star.periodMillis) % 2.0
        val leg = if (phase < 1.0) phase else 2.0 - phase
        val eased = (0.5 - 0.5 * cos(PI * leg)).toFloat()
        return star.low + (1f - star.low) * eased
    }

    /** Light of the sky between Quiet (0) and Balanced (1): the parts that differ fade with this. */
    fun lerp(quiet: Float, balanced: Float, balance: Float): Float = quiet + (balanced - quiet) * balance.coerceIn(0f, 1f)
}

/** One shooting star: its head runs from start to end; the tail trails behind it. Pixels of the screen. */
data class MeteorPath(val startX: Float, val startY: Float, val endX: Float, val endY: Float)

object Meteors {
    /** Wait between two meteors, at random in this range (owner decision 2026-12-04: about every 9 to 20 seconds). */
    const val MIN_GAP_MILLIS = 9_000L
    const val MAX_GAP_MILLIS = 20_000L
    const val DURATION_MILLIS = 1_100

    /** How far the head travels (mock: 150 × 66) and how long the tail is, in dp. */
    const val TRAVEL_X_DP = 150f
    const val TRAVEL_Y_DP = 66f
    const val TAIL_DP = 90f

    /**
     * A meteor at a random place, always fully on screen (owner, 2026-12-04): head and tail stay inside [width] ×
     * [height] less [margin], from [top] (under the status bar) down to [bottomLimit] (above the nav bar).
     * It falls to the left or the right at random. [random] gives values in 0..1.
     */
    fun pick(
        random: () -> Float,
        width: Float,
        height: Float,
        travelX: Float,
        travelY: Float,
        tail: Float,
        margin: Float,
        top: Float,
        bottomLimit: Float,
    ): MeteorPath {
        val tailX = tail * travelX / kotlin.math.hypot(travelX, travelY)
        val tailY = tail * travelY / kotlin.math.hypot(travelX, travelY)
        val leftward = random() < 0.5f
        // Leftward: the head starts at x and ends at x - travelX; the tail reaches tailX to its right.
        val minX = margin + travelX
        val maxX = width - margin - tailX
        val x0 = between(minX, maxX, random())
        val minY = top + margin + tailY
        val maxY = minOf(bottomLimit, height) - margin - travelY
        val y0 = between(minY, maxY, random())
        return if (leftward) {
            MeteorPath(x0, y0, x0 - travelX, y0 + travelY)
        } else {
            val mx = width - x0
            MeteorPath(mx, y0, mx + travelX, y0 + travelY)
        }
    }

    /** Where the meteor is at [progress] 0..1: head position, tail length share and opacity. */
    fun frame(path: MeteorPath, progress: Float): MeteorFrame {
        val p = progress.coerceIn(0f, 1f)
        val eased = 1f - (1f - p) * (1f - p) // ease-out
        val headX = path.startX + (path.endX - path.startX) * eased
        val headY = path.startY + (path.endY - path.startY) * eased
        val alpha = if (p < 0.15f) p / 0.15f else 1f - (p - 0.15f) / 0.85f
        return MeteorFrame(headX, headY, tailScale = 0.3f + 0.7f * eased, alpha = alpha.coerceIn(0f, 1f))
    }

    private fun between(min: Float, max: Float, t: Float): Float = if (max <= min) (min + max) / 2f else min + (max - min) * t
}

data class MeteorFrame(val headX: Float, val headY: Float, val tailScale: Float, val alpha: Float)
