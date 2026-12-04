package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adhamelgendy.nixura.domain.reward.CoinTier
import com.adhamelgendy.nixura.domain.reward.ConstellationId
import com.adhamelgendy.nixura.domain.reward.HabitJourney
import com.adhamelgendy.nixura.domain.reward.HabitKind
import com.adhamelgendy.nixura.domain.reward.Reward
import com.adhamelgendy.nixura.presentation.theme.NixUraPalette
import kotlinx.coroutines.delay
import nixura.shared.generated.resources.Res
import nixura.shared.generated.resources.allDrawableResources
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The brand's six colours (DESIGN.md), named for what they do here. */
private object Sky {
    val night = NixUraPalette.Navy
    val plum = NixUraPalette.Purple
    val wine = NixUraPalette.Plum
    val rose = NixUraPalette.Rose
    val ember = NixUraPalette.Orange
    val blush = NixUraPalette.Blush
}

/**
 * One constellation. Unfinished: only its first [lit] stars (in lighting order) and the painted lines between them, on a
 * plain night; never its name, picture or size (owner rule). Finished: the painting fades in under its stars.
 * [animate] lights the stars one by one and then reveals the painting (the earned moment).
 */
@Composable
fun ConstellationSky(id: ConstellationId, lit: Int, modifier: Modifier = Modifier, animate: Boolean = false) {
    val complete = lit >= id.size
    var shown by remember(id, animate) { mutableStateOf(if (animate) 0 else lit) }
    LaunchedEffect(id, lit, animate) {
        if (!animate) { shown = lit; return@LaunchedEffect }
        while (shown < lit) { delay(220); shown++ }
    }
    val reveal by animateFloatAsState(if (complete && shown >= id.size) 1f else 0f, tween(if (animate) 1400 else 0), label = "art")
    val shape = RoundedCornerShape(18.dp)
    Box(modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(shape).background(Brush.verticalGradient(listOf(Sky.night, Sky.plum)))) {
        if (complete) {
            Res.allDrawableResources[id.artKey]?.let { art ->
                Image(
                    painterResource(art), contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().graphicsLayer { alpha = reveal; scaleX = 1.05f - 0.05f * reveal; scaleY = scaleX },
                )
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            if (reveal < 1f) backgroundStars(alpha = 1f - reveal)
            val on = id.lightingOrder.take(shown).toSet()
            val at = { i: Int -> Offset(id.stars[i].x / 100f * size.width, id.stars[i].y / 100f * size.height) }
            // Lines fade back once the painting (which has its own lines) is in.
            val lineAlpha = 0.85f - 0.55f * reveal
            id.lines.filter { (a, b) -> a in on && b in on }.forEach { (a, b) ->
                drawLine(Sky.ember.copy(alpha = lineAlpha * 0.35f), at(a), at(b), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Sky.blush.copy(alpha = lineAlpha), at(a), at(b), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
            }
            on.forEach { glowStar(at(it), 1f - 0.4f * reveal) }
        }
    }
}

private fun DrawScope.glowStar(c: Offset, alpha: Float, radius: Float = 3.2.dp.toPx()) {
    drawCircle(Brush.radialGradient(listOf(Sky.ember.copy(alpha = 0.55f * alpha), Color.Transparent), c, radius * 4), radius * 4, c)
    drawCircle(Color.White.copy(alpha = alpha), radius, c)
}

/** Faint fixed stars, the same every time (no randomness, so nothing shimmers between frames). */
private fun DrawScope.backgroundStars(alpha: Float) {
    repeat(70) { i ->
        val x = ((i * 0.6180339f) % 1f) * size.width
        val y = ((i * 0.3819661f + i * i * 0.0137f) % 1f) * size.height
        drawCircle(Sky.blush.copy(alpha = alpha * (0.18f + (i % 5) * 0.07f)), (0.6f + (i % 3) * 0.35f).dp.toPx(), Offset(x, y))
    }
}

/**
 * A coin, drawn in code. Night Journey (quit): a night disc whose moon grows into a rising sun. Moon Dinar (good): a warm
 * disc, the moon cut into it, then small moons on the rim. [earned] false draws the waiting outline.
 */
@Composable
fun CoinView(kind: HabitKind, reward: Reward, size: Dp, modifier: Modifier = Modifier, earned: Boolean = true) {
    Canvas(modifier.size(size).graphicsLayer { alpha = if (earned) 1f else 0.38f }) {
        val r = this.size.minDimension / 2
        val c = center
        val quit = kind == HabitKind.QUIT
        val disc = if (quit) Brush.radialGradient(listOf(Sky.plum, Sky.night), c, r) else Brush.radialGradient(listOf(Sky.ember, Sky.rose), c, r)
        val ink = if (quit) Sky.blush else Sky.night
        val face = if (quit) Sky.night else Sky.rose
        drawCircle(disc, r, c)
        drawCircle(if (quit) Sky.ember else Sky.blush, r - r * 0.04f, c, style = Stroke(r * 0.07f))
        drawCircle(ink.copy(alpha = 0.25f), r * 0.82f, c, style = Stroke(r * 0.02f))
        when (reward) {
            is Reward.Coin -> {
                val tier = reward.tier.ordinal
                when {
                    tier <= CoinTier.BADR.ordinal -> moon(c, r * 0.42f, listOf(0.18f, 0.4f, 0.62f, 1f)[tier], ink, face)
                    quit -> risingSun(c, r, tier - CoinTier.MONTH.ordinal)
                    else -> { moon(c, r * 0.36f, 1f, ink, face); rimMoons(c, r, listOf(1, 2, 3, 6, 12)[tier - CoinTier.MONTH.ordinal], ink) }
                }
            }
            is Reward.Comeback -> if (quit) {
                drawLine(ink.copy(alpha = 0.5f), Offset(c.x - r * 0.55f, c.y + r * 0.3f), Offset(c.x + r * 0.55f, c.y + r * 0.3f), r * 0.03f)
                sparkle(Offset(c.x, c.y + r * 0.08f), r * 0.32f, Sky.ember)
            } else {
                drawCircle(ink, r * 0.42f, c)
                drawCircle(face.copy(alpha = 0.85f), r * 0.42f, Offset(c.x + r * 0.22f, c.y - r * 0.1f))
            }
            is Reward.Record -> {
                if (quit) sparkle(Offset(c.x, c.y - r * 0.12f), r * 0.3f, Sky.ember) else moon(Offset(c.x, c.y - r * 0.1f), r * 0.3f, 0.3f, ink, face)
                val chevron = Path().apply {
                    moveTo(c.x - r * 0.3f, c.y + r * 0.5f); lineTo(c.x, c.y + r * 0.28f); lineTo(c.x + r * 0.3f, c.y + r * 0.5f)
                }
                drawPath(chevron, ink, style = Stroke(r * 0.07f, cap = StrokeCap.Round))
            }
            is Reward.Constellation -> sparkle(c, r * 0.4f, ink)
        }
    }
}

/** A moon [phase] lit (0 = new, 1 = full): the lit disc, then the night's shadow slid over part of it. */
private fun DrawScope.moon(c: Offset, r: Float, phase: Float, light: Color, shadow: Color) {
    drawCircle(Brush.radialGradient(listOf(Color.White, light), c, r), r, c)
    if (phase < 1f) drawCircle(shadow, r * 1.02f, Offset(c.x - r * 2f * phase, c.y - r * 0.08f))
}

/** Dawn (0) to full day (4): the sun climbs over the horizon and grows rays. */
private fun DrawScope.risingSun(c: Offset, r: Float, step: Int) {
    val horizon = c.y + r * 0.28f
    val sunY = horizon - r * (0.08f + step * 0.13f)
    val sunR = r * 0.24f
    if (step >= 1) repeat(8) { i ->
        val a = (i * PI / 4).toFloat()
        val inner = sunR * 1.35f
        val outer = sunR * (1.6f + step * 0.12f)
        drawLine(Sky.ember, Offset(c.x + cos(a) * inner, sunY + sin(a) * inner), Offset(c.x + cos(a) * outer, sunY + sin(a) * outer), r * 0.035f, StrokeCap.Round)
    }
    drawCircle(Brush.radialGradient(listOf(Color.White, Sky.ember), Offset(c.x, sunY), sunR), sunR, Offset(c.x, sunY))
    // The ground covers the lower part of the sun until it is fully up.
    if (step < 4) drawRect(Sky.night, Offset(c.x - r * 0.7f, horizon), Size(r * 1.4f, r * 0.45f))
    drawLine(Sky.blush, Offset(c.x - r * 0.6f, horizon), Offset(c.x + r * 0.6f, horizon), r * 0.035f, StrokeCap.Round)
}

private fun DrawScope.rimMoons(c: Offset, r: Float, count: Int, ink: Color) = repeat(count) { i ->
    val a = (-PI / 2 + i * 2 * PI / count).toFloat()
    drawCircle(ink, r * 0.07f, Offset(c.x + cos(a) * r * 0.68f, c.y + sin(a) * r * 0.68f))
}

/** A four-pointed star. */
private fun DrawScope.sparkle(c: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(c.x, c.y - r); quadraticTo(c.x, c.y, c.x + r, c.y); quadraticTo(c.x, c.y, c.x, c.y + r)
        quadraticTo(c.x, c.y, c.x - r, c.y); quadraticTo(c.x, c.y, c.x, c.y - r); close()
    }
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.5f), Color.Transparent), c, r * 1.4f), r * 1.4f, c)
    drawPath(p, color)
}

