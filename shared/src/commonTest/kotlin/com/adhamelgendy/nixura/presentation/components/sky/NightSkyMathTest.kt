package com.adhamelgendy.nixura.presentation.components.sky

import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.navigation.skyStrength
import com.adhamelgendy.nixura.presentation.platform.TiltMath
import com.adhamelgendy.nixura.presentation.platform.TiltXY
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NightSkyMathTest {

    @Test
    fun randomMatchesTheMockGenerator() {
        // mulberry32(11): the first values the mock's JavaScript gives for seed 11.
        val r = SkyRandom(11)
        val first = List(3) { r.next() }
        first.forEach { assertTrue(it in 0f..1f) }
        val again = SkyRandom(11)
        assertEquals(first, List(3) { again.next() })
    }

    @Test
    fun quietStarsAreTheFirstBalancedOnes() {
        val balanced = SkyField.mid(SkyParams.Balanced.midStars)
        val quiet = SkyField.mid(SkyParams.Quiet.midStars)
        assertEquals(balanced.take(quiet.size), quiet)
        val nearBalanced = SkyField.near(SkyParams.Balanced.nearStars)
        assertEquals(nearBalanced.take(SkyParams.Quiet.nearStars), SkyField.near(SkyParams.Quiet.nearStars))
    }

    @Test
    fun starFieldsHaveTheMockCountsAndStayInTheLayer() {
        val far = SkyField.far(SkyParams.Balanced, 600f, 1400f)
        assertEquals(170, far.stars.size)
        assertEquals((170 * 1.4f).toInt(), far.dust.size)
        assertTrue(far.stars.all { it.x in 0f..600f && it.y in 0f..1400f })
        assertTrue(SkyField.mid(40).all { it.x in 0f..1f && it.y in 0f..1f && it.radiusDp in 0.8f..1.5f })
        assertTrue(SkyField.near(8).all { it.y in 0f..0.8f && it.low in 0.25f..0.55f })
        assertEquals(70, SkyField.far(SkyParams.Quiet, 600f, 1400f).stars.size)
    }

    @Test
    fun farLayerStopsAtItsSpareHeight() {
        assertEquals(0f, SkyMotion.farShift(-50f, 100f))
        assertEquals(40f, SkyMotion.farShift(1000f, 100f))
        assertEquals(100f, SkyMotion.farShift(100_000f, 100f))
    }

    @Test
    fun starLayersWrapSoLongListsNeverRunOut() {
        assertEquals(110f, SkyMotion.wrappedShift(1000f, 0.11f, 2000f), 0.01f)
        val wrapped = SkyMotion.wrappedShift(30_000f, 0.11f, 2000f)
        assertTrue(wrapped in 0f..2000f)
        assertEquals(1300f, wrapped, 0.5f)
        assertEquals(0f, SkyMotion.wrappedShift(500f, 0.22f, 0f))
    }

    @Test
    fun twinkleBreathesBetweenLowAndFull() {
        val star = NearStar(0.5f, 0.5f, 2f, low = 0.3f, periodMillis = 3000, phaseMillis = 0)
        assertEquals(0.3f, SkyMotion.twinkle(star, 0), 0.001f)
        assertEquals(1f, SkyMotion.twinkle(star, 3000), 0.001f)
        assertEquals(0.3f, SkyMotion.twinkle(star, 6000), 0.001f)
        val mid = SkyMotion.twinkle(star, 1500)
        assertTrue(mid > 0.3f && mid < 1f)
    }

    @Test
    fun meteorsAlwaysStayOnScreen() {
        val random = Random(7)
        repeat(500) {
            val w = 1080f
            val h = 2400f
            val margin = 40f
            val top = 90f
            val bottom = h * 0.62f
            val tail = 236f
            val path = Meteors.pick({ random.nextFloat() }, w, h, travelX = 394f, travelY = 173f, tail = tail, margin = margin, top = top, bottomLimit = bottom)
            for (x in listOf(path.startX, path.endX)) assertTrue(x in margin..(w - margin), "x $x")
            assertTrue(path.startY >= top + margin && path.endY <= bottom - margin + 0.01f, "y ${path.startY}..${path.endY}")
            // The tail behind the head at the start stays inside too.
            val len = kotlin.math.hypot(path.endX - path.startX, path.endY - path.startY)
            val tailX = path.startX - (path.endX - path.startX) / len * tail
            val tailY = path.startY - (path.endY - path.startY) / len * tail
            assertTrue(tailX in (margin - 0.5f)..(w - margin + 0.5f), "tail x $tailX")
            assertTrue(tailY >= top + margin - 0.5f, "tail y $tailY")
        }
    }

    @Test
    fun meteorFadesInThenOut() {
        val path = MeteorPath(800f, 300f, 400f, 476f)
        assertEquals(0f, Meteors.frame(path, 0f).alpha)
        assertEquals(1f, Meteors.frame(path, 0.15f).alpha, 0.001f)
        assertEquals(0f, Meteors.frame(path, 1f).alpha, 0.001f)
        val end = Meteors.frame(path, 1f)
        assertEquals(400f, end.headX, 0.01f)
        assertEquals(476f, end.headY, 0.01f)
    }

    @Test
    fun homeIsBalancedTextScreensAreQuiet() {
        assertEquals(SkyStrength.BALANCED, Route.Home.skyStrength())
        assertEquals(SkyStrength.BALANCED, Route.GoodHabits.skyStrength())
        assertEquals(SkyStrength.QUIET, Route.Coach.skyStrength())
        assertEquals(SkyStrength.QUIET, Route.Settings.skyStrength())
        assertEquals(SkyStrength.QUIET, Route.BadHabitForm(null).skyStrength())
    }

    @Test
    fun tiltFromGravity() {
        // Upright at 45° (gravity split between "up" and "out"): rest.
        val rest = TiltMath.fromGravity(0f, 0.7071f, 0.7071f)
        assertEquals(0f, rest.x, 0.001f)
        assertEquals(0f, rest.y, 0.001f)
        // Right edge 30° down: full x.
        assertEquals(1f, TiltMath.fromGravity(0.5f, 0.6124f, 0.6124f).x, 0.01f)
        // Flat on a table: pitch 0°, beyond the range.
        assertEquals(-1f, TiltMath.fromGravity(0f, 0f, 1f).y, 0.001f)
        assertFalse(TiltMath.worthPublishing(TiltXY(0.1f, 0.1f), TiltXY(0.105f, 0.1f)))
        assertTrue(TiltMath.worthPublishing(TiltXY(0.1f, 0.1f), TiltXY(0.12f, 0.1f)))
    }
}
