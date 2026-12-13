package com.adhamelgendy.nixura.presentation.components.themeanim

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import io.github.alexzhirkevich.compottie.Compottie
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.animateLottieCompositionAsState
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import nixura.shared.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Workout: a man walks in from the start side, does dumbbell curls and a double-biceps flex, takes a breath and walks
 * off the end side. One Lottie file (made in Cavalry from `tools/cavalry/human.js`) whose first and last frames are
 * both empty, so it repeats forever with no jump. He stands in the empty space under the form
 * ([ThemeSceneParams.freeSpace]), sized to fit it, never behind the cards; when there is too little room (keyboard
 * open, a long form) he fades away instead of shrinking to nothing. A small figure gets its walk stretched sideways so
 * he still enters and leaves fully off screen ([WorkoutFigureLayout]). Right-to-left layouts mirror him, so he walks
 * in from the right. Still frame: the flex.
 */
internal object WorkoutScene : ThemeScene {

    private const val FILE = "files/workout_human.json"

    /** The flex pose (frame 217), shown with "remove animations". */
    private const val STILL_PROGRESS = 217f / WorkoutFigureLayout.FRAMES

    /** How strongly he shows. */
    private const val ALPHA = 0.85f

    @OptIn(ExperimentalResourceApi::class)
    @Composable
    override fun Content(params: ThemeSceneParams) {
        val presence = rememberPresence(params)
        val composition by rememberLottieComposition {
            LottieCompositionSpec.JsonString(Res.readBytes(FILE).decodeToString())
        }
        val animated = animateLottieCompositionAsState(
            composition = composition,
            iterations = Compottie.IterateForever,
            isPlaying = params.running && !params.reducedMotion,
            restartOnPlay = false,
        )
        val still = params.reducedMotion
        val painter = rememberLottiePainter(
            composition = composition,
            progress = { if (still) STILL_PROGRESS else animated.value },
            // He walks in from outside the canvas: clipping to it would make him pop in at its edge.
            clipToCompositionBounds = false,
        )
        // Faded as one layer: fading shape by shape would let the shadow shapes show through the ones on top.
        val layerPaint = remember { Paint() }
        val originY = remember { FloatArray(1) }
        val rtl = params.rtl
        val bleed = params.bleed
        val freeSpace = params.freeSpace
        Spacer(
            Modifier.fillMaxSize().onGloballyPositioned { originY[0] = it.positionInRoot().y }.drawBehind {
                val formEnd = freeSpace.top.floatValue
                if (formEnd < 0f || composition == null) return@drawBehind
                val gap = size.height - (formEnd - originY[0] + GAP_MARGIN.toPx())
                val fit = ((gap - MIN_GAP.toPx()) / FADE_RANGE.toPx()).coerceIn(0f, 1f)
                val p = presence.value * fit * fit * (3f - 2f * fit)
                if (p <= 0f) return@drawBehind
                val h = WorkoutFigureLayout.canvasHeight(gap, size.height + bleed.bottom)
                val w = h / WorkoutFigureLayout.ASPECT
                val frame = (if (still) STILL_PROGRESS else animated.value) * WorkoutFigureLayout.FRAMES
                val shift = WorkoutFigureLayout.extraShift(frame, w, WorkoutFigureLayout.stretch(size.width, w))
                val left = (size.width - w) / 2f + if (rtl) -shift else shift
                val top = size.height - h * WorkoutFigureLayout.FLOOR
                translate(left = left, top = top) {
                    scale(scaleX = if (rtl) -1f else 1f, scaleY = 1f, pivot = Offset(w / 2f, h / 2f)) {
                        // The layer covers exactly the page (in this local space), so nothing outside it is kept.
                        val page = Rect(-left, -top, size.width - left, size.height - top)
                        layerPaint.alpha = ALPHA * p
                        drawIntoCanvas { it.saveLayer(page, layerPaint) }
                        with(painter) { draw(Size(w, h)) }
                        drawIntoCanvas { it.restore() }
                    }
                }
            },
        )
    }

    /** Air between the form's last control and his head. */
    private val GAP_MARGIN = 12.dp

    /** Below this much free space he is hidden; he fades in over the next [FADE_RANGE]. */
    private val MIN_GAP = 90.dp
    private val FADE_RANGE = 70.dp
}
