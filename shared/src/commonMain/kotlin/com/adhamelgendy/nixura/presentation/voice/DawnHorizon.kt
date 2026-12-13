package com.adhamelgendy.nixura.presentation.voice

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.components.rememberLoop
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.theme.NixUraPalette
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** What the dawn scene is showing: the user talking, the AI working, or the result. */
enum class DawnMode { Listening, Understanding, Done }

/**
 * The voice note's "Dawn horizon": the user's voice draws a line of hills, and the louder they speak
 * the warmer the night sky gets. While the note is understood the sun rises over the hills, and on
 * the result it climbs higher and draws a tick. Always a night scene, in both themes.
 *
 * It fills the whole sheet (use it in an edge-to-edge [com.adhamelgendy.nixura.presentation.components.NixSheet]):
 * it draws the sheet's handle and runs behind the navigation bar. [footer] sits in the dark ground under the hills.
 */
@Composable
fun DawnHorizon(
    mode: DawnMode,
    level: Float,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
    tapLabel: String? = null,
    height: Dp = 520.dp,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val reduced = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    // Ambient time in seconds for the waves and the twinkle; pauses off screen like every loop.
    val clock = rememberLoop(durationMillis = 3_600_000, from = 0f, to = 3_600f)
    // The voice drives the hills; a soft spring keeps them liquid, never jittery.
    val voice by animateFloatAsState(
        if (mode == DawnMode.Listening) level.coerceIn(0f, 1f) else CALM_LEVEL,
        spring(dampingRatio = 0.62f, stiffness = 260f),
        label = "voice",
    )
    val warmBase by animateFloatAsState(
        when (mode) {
            DawnMode.Listening -> 0f
            DawnMode.Understanding -> 0.72f
            DawnMode.Done -> 1f
        },
        tween(if (reduced) 0 else 1_400, easing = FastOutSlowInEasing),
        label = "warm",
    )
    val sun = remember { Animatable(0f) } // 0 = behind the hills, 1 = risen
    val tick = remember { Animatable(0f) }
    LaunchedEffect(mode) {
        when (mode) {
            DawnMode.Listening -> { sun.snapTo(0f); tick.snapTo(0f) }
            DawnMode.Understanding -> if (reduced) sun.snapTo(1f) else sun.animateTo(1f, tween(1_700, easing = FastOutSlowInEasing))
            DawnMode.Done -> {
                if (reduced) { sun.snapTo(DONE_RISE); tick.snapTo(1f) } else {
                    sun.animateTo(DONE_RISE, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessVeryLow))
                    tick.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                }
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }
    val stars = remember { scatterStars() }
    val ridge = remember { Path() }
    val ground = remember { Path() }
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tap = if (onTap != null) {
        Modifier.clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClickLabel = tapLabel, onClick = onTap)
    } else Modifier

    Box(modifier.fillMaxWidth().height(height + navBar).then(tap)) {
        Canvas(Modifier.matchParentSize()) {
            val t = if (reduced) 0f else clock.value
            val warm = max(warmBase, voice * 0.6f)
            drawDawn(height.toPx() * HORIZON, t, warm, voice, sun.value, tick.value, mode, stars, ridge, ground)
        }
        // The sheet's handle, drawn on the sky.
        Box(Modifier.align(Alignment.TopCenter).padding(top = 14.dp).size(32.dp, 4.dp).clip(CircleShape).background(INK.copy(alpha = 0.3f)))
        Column(Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(title, transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) }, label = "dawnTitle") {
                Text(it, style = NixType.Heading, color = INK, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(4.dp))
            AnimatedContent(subtitle, transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) }, label = "dawnSub") {
                Text(it, style = NixType.Small, color = INK_MUTED, textAlign = TextAlign.Center)
            }
        }
        if (footer != null) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(start = 22.dp, end = 22.dp, bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = footer,
            )
        }
    }
}

/** The timer and hint under the hills while the user talks. */
@Composable
fun DawnTimer(seconds: Int, hint: String) {
    Text("${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}", style = NixType.Title, color = NixUraPalette.Orange)
    Spacer(Modifier.height(6.dp))
    Text(hint, style = NixType.Small, color = INK_MUTED, textAlign = TextAlign.Center)
    Spacer(Modifier.height(12.dp))
}

/** One star: where it sits (0..1 of the width and of the sky above the hills), its size and its own twinkle. */
private class Star(val x: Float, val y: Float, val radius: Float, val bright: Float, val speed: Float, val phase: Float)

