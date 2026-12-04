package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.reward.HabitJourney
import com.adhamelgendy.nixura.domain.reward.HabitKind
import com.adhamelgendy.nixura.domain.reward.Reward
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixButtonStyle
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixSheet
import com.adhamelgendy.nixura.presentation.components.SectionLabel
import com.adhamelgendy.nixura.presentation.components.SubScreen
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.components.pressable
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.strings.Strings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.util.forDisplay
import com.adhamelgendy.nixura.presentation.util.formatDate
import org.koin.compose.viewmodel.koinViewModel

/** Where the rewards live: every habit's sky, coins and Sand Bottle. Opened from the back of Home's progress card. */
@Composable
fun JourneyScreen(focusKey: String?, navigator: Navigator) {
    val vm: JourneyViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    var selected by rememberSaveable { mutableStateOf(focusKey) }
    var open by remember { mutableStateOf<Pair<HabitJourney, Reward>?>(null) }
    val journey = state.journeys.firstOrNull { it.key == selected }

    SubScreen(s.journeyTitle, onBack = { navigator.back() }) {
        if (state.journeys.isEmpty()) {
            Text(s.journeyEmpty, style = NixType.Body, color = Nix.colors.textSecondary)
            return@SubScreen
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(s.journeyAllSkies, journey == null) { selected = null }
            state.journeys.forEach { j -> Chip(j.name.forDisplay(), j.key == selected) { selected = j.key } }
        }
        if (journey == null) {
            state.journeys.forEach { j -> SkyCard(j, onClick = { selected = j.key }) }
        } else {
            HabitJourneyContent(journey) { open = journey to it }
        }
    }
    open?.let { (j, reward) -> RewardSheet(j, reward, onDismiss = { open = null }) }
}

@Composable
private fun Chip(label: String, active: Boolean, onClick: () -> Unit) {
    val c = Nix.colors
    NixCard(
        onClick = onClick,
        color = if (active) c.accent.copy(alpha = 0.18f) else c.surface,
        borderColor = if (active) c.accent else c.border,
        padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        shapeRadius = 18.dp,
    ) { Text(label, style = NixType.SmallStrong, color = if (active) c.textPrimary else c.textSecondary, maxLines = 1) }
}

/** One habit in the overview: the figure it is drawing (or its last one), and what it has earned. */
@Composable
private fun SkyCard(journey: HabitJourney, onClick: () -> Unit) {
    val s = LocalStrings.current
    NixCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Text(family(s, journey.kind).uppercase(), style = NixType.Eyebrow, color = Nix.colors.textMuted)
        Text(journey.name.forDisplay(), style = NixType.Heading, color = Nix.colors.textPrimary, maxLines = 1)
        Spacer(Modifier.height(10.dp))
        SkyOf(journey)
        Spacer(Modifier.height(8.dp))
        Text(s.journeySummary(journey.coins.size, journey.sky.finished.size), style = NixType.Small, color = Nix.colors.textSecondary)
    }
}

