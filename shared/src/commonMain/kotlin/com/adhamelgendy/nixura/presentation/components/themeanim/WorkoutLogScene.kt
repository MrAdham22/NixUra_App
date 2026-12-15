package com.adhamelgendy.nixura.presentation.components.themeanim

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ScaleFactor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.adhamelgendy.nixura.domain.theme.HabitTheme
import com.adhamelgendy.nixura.presentation.appearance.HabitThemeAnimationKind
import com.adhamelgendy.nixura.presentation.appearance.HabitThemes
import com.adhamelgendy.nixura.presentation.goodhabits.GoodHabitUi
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.theme.Nix
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.dynamic.rememberLottieDynamicProperties
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import nixura.shared.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/** The card scene for [habit]: its theme, today's logs, its all-time total and how much its streak has grown him. */
@Composable
fun rememberWorkoutLogScene(habit: GoodHabitUi): Modifier? = rememberWorkoutLogScene(
    theme = habit.theme,
    logCount = habit.todayCount,
    timesDone = habit.totalTimesDone,
    growth = WorkoutGrowth.level(habit.currentStreak, weekly = habit.weeklyTarget != null),
)

/**
 * The workout card's "logged" moment: each time [logCount] goes up on a workout-themed habit, the workout man walks in
 * over the card, does one short workout and walks off the other side (8 to 10 s, once). The workouts take turns, one
 * per log ([WorkoutCardScene.forLog] on [timesDone], the habit's all-time total): barbell squats, dumbbell curls with a
 * flex, the bench press, dumbbell curls without the flex, jump rope. Returns a draw modifier for [NixCard]'s `scene`
 * (drawn on top of the card, text included; taps pass through), or null for every other theme. The next scene's file
 * loads while the card is idle, so a log starts at once. A log while he is on the card does not restart him (he would
 * jump); undoing the log (- right after +) makes him vanish at once. Nothing plays with "remove animations".
 * Right-to-left layouts mirror him, so he walks in from the right. [growth] (0 to [WorkoutGrowth.MAX_LEVEL], from
 * [WorkoutGrowth.level]) makes his arms, shoulders and chest bigger: the scene files stay the same, the app widens
 * those layers while drawing.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
fun rememberWorkoutLogScene(theme: HabitTheme, logCount: Int, timesDone: Int, growth: Int = 0): Modifier? {
    if (HabitThemes.visualFor(theme, Nix.colors).animation != HabitThemeAnimationKind.WORKOUT_FIGURE) return null
    val reducedMotion = rememberReducedMotion()
    var lastCount by remember { mutableIntStateOf(logCount) }
    var run by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var runScene by remember { mutableStateOf(WorkoutCardScene.BARBELL) }
    LaunchedEffect(logCount) {
        if (logCount > lastCount && !reducedMotion && !playing) {
            runScene = WorkoutCardScene.forLog(timesDone)
            run++
            playing = true
        } else if (logCount < lastCount) {
            // The log was undone (+ then -): he vanishes at once instead of finishing.
            playing = false
        }
        lastCount = logCount
    }

    // While idle this is the scene the next log will play, so it is parsed before the tap.
    val scene = if (playing) runScene else WorkoutCardScene.forLog(timesDone + 1)
    val composition by rememberLottieComposition(scene) {
        LottieCompositionSpec.JsonString(Res.readBytes(scene.file).decodeToString())
    }
    val progress = remember { Animatable(0f) }
    // Keyed on playing too, so an undo cancels the running animation.
    LaunchedEffect(run, composition, playing) {
        // Back to the empty first frame whenever he stops (undo or the end), so the next start never shows him for a
        // frame where he was cut off before this effect snaps the progress.
        if (composition == null || !playing) { progress.snapTo(0f); return@LaunchedEffect }
        progress.snapTo(0f)
        val ms = (runScene.frames / WorkoutCardSceneLayout.FPS * 1000f).toInt()
        progress.animateTo(1f, tween(ms, easing = LinearEasing))
        progress.snapTo(0f)
        playing = false
    }
    val grown = rememberLottieDynamicProperties(growth) {
        if (growth > 0) WorkoutGrowth.Part.entries.forEach { part ->
            val sx = part.scaleX(growth)
            val sy = part.scaleY(growth)
            part.layers.forEach { name ->
                // Multiplies the scene's own scale, so a flex or a breath still plays on top.
                layer(name) {
                    transform { scale { s -> ScaleFactor(WorkoutGrowth.grownAxis(s.scaleX, sx), WorkoutGrowth.grownAxis(s.scaleY, sy)) } }
                }
            }
        }
    }
    val painter = rememberLottiePainter(
        composition = composition,
        dynamicProperties = grown,
        progress = { progress.value },
        // He walks in from outside the canvas and props fly off its edges: the card's own clip trims them.
        clipToCompositionBounds = false,
    )
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return Modifier.drawWithContent {
        drawContent()
        // State is read before any early return, so this redraws when playback starts and on every frame.
        val p = progress.value
        if (!playing || composition == null) return@drawWithContent
        val h = size.height
        val w = h * WorkoutCardSceneLayout.ASPECT
        val frame = p * runScene.frames
        val shift = WorkoutCardSceneLayout.extraShift(frame, runScene.walkOutStart, w, WorkoutCardSceneLayout.stretch(size.width, w))
        val left = (size.width - w) / 2f + shift
        scale(if (rtl) -1f else 1f, 1f) {
            translate(left, 0f) { with(painter) { draw(Size(w, h)) } }
        }
    }
}