/** Stars scattered at random (fixed seed, so they never jump), a few of them brighter and bigger. */
private fun scatterStars(): List<Star> {
    val r = Random(20261213)
    return List(STARS) {
        val big = r.nextFloat() < 0.12f
        Star(
            x = r.nextFloat(),
            y = 0.06f + r.nextFloat() * 0.86f,
            radius = if (big) 1.3f + r.nextFloat() * 0.4f else 0.5f + r.nextFloat() * 0.6f,
            bright = if (big) 1f else 0.45f + r.nextFloat() * 0.45f,
            speed = 0.6f + r.nextFloat() * 1.8f,
            phase = r.nextFloat() * 6.283f,
        )
    }
}

/**
 * The scene, in the prototype's own units: 400 wide, horizon at [hz] px.
 * [sun] 0..1 is the rise above the hills; past 1 it keeps climbing for the result.
 */
private fun DrawScope.drawDawn(
    hz: Float, t: Float, warm: Float, voice: Float, sun: Float, tick: Float, mode: DawnMode,
    stars: List<Star>, path: Path, ground: Path,
) {
    val w = size.width
    val h = size.height
    val s = w / 400f
    drawRect(NixUraPalette.Navy)
    // The sky warms from the horizon up: orange, rose, purple, back into the night.
    drawRect(
        Brush.radialGradient(
            0f to NixUraPalette.Orange.copy(alpha = 0.75f * warm),
            0.35f to NixUraPalette.Rose.copy(alpha = 0.6f * warm),
            0.7f to NixUraPalette.Purple.copy(alpha = 0.5f * warm),
            1f to Color.Transparent,
            center = Offset(w / 2f, hz),
            radius = 380f * s,
        ),
    )
    // Stars fade as the light comes; each twinkles at its own pace.
    val fade = 1f - warm * 0.85f
    if (fade > 0.02f) {
        for (star in stars) {
            val a = fade * star.bright * (0.55f + 0.45f * sin(t * star.speed + star.phase))
            if (a <= 0.02f) continue
            val c = Offset(star.x * w, star.y * (hz - 10f * s))
            if (star.radius > 1.25f) drawCircle(Color.White.copy(alpha = a * 0.07f), radius = star.radius * 2.4f * s, center = c)
            drawCircle(Color.White.copy(alpha = a * 0.9f), radius = star.radius * s, center = c)
        }
    }
    // The sun rises behind the hills, so it seems to come up out of them.
    if (sun > 0f) {
        val center = Offset(w / 2f, hz - sun * 70f * s)
        drawCircle(NixUraPalette.Orange.copy(alpha = 0.22f), radius = 54f * s, center = center)
        drawCircle(NixUraPalette.Orange, radius = 34f * s, center = center)
        if (mode == DawnMode.Done && tick > 0f) drawTick(center, tick, s)
    }
    // The hills: the voice lifts them in the middle and lets them settle at the edges.
    path.rewind()
    val step = 3f * s
    var x = 0f
    while (x <= w + step) {
        val xp = min(x, w) / s
        val e = sin(PI.toFloat() * xp / 400f)
        val a = voice * 70f * e
        val y = hz - (a * (0.55f * sin(xp * 0.035f + t * 6f) + 0.45f * sin(xp * 0.09f - t * 9f)) + 12f * e) * s
        if (x == 0f) path.moveTo(0f, y) else path.lineTo(min(x, w), y)
        x += step
    }
    val rim = Brush.horizontalGradient(listOf(NixUraPalette.Rose, NixUraPalette.Orange, NixUraPalette.Rose))
    // A soft light along the ridge, brighter as the sky warms.
    drawPath(path, rim, alpha = 0.16f + 0.2f * warm, style = Stroke(9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
    ground.rewind()
    ground.addPath(path)
    ground.lineTo(w, h)
    ground.lineTo(0f, h)
    ground.close()
    drawPath(ground, GROUND)
    drawPath(path, rim, style = Stroke(3f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** A tick drawn in two strokes, short arm then long arm. */
private fun DrawScope.drawTick(c: Offset, p: Float, s: Float) {
    val a = Offset(c.x - 14f * s, c.y)
    val b = Offset(c.x - 4f * s, c.y + 10f * s)
    val d = Offset(c.x + 15f * s, c.y - 10f * s)
    val first = min(1f, p * 2f)
    val second = max(0f, p * 2f - 1f)
    val stroke = 5f * s
    drawLine(Color.White, a, a + (b - a) * first, stroke, StrokeCap.Round)
    if (second > 0f) drawLine(Color.White, b, b + (d - b) * second, stroke, StrokeCap.Round)
}

private const val STARS = 70
private const val HORIZON = 0.6f
private const val CALM_LEVEL = 0.08f
private const val DONE_RISE = 1.6f
private val GROUND = Color(0xFF140F2C)
private val INK = Color(0xFFF4EEF6)
private val INK_MUTED = Color(0xFFF4EEF6).copy(alpha = 0.62f)
