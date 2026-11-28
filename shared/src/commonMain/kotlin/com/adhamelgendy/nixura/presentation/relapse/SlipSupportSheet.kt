package com.adhamelgendy.nixura.presentation.relapse

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.relapse.SlipFeeling
import com.adhamelgendy.nixura.presentation.coach.CoachViewModel
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixButtonStyle
import com.adhamelgendy.nixura.presentation.components.NixChip
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.NixSheet
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel

/** Shows the support sheet whenever the shared [SlipSupportViewModel] is not idle. Placed once, in the app shell. */
@Composable
fun SlipSupportHost(navigator: Navigator) {
    val vm: SlipSupportViewModel = koinViewModel()
    val coachVm: CoachViewModel = koinViewModel()
    val stage by vm.stage.collectAsStateWithLifecycle()
    if (stage == SlipStage.Idle) return
    val s = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    // A soft tick when the sheet arrives, never the buzz of an error.
    LaunchedEffect(Unit) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }

    val talk: (SlipStage.Comfort) -> Unit = { comfort ->
        vm.onClose()
        coachVm.onTalkAbout(comfort.habitId, s.slipTalkMessage(comfort.habitName, comfort.feeling))
        navigator.selectTab(Route.Coach)
    }

    NixSheet(onDismiss = vm::onClose) {
        AnimatedContent(
            targetState = stage,
            // A new feeling only changes the words, not the step.
            contentKey = { it::class },
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            label = "slip",
        ) { current ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                when (current) {
                    SlipStage.Idle -> Unit
                    is SlipStage.Comfort -> ComfortStep(current, onFeeling = vm::onFeeling, onTalk = { talk(current) }, onBreathe = vm::onBreathe, onClose = vm::onClose)
                    is SlipStage.Breathing -> BreathingStep(onDone = vm::onBreathingDone)
                    is SlipStage.Settled -> {
                        Message(NixIcon.Heart, s.breatheDoneTitle, s.breatheDoneBody)
                        Spacer(Modifier.height(18.dp))
                        NixButton(s.slipTalk, { talk(current.from) }, Modifier.fillMaxWidth(), icon = NixIcon.Sparkle)
                        Spacer(Modifier.height(8.dp))
                        NixButton(s.slipImOkay, vm::onClose, Modifier.fillMaxWidth(), style = NixButtonStyle.Secondary)
                    }
                    is SlipStage.Failed -> {
                        Message(NixIcon.Info, s.slipFailedTitle, s.slipFailedBody)
                        Spacer(Modifier.height(18.dp))
                        NixButton(s.done, vm::onClose, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComfortStep(
    comfort: SlipStage.Comfort,
    onFeeling: (SlipFeeling) -> Unit,
    onTalk: () -> Unit,
    onBreathe: () -> Unit,
    onClose: () -> Unit,
) {
    val c = Nix.colors
    val s = LocalStrings.current
    // The line changes with the feeling; a live region lets a screen reader read the new words.
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, horizontalAlignment = Alignment.CenterHorizontally) {
        Message(NixIcon.Heart, comfort.line.title, comfort.line.body)
    }
    Spacer(Modifier.height(10.dp))
    Text(comfort.personal, style = NixType.Small, color = c.accentWarm, textAlign = TextAlign.Center)
    Spacer(Modifier.height(18.dp))
    Text(s.slipFeelingPrompt, style = NixType.SmallStrong, color = c.textSecondary)
    Spacer(Modifier.height(10.dp))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        SlipFeeling.entries.forEach { feeling ->
            NixChip(s.slipFeeling(feeling), selected = feeling == comfort.feeling, onClick = { onFeeling(feeling) })
        }
    }
    Spacer(Modifier.height(20.dp))
    NixButton(s.slipTalk, onTalk, Modifier.fillMaxWidth(), icon = NixIcon.Sparkle)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NixButton(s.slipBreathe, onBreathe, Modifier.weight(1f), style = NixButtonStyle.Secondary, icon = NixIcon.Leaf)
        NixButton(s.slipImOkay, onClose, Modifier.weight(1f), style = NixButtonStyle.Secondary)
    }
}

/** One minute of slow breathing: 4 s in, 6 s out, six times. The circle grows and shrinks with the breath. */
@Composable
private fun BreathingStep(onDone: () -> Unit) {
    val c = Nix.colors
    val s = LocalStrings.current
    val reduced = rememberReducedMotion()
    val scale = remember { Animatable(MIN_SCALE) }
    var inhale by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        repeat(BREATHS) {
            inhale = true
            if (reduced) { scale.snapTo(1f); delay(IN_MILLIS.toLong()) } else scale.animateTo(1f, tween(IN_MILLIS, easing = FastOutSlowInEasing))
            inhale = false
            if (reduced) { scale.snapTo(MIN_SCALE); delay(OUT_MILLIS.toLong()) } else scale.animateTo(MIN_SCALE, tween(OUT_MILLIS, easing = FastOutSlowInEasing))
        }
        onDone()
    }
    Text(s.breatheTitle, style = NixType.Heading, color = c.textPrimary)
    Spacer(Modifier.height(4.dp))
    Text(s.breatheHint, style = NixType.Small, color = c.textMuted, textAlign = TextAlign.Center)
    Spacer(Modifier.height(20.dp))
    Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(200.dp)) {
            val full = size.minDimension / 2
            drawCircle(c.accent.copy(alpha = 0.14f), radius = full)
            drawCircle(c.accentWarm.copy(alpha = 0.30f), radius = full * scale.value)
            drawCircle(c.accentWarm.copy(alpha = 0.55f), radius = full * scale.value * 0.62f)
        }
        Text(
            if (inhale) s.breatheIn else s.breatheOut,
            style = NixType.BodyStrong,
            color = c.textPrimary,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    Spacer(Modifier.height(20.dp))
    NixButton(s.breatheSkip, onDone, Modifier.fillMaxWidth(), style = NixButtonStyle.Ghost)
}

/** The sheet's header, as the voice note sheet writes it: a soft circle with the icon, a title and a body. */
@Composable
private fun Message(icon: NixIcon, title: String, body: String) {
    val c = Nix.colors
    Box(Modifier.size(64.dp).clip(CircleShape).background(c.accentWarm.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        NixIconView(icon, c.accentWarm, size = 30.dp)
    }
    Spacer(Modifier.height(14.dp))
    Text(title, style = NixType.Heading, color = c.textPrimary, textAlign = TextAlign.Center)
    Spacer(Modifier.height(6.dp))
    Text(body, style = NixType.Body, color = c.textSecondary, textAlign = TextAlign.Center)
}

private const val BREATHS = 6
private const val IN_MILLIS = 4_000
private const val OUT_MILLIS = 6_000
private const val MIN_SCALE = 0.45f
