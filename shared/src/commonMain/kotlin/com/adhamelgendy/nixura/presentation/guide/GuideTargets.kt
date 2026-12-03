package com.adhamelgendy.nixura.presentation.guide

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Real parts of the app that a first-visit tip can point at. Each value is tagged on exactly one element per screen,
 * so a highlight can never land on something the tip's text does not describe.
 */
enum class GuideTarget { Progress, Voice, QuitCard, Timeline, GoodCard, Calendar, EventCard, CoachHeader, ProfileScores }

/** Where each target is on screen. Only filled while a tip is still waiting to be seen, so it costs nothing after. */
@Stable
class GuideTargets {
    val bounds = mutableStateMapOf<GuideTarget, Rect>()
}

val LocalGuideTargets = compositionLocalOf<GuideTargets?> { null }

/**
 * Marks this element as something a tip can spotlight. The position is forgotten when the element leaves the
 * screen, so a tip never points at a stale spot after a tab change, a rotation or new data.
 */
@Composable
fun Modifier.guideTarget(target: GuideTarget): Modifier {
    val targets = LocalGuideTargets.current ?: return this
    DisposableEffect(targets, target) { onDispose { targets.bounds.remove(target) } }
    return this.onGloballyPositioned { targets.bounds[target] = it.boundsInRoot() }
}