/**
 * The habit's Sand Bottle: one layer per coin, night at the bottom to sunrise at the top, with a thin line of light where
 * each comeback came. Never poured out.
 */
@Composable
fun SandBottle(journey: HabitJourney, modifier: Modifier = Modifier) {
    val layers = journey.coins.size
    val seams = journey.rewards.filterIsInstance<Reward.Comeback>().map { cb -> journey.coins.count { it.day <= cb.day } }
    val colors = listOf(Sky.night, Sky.plum, Sky.wine, Sky.rose, lerp(Sky.rose, Sky.ember), Sky.ember, Sky.blush, lerp(Sky.blush, Color.White), Color(0xFFFFE6C7))
    Canvas(modifier.size(width = 84.dp, height = 120.dp)) {
        val w = size.width
        val neckW = w * 0.32f
        val bodyTop = size.height * 0.28f
        val body = Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, bodyTop, w, size.height, w * 0.2f, w * 0.2f))
            addRect(androidx.compose.ui.geometry.Rect((w - neckW) / 2, size.height * 0.06f, (w + neckW) / 2, bodyTop + 2f))
        }
        val layerH = (size.height - bodyTop) / CoinTier.entries.size
        clipPath(body) {
            repeat(layers) { i -> drawRect(colors[i], Offset(0f, size.height - (i + 1) * layerH), Size(w, layerH + 1f)) }
            seams.filter { it in 1..layers }.forEach { n ->
                val y = size.height - n * layerH
                drawLine(Color.White, Offset(0f, y), Offset(w, y), 1.5.dp.toPx())
            }
        }
        drawPath(body, Sky.blush.copy(alpha = 0.6f), style = Stroke(1.5.dp.toPx()))
        drawRect(Sky.wine, Offset((w - neckW * 1.2f) / 2, 0f), Size(neckW * 1.2f, size.height * 0.07f))
    }
}

private fun lerp(a: Color, b: Color) = androidx.compose.ui.graphics.lerp(a, b, 0.5f)

