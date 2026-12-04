package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.reward.HabitKind
import com.adhamelgendy.nixura.domain.reward.Reward
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconButton
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.theme.NixUraPalette
import org.koin.compose.viewmodel.koinViewModel

/**
 * Home's progress card with the journey on its back. The sky button (or a tap on the card's free space) flips it; on the
 * back, a tap anywhere opens the Journey screen and the small button flips it back. Home shows the front again after the
 * Journey screen (the face only survives rotation).
 */
@Composable
fun JourneyFlipCard(onOpenJourney: () -> Unit, front: @Composable (Modifier, () -> Unit) -> Unit) {
    val vm: JourneyViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    var flipped by rememberSaveable { mutableStateOf(false) }
    val reduced = rememberReducedMotion()
    val angle by animateFloatAsState(
        if (flipped) 180f else 0f,
        if (reduced) tween(0) else spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "flip",
    )
    val turn = Modifier.graphicsLayer { cameraDistance = 14f * density }
    Box {
        // The front always takes its own height; the back is laid over it at the same size.
        front(turn.graphicsLayer { rotationY = angle; alpha = if (angle <= 90f) 1f else 0f }) { flipped = true }
        if (angle > 90f) {
            JourneyBack(state, onOpenJourney, onFlipBack = { flipped = false }, Modifier.matchParentSize().then(turn).graphicsLayer { rotationY = angle - 180f })
        }
    }
    EarnedMomentHost(vm, state)
}

/** The small button on the front face that turns the card over. */
@Composable
fun JourneyFlipButton(onFlip: () -> Unit, modifier: Modifier = Modifier) {
    NixIconButton(NixIcon.Sparkle, onFlip, modifier, tint = Nix.colors.accentWarm, size = 34.dp, bordered = false, haptic = true)
}

@Composable
private fun JourneyBack(state: JourneyUiState, onOpen: () -> Unit, onFlipBack: () -> Unit, modifier: Modifier) {
    val s = LocalStrings.current
    val night = Brush.verticalGradient(listOf(NixUraPalette.Navy, NixUraPalette.Purple))
    NixCard(modifier, onClick = onOpen, paint = Modifier.background(night), padding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(s.journeySkyHint.uppercase(), style = NixType.Eyebrow, color = NixUraPalette.Orange)
                Text(s.journeySummary(state.coinCount, state.figureCount), style = NixType.Heading, color = NixUraPalette.Blush, maxLines = 1)
                state.nextCoin?.let { (j, left) ->
                    val tier = j.nextCoin!!.first
                    Text(s.journeyNext(s.coinName(j.kind, tier), units(s, j, left)), style = NixType.Small, color = NixUraPalette.Blush.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            NixIconButton(NixIcon.Reset, onFlipBack, tint = NixUraPalette.Blush, background = NixUraPalette.Navy.copy(alpha = 0.4f), size = 34.dp, bordered = false)
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            state.featured?.let { SkyOf(it, Modifier.widthIn(max = 220.dp)) } ?: Text(s.journeyEmpty, style = NixType.Small, color = NixUraPalette.Blush)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            Text(s.journeyOpen, style = NixType.SmallStrong, color = NixUraPalette.Orange)
            Spacer(Modifier.width(4.dp))
            NixIconView(NixIcon.Chevron, NixUraPalette.Orange, size = 14.dp)
        }
    }
}

/** Shows each new reward once, full screen, oldest first. Skippable: "Keep it" or back both keep it. */
@Composable
private fun EarnedMomentHost(vm: JourneyViewModel, state: JourneyUiState) {
    val moment = state.moments.firstOrNull() ?: return
    Dialog(onDismissRequest = { vm.keep(moment) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(NixUraPalette.Navy, NixUraPalette.Purple)))
                .verticalScroll(rememberScrollState()).padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            androidx.compose.runtime.key(moment.journey.keyOf(moment.reward)) { RewardMoment(moment.journey, moment.reward) }
            Spacer(Modifier.height(28.dp))
            NixButton(LocalStrings.current.journeyKeepIt, { vm.keep(moment) }, Modifier.fillMaxWidth())
            Spacer(Modifier.weight(1f))
        }
    }
}

/** The coin rises and turns once (still, with reduced motion). */
@Composable
internal fun SpinningCoin(kind: HabitKind, reward: Reward) {
    val reduced = rememberReducedMotion()
    val turn = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduced) turn.animateTo(1f, tween(1300)) }
    CoinView(
        kind, reward, 168.dp,
        Modifier.graphicsLayer {
            val t = turn.value
            rotationY = 360f * (1f - (1f - t) * (1f - t))
            scaleX = 0.7f + 0.3f * t; scaleY = scaleX
            translationY = (1f - t) * 60f * density
            alpha = t.coerceAtLeast(0.15f)
            cameraDistance = 14f * density
        },
    )
}
