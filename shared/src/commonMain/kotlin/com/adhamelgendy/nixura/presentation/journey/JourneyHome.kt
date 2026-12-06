package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.reward.HabitKind
import com.adhamelgendy.nixura.domain.reward.Reward
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.components.pressable
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.theme.NixUraPalette
import com.adhamelgendy.nixura.presentation.util.forDisplay
import org.koin.compose.viewmodel.koinViewModel

/**
 * Home's progress card ([card]) with the newest unseen reward popped onto its top end corner, half outside the frame
 * like a notification. With more than one new, the one before peeks out behind it, with a count. A tap opens the
 * rewards screen, which plays each new one; once seen, the badge goes away and the card is as it always was.
 */
@Composable
fun ProgressCardWithRewards(onOpenRewards: () -> Unit, card: @Composable () -> Unit) {
    val vm: JourneyViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    Box {
        card()
        val moments = state.moments
        if (moments.isNotEmpty()) CornerBadges(moments, onOpenRewards)
    }
}

@Composable
private fun BoxScope.CornerBadges(moments: List<EarnedMoment>, onOpen: () -> Unit) {
    val s = LocalStrings.current
    val reduced = rememberReducedMotion()
    val newest = moments.last()
    val enter = remember(newest.journey.keyOf(newest.reward)) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(enter) { if (!reduced) enter.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 300f)) }
    val pulse = rememberInfiniteTransition(label = "badge")
    val breathe by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe")
    val sweep by pulse.animateFloat(
        0f, 1f,
        infiniteRepeatable(keyframes { durationMillis = 4500; 0f at 0; 0f at 3150 using LinearEasing; 1f at 4500 }),
        label = "shine",
    )
    val t = enter.value
    val pop = Modifier.graphicsLayer {
        scaleX = 0.3f + 0.7f * t; scaleY = scaleX
        rotationZ = -40f * (1f - t)
        translationY = -34f * density * (1f - t)
        alpha = t.coerceIn(0f, 1f)
    }
    moments.getOrNull(moments.size - 2)?.let { before ->
        RewardArt(
            before.journey.kind, before.reward, before.journey.weekly, 46.dp,
            Modifier.align(Alignment.TopEnd).offset(x = (-30).dp, y = (-34).dp).then(pop).graphicsLayer { rotationZ += -12f },
        )
    }
    val label = s.journeyPopupLabel(title(s, newest.journey.kind, newest.reward), newest.journey.name.forDisplay(), moments.size)
    Box(
        Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-22).dp).size(60.dp).then(pop)
            .semantics { contentDescription = label; role = Role.Button }
            .pressable(pressedScale = 0.9f, haptic = true, onClick = onOpen),
    ) {
        // A soft warm glow that breathes behind the coin.
        if (!reduced) {
            Box(
                Modifier.fillMaxSize().graphicsLayer { scaleX = 1.12f + 0.16f * breathe; scaleY = scaleX; alpha = 0.55f + 0.45f * breathe }
                    .background(Brush.radialGradient(listOf(NixUraPalette.Orange.copy(alpha = 0.45f), Color.Transparent)), CircleShape),
            )
        }
        RewardArt(newest.journey.kind, newest.reward, newest.journey.weekly, 60.dp)
        // Now and then a line of light crosses the metal.
        if (!reduced) {
            Box(
                Modifier.fillMaxSize().padding(3.dp).clip(CircleShape).drawWithContent {
                    val x = -0.6f * size.width + sweep * 1.9f * size.width
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                            start = Offset(x, 0f), end = Offset(x + size.width * 0.4f, size.height * 0.15f),
                        ),
                    )
                },
            )
        }
        // Which habit it is for, at a glance: the habit's own colour and icon on the coin's lower start edge.
        HabitMark(newest.journey, 24.dp, Modifier.align(Alignment.BottomStart).offset(x = (-4).dp, y = 4.dp), ring = NixUraPalette.Navy)
        if (moments.size > 1) {
            Text(
                moments.size.toString(),
                style = NixType.SmallStrong,
                color = Color.White,
                modifier = Modifier.align(Alignment.TopStart).offset(x = (-6).dp, y = (-4).dp)
                    .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                    .border(2.dp, NixUraPalette.Navy, RoundedCornerShape(11.dp))
                    .background(NixUraPalette.Rose, RoundedCornerShape(11.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
    }
}

/** Shows each new reward once, full screen, oldest first. Skippable: "Keep it" or back both keep it. */
@Composable
internal fun EarnedMomentHost(vm: JourneyViewModel, moments: List<EarnedMoment>) {
    val moment = moments.firstOrNull() ?: return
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

/**
 * The coin drops in and turns twice, like the sample's "Play the moment" (still, with reduced motion). With
 * [fromMystery] it is the reveal: it drops in as the mystery tile and becomes the reward when it turns edge-on.
 */
@Composable
internal fun SpinningCoin(kind: HabitKind, reward: Reward, weekly: Boolean, fromMystery: Boolean = false) {
    val reduced = rememberReducedMotion()
    val turn = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) { if (!reduced) turn.animateTo(1f, tween(if (fromMystery) 1900 else 1400, easing = FastOutSlowInEasing)) }
    val t = turn.value
    val layer = Modifier.graphicsLayer {
        rotationY = 720f * t
        scaleX = 0.7f + 0.3f * t; scaleY = scaleX
        translationY = -60f * density * (1f - t)
        alpha = (t / 0.3f).coerceIn(0f, 1f)
        cameraDistance = 14f * density
    }
    // Edge-on at 450°: the mystery side turns away and the reward comes round.
    if (fromMystery && 720f * t < 450f) MysteryReward(168.dp, layer, next = true) else RewardArt(kind, reward, weekly, 168.dp, layer)
}
