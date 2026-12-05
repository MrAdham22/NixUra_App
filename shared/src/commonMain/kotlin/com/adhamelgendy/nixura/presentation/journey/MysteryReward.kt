package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.theme.NixUraPalette

/**
 * A reward not earned yet: a dark disc in the Night Into Dawn colours with a "?", never the reward's art, colour or
 * name, so the user is curious what comes next (owner, 2026-12-05). [next] marks the one the current streak is heading
 * for: a warm glow breathes behind it and a line of light crosses it now and then (still, with reduced motion).
 * Reusable: the rewards screen, and anywhere else that hints at rewards to come (the guide's teaser).
 */
@Composable
fun MysteryReward(size: Dp, modifier: Modifier = Modifier, next: Boolean = false) {
    val reduced = rememberReducedMotion()
    val animate = next && !reduced
    val pulse = rememberInfiniteTransition(label = "mystery")
    val breathe by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe")
    val sweep by pulse.animateFloat(
        0f, 1f,
        infiniteRepeatable(keyframes { durationMillis = 5200; 0f at 0; 0f at 3600 using LinearEasing; 1f at 5200 }),
        label = "sweep",
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2
            val c = center
            if (next) {
                val glow = if (animate) 0.22f + 0.28f * breathe else 0.3f
                drawCircle(Brush.radialGradient(listOf(NixUraPalette.Orange.copy(alpha = glow), Color.Transparent), c, r), r, c)
            }
            val disc = r * 0.86f
            drawCircle(Brush.radialGradient(listOf(NixUraPalette.Purple, NixUraPalette.Navy), Offset(c.x - disc * 0.3f, c.y - disc * 0.35f), disc * 1.6f), disc, c)
            drawCircle(NixUraPalette.Blush.copy(alpha = if (next) 0.45f else 0.2f), disc - r * 0.03f, c, style = Stroke(r * 0.04f))
            drawCircle(NixUraPalette.Blush.copy(alpha = 0.1f), disc * 0.8f, c, style = Stroke(r * 0.015f))
            if (animate) {
                val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, disc)) }
                clipPath(circle) {
                    val x = c.x - disc * 2.2f + sweep * disc * 4.4f
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                            start = Offset(x - disc * 0.4f, c.y - disc), end = Offset(x + disc * 0.4f, c.y + disc),
                        ),
                    )
                }
            }
        }
        val font = with(LocalDensity.current) { (size * 0.4f).toSp() }
        Text(
            com.adhamelgendy.nixura.presentation.strings.LocalStrings.current.journeyMysteryMark,
            style = TextStyle(fontSize = font, lineHeight = font, fontWeight = FontWeight.Bold),
            color = NixUraPalette.Blush.copy(alpha = if (next) 0.85f else 0.5f),
        )
    }
}