/** The figure being drawn, or the last finished one once the sky is complete. */
@Composable
internal fun SkyOf(journey: HabitJourney, modifier: Modifier = Modifier) {
    val sky = journey.sky
    val id = sky.current ?: sky.finished.lastOrNull()
    if (id != null) ConstellationSky(id, if (sky.current != null) sky.lit else id.size, modifier)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitJourneyContent(journey: HabitJourney, onOpen: (Reward) -> Unit) {
    val s = LocalStrings.current
    val c = Nix.colors
    val sky = journey.sky
    NixCard(Modifier.fillMaxWidth()) {
        SkyOf(journey)
        Spacer(Modifier.height(12.dp))
        when {
            sky.current == null -> Text(s.journeySkyComplete, style = NixType.Body, color = c.textPrimary)
            sky.lit == 0 -> Text(s.journeyFirstStar, style = NixType.Body, color = c.textSecondary)
            else -> {
                Text(s.journeyNewConstellation, style = NixType.Heading, color = c.textPrimary)
                Text(s.journeyStarsLit(sky.lit) + " · " + s.journeyShapeHint, style = NixType.Small, color = c.textSecondary)
            }
        }
    }

    val figures = journey.rewards.filterIsInstance<Reward.Constellation>()
    if (figures.isNotEmpty()) {
        SectionLabel(s.journeyFigures)
        figures.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { f ->
                    Column(Modifier.weight(1f).pressable { onOpen(f) }) {
                        ConstellationSky(f.constellation, f.constellation.size)
                        Text(s.constellationName(f.constellation), style = NixType.SmallStrong, color = c.textPrimary, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }

    SectionLabel(s.journeyCoins)
    NixCard(Modifier.fillMaxWidth()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            journey.rewards.filter { it !is Reward.Constellation }.forEach { r ->
                CoinView(journey.kind, r, 56.dp, Modifier.pressable(haptic = true) { onOpen(r) })
            }
            journey.nextCoin?.let { (tier, _) -> CoinView(journey.kind, Reward.Coin(tier, 0), 56.dp, earned = false) }
        }
        journey.nextCoin?.let { (tier, left) ->
            Spacer(Modifier.height(10.dp))
            Text(s.journeyNext(s.coinName(journey.kind, tier), units(s, journey, left)), style = NixType.Small, color = c.textSecondary)
        }
    }

    SectionLabel(s.journeyBottle)
    NixCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SandBottle(journey)
            Spacer(Modifier.width(16.dp))
            Text(s.journeyBottleHint, style = NixType.Small, color = c.textSecondary, modifier = Modifier.weight(1f))
        }
    }
}

/** A coin or a constellation, up close: its picture, words and date, with Play again. */
@Composable
private fun RewardSheet(journey: HabitJourney, reward: Reward, onDismiss: () -> Unit) {
    var replay by remember { mutableStateOf(0) }
    NixSheet(onDismiss) {
        RewardMoment(journey, reward, replay)
        Spacer(Modifier.height(16.dp))
        NixButton(LocalStrings.current.journeyPlayAgain, { replay++ }, Modifier.fillMaxWidth(), style = NixButtonStyle.Secondary)
    }
}

/** The heart of an earned moment, shared by the full-screen moment and the sheet. [play] restarts its animation. */
@Composable
internal fun RewardMoment(journey: HabitJourney, reward: Reward, play: Int = 0) {
    val s = LocalStrings.current
    val c = Nix.colors
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.runtime.key(play) {
            if (reward is Reward.Constellation) {
                ConstellationSky(reward.constellation, reward.constellation.size, animate = true)
            } else {
                SpinningCoin(journey.kind, reward)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(eyebrow(s, journey, reward).uppercase(), style = NixType.Eyebrow, color = c.accentWarm)
        Text(title(s, journey.kind, reward), style = NixType.Title, color = c.textPrimary, textAlign = TextAlign.Center)
        if (reward is Reward.Record) {
            Text(s.journeyRecordSpan(units(s, journey, reward.from), units(s, journey, reward.to)), style = NixType.BodyStrong, color = c.textSecondary)
        }
        Spacer(Modifier.height(10.dp))
        Text(quote(s, journey.kind, reward), style = NixType.Body, color = c.textSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(s.journeyEarnedOn(formatDate(reward.day, s)), style = NixType.Small, color = c.textMuted)
    }
}

internal fun family(s: Strings, kind: HabitKind) = if (kind == HabitKind.QUIT) s.journeyNightJourney else s.journeyMoonDinar

private fun eyebrow(s: Strings, journey: HabitJourney, reward: Reward) =
    if (reward is Reward.Constellation) s.constellationMeaning(reward.constellation) else family(s, journey.kind)

internal fun title(s: Strings, kind: HabitKind, reward: Reward): String = when (reward) {
    is Reward.Coin -> s.coinName(kind, reward.tier)
    is Reward.Comeback -> s.comebackName(kind)
    is Reward.Record -> s.journeyRecordName
    is Reward.Constellation -> s.constellationName(reward.constellation)
}

private fun quote(s: Strings, kind: HabitKind, reward: Reward): String = when (reward) {
    is Reward.Coin -> s.coinQuote(kind, reward.tier)
    is Reward.Comeback -> s.comebackQuote(kind)
    is Reward.Record -> s.journeyRecordQuote
    is Reward.Constellation -> s.constellationStory(reward.constellation)
}

/** "2 days", or "2 weeks" for a weekly habit. */
internal fun units(s: Strings, journey: HabitJourney, n: Int) = if (journey.weekly) s.weeksCount(n) else s.daysCount(n)
