package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.adhamelgendy.nixura.domain.reward.EarnedMoment
import com.adhamelgendy.nixura.domain.reward.HabitKind
import com.adhamelgendy.nixura.domain.reward.MomentScreen
import com.adhamelgendy.nixura.domain.reward.Reward
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixButtonStyle
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.theme.NixUraPalette

/**
 * Plays the rewards still waiting ([screens], from [JourneyViewModel]), full screen, one screen at a time: a single
 * reward's moment, or a backdated habit's summary. Shown by `AppRoot` over any screen, so it covers opening the app
 * ("since last visit"), a tap on a reward notification and a reward earned while the app is open, once each.
 *
 * "Keep it" (or back) keeps the screen shown; "Skip all" (top end, only while more than one screen waits: with one
 * left it would do the same as "Keep it") keeps every one at once.
 */
@Composable
fun RewardMomentsHost(vm: JourneyViewModel, screens: List<MomentScreen>) {
    val screen = screens.firstOrNull() ?: return
    val s = LocalStrings.current
    Dialog(onDismissRequest = { vm.keep(screen) }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(NixUraPalette.Navy, NixUraPalette.Purple)))
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 56.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                key(screen.keys.joinToString()) {
                    when (screen) {
                        is MomentScreen.Single -> RewardMoment(screen.moment.journey, screen.moment.reward)
                        is MomentScreen.Summary -> RewardSummary(screen)
                    }
                }
                Spacer(Modifier.height(28.dp))
                NixButton(s.journeyKeepIt, { vm.keep(screen) }, Modifier.fillMaxWidth())
                Spacer(Modifier.weight(1f))
            }
            if (screens.size > 1) {
                NixButton(
                    s.rewardSkipAll, vm::skipAll,
                    Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 12.dp),
                    style = NixButtonStyle.Ghost,
                )
            }
        }
    }
}

/**
 * A backdated habit's rewards in one short moment: the highest one large (it turns in like a single moment), the
 * others as small icons beside it, popping in one after another (all still with reduced motion).
 */
@Composable
private fun RewardSummary(summary: MomentScreen.Summary) {
    val s = LocalStrings.current
    val c = Nix.colors
    val journey = summary.journey
    val highest = summary.highest
    val others = summary.others
    val (startSide, endSide) = others.withIndex().partition { it.index % 2 == 0 }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        val names = others.joinToString { title(s, journey.kind, it.reward) }
        Row(
            Modifier.clearAndSetSemantics { contentDescription = s.rewardSummaryOthersLabel(names) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SmallRewards(startSide.map { it.index to it.value })
            SpinningCoin(journey.kind, highest.reward, journey.weekly, fromMystery = true)
            SmallRewards(endSide.map { it.index to it.value })
        }
        Spacer(Modifier.height(14.dp))
        EarnedForPill(journey)
        Spacer(Modifier.height(14.dp))
        Text(family(s, journey.kind).uppercase(), style = NixType.Eyebrow, color = c.accentWarm)
        Text(
            s.rewardSummaryHeadline(units(s, journey, journey.currentUnits)),
            style = NixType.Title, color = c.textPrimary, textAlign = TextAlign.Center,
        )
        Text(s.rewardSummaryUnlocked(summary.moments.size), style = NixType.BodyStrong, color = c.textSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text(s.rewardSummaryNote, style = NixType.Body, color = c.textSecondary, textAlign = TextAlign.Center)
    }
}

/** A column of small reward icons; [items] carry their place in the summary, which sets when each pops in. */
@Composable
private fun SmallRewards(items: List<Pair<Int, EarnedMoment>>) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        items.forEach { (index, moment) -> SmallReward(moment.journey.kind, moment.reward, moment.journey.weekly, index) }
    }
}

@Composable
private fun SmallReward(kind: HabitKind, reward: Reward, weekly: Boolean, index: Int) {
    val reduced = rememberReducedMotion()
    val pop = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduced) {
            // After the big coin has turned in (SpinningCoin's reveal takes 1.9 s), one after another.
            kotlinx.coroutines.delay(SUMMARY_FIRST_POP_MILLIS + index * SUMMARY_POP_STEP_MILLIS)
            pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 320f))
        }
    }
    RewardArt(
        kind, reward, weekly, 44.dp,
        Modifier.width(44.dp).graphicsLayer {
            val t = pop.value
            scaleX = 0.4f + 0.6f * t; scaleY = scaleX
            alpha = t.coerceIn(0f, 1f)
        },
    )
}

private const val SUMMARY_FIRST_POP_MILLIS = 900L
private const val SUMMARY_POP_STEP_MILLIS = 140L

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
