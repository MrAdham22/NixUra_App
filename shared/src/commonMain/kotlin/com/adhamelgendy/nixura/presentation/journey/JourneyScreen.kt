package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.reward.CoinTier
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

/**
 * Where the rewards live: every habit's coins (Night Journey) or badges (Dawn Badges), with comebacks and records.
 * Opened from Profile, Help, or a reward notification (its moments play first, over this screen).
 */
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
            Chip(s.journeyAll, journey == null) { selected = null }
            state.journeys.forEach { j -> Chip(j.name.forDisplay(), j.key == selected, mark = j) { selected = j.key } }
        }
        if (journey == null) {
            state.journeys.forEach { j -> HabitCard(j, onClick = { selected = j.key }) }
        } else {
            HabitRewards(journey) { open = journey to it }
        }
    }
    open?.let { (j, reward) -> RewardSheet(j, reward, onDismiss = { open = null }) }
    // New rewards play over any screen (AppRoot's RewardMomentsHost), this one included.
}

@Composable
private fun Chip(label: String, active: Boolean, mark: HabitJourney? = null, onClick: () -> Unit) {
    val c = Nix.colors
    NixCard(
        onClick = onClick,
        color = if (active) c.accent.copy(alpha = 0.18f) else c.surface,
        borderColor = if (active) c.accent else c.border,
        padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        shapeRadius = 18.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (mark != null) HabitMark(mark, 18.dp)
            Text(label, style = NixType.SmallStrong, color = if (active) c.textPrimary else c.textSecondary, maxLines = 1)
        }
    }
}

/** One habit in the overview: its newest reward, how many it has, what comes next, and the row of what it earned. */
@Composable
private fun HabitCard(journey: HabitJourney, onClick: () -> Unit) {
    val s = LocalStrings.current
    val c = Nix.colors
    NixCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val newest = journey.coins.lastOrNull()
            if (newest != null) RewardArt(journey.kind, newest, journey.weekly, 64.dp) else MysteryReward(64.dp, next = true)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(family(s, journey.kind).uppercase(), style = NixType.Eyebrow, color = c.textMuted)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HabitMark(journey, 20.dp)
                    Text(journey.name.forDisplay(), style = NixType.Heading, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(s.journeyEarnedCount(journey.coins.size, CoinTier.entries.size), style = NixType.Small, color = c.textSecondary)
                nextLine(s, journey)?.let { Text(it, style = NixType.Small, color = c.textMuted, maxLines = 2) }
            }
        }
        val others = journey.rewards.filter { it !is Reward.Coin }
        if (others.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                others.forEach { RewardArt(journey.kind, it, journey.weekly, 36.dp) }
            }
        }
    }
}

/** One habit: the nine coins or badges (the ones still to come faded), then its comebacks and records. */
@Composable
private fun HabitRewards(journey: HabitJourney, onOpen: (Reward) -> Unit) {
    val s = LocalStrings.current
    val c = Nix.colors
    val earned = journey.coins.associateBy { it.tier }
    SectionLabel(if (journey.kind == HabitKind.QUIT) s.journeyCoins else s.journeyBadges) {
        Text(s.journeyEarnedCount(earned.size, CoinTier.entries.size), style = NixType.Small, color = c.textMuted)
    }
    NixCard(Modifier.fillMaxWidth()) {
        CoinTier.entries.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                row.forEach { tier ->
                    val got = earned[tier]
                    val span = s.rewardSpan(tier.units, journey.weekly)
                    if (got != null) {
                        val said = s.journeyEarnedLabel(s.coinName(journey.kind, tier), span, journey.name.forDisplay())
                        Column(
                            Modifier.weight(1f).padding(horizontal = 2.dp).pressable(haptic = true) { onOpen(got) }.clearAndSetSemantics { contentDescription = said; role = Role.Button },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            RewardArt(journey.kind, got, journey.weekly, 72.dp)
                            Spacer(Modifier.height(6.dp))
                            TileLabel(s.coinName(journey.kind, tier), span, c.textPrimary)
                        }
                    } else {
                        // Not earned: no art, colour or name (owner), only what to aim for.
                        val label = s.journeyLockedLabel(span)
                        Column(
                            Modifier.weight(1f).padding(horizontal = 2.dp).clearAndSetSemantics { contentDescription = label },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            MysteryReward(72.dp, next = tier == journey.nextCoin?.first)
                            Spacer(Modifier.height(6.dp))
                            TileLabel(s.journeyLockedName, s.journeyLockedHint(span), c.textMuted)
                        }
                    }
                }
            }
        }
        nextLine(s, journey)?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = NixType.Small, color = c.textSecondary)
        }
    }
    val others = journey.rewards.filter { it !is Reward.Coin }
    if (others.isNotEmpty()) {
        SectionLabel(s.journeyMore)
        NixCard(Modifier.fillMaxWidth()) {
            others.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    row.forEach { r ->
                        val said = s.journeyEarnedLabel(title(s, journey.kind, r), formatDate(r.day, s), journey.name.forDisplay())
                        Column(
                            Modifier.weight(1f).padding(horizontal = 2.dp).pressable(haptic = true) { onOpen(r) }.clearAndSetSemantics { contentDescription = said; role = Role.Button },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            RewardArt(journey.kind, r, journey.weekly, 72.dp)
                            Spacer(Modifier.height(6.dp))
                            TileLabel(title(s, journey.kind, r), formatDate(r.day, s), c.textPrimary)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * A tile's name and its line under it, kept inside the tile's own third of the row: centred, a smaller second line,
 * and up to two lines so "Reach 365 days" (or the longer Arabic) wraps instead of running into the next tile.
 */
@Composable
private fun TileLabel(name: String, detail: String, nameColor: androidx.compose.ui.graphics.Color) {
    val c = Nix.colors
    Text(name, Modifier.fillMaxWidth(), style = NixType.SmallStrong, color = nameColor, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    Text(detail, Modifier.fillMaxWidth(), style = NixType.Smaller, color = c.textMuted, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
}

private fun nextLine(s: Strings, journey: HabitJourney): String? =
    journey.nextCoin?.let { (_, left) -> s.journeyNextMystery(units(s, journey, left)) }

/** A coin or badge, up close: its picture, words and date, with Play again. */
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
        androidx.compose.runtime.key(play) { SpinningCoin(journey.kind, reward, journey.weekly, fromMystery = true) }
        Spacer(Modifier.height(14.dp))
        EarnedForPill(journey)
        Spacer(Modifier.height(14.dp))
        Text(family(s, journey.kind).uppercase(), style = NixType.Eyebrow, color = c.accentWarm)
        Text(title(s, journey.kind, reward), style = NixType.Title, color = c.textPrimary, textAlign = TextAlign.Center)
        if (reward is Reward.Coin) {
            Text(s.rewardSpan(reward.tier.units, journey.weekly), style = NixType.BodyStrong, color = c.textSecondary)
        }
        if (reward is Reward.Record) {
            Text(s.journeyRecordSpan(units(s, journey, reward.from), units(s, journey, reward.to)), style = NixType.BodyStrong, color = c.textSecondary)
        }
        Spacer(Modifier.height(10.dp))
        Text(quote(s, journey.kind, reward), style = NixType.Body, color = c.textSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(s.journeyEarnedOn(formatDate(reward.day, s)), style = NixType.Small, color = c.textMuted)
    }
}

internal fun family(s: Strings, kind: HabitKind) = if (kind == HabitKind.QUIT) s.journeyNightJourney else s.journeyDawnBadges

internal fun title(s: Strings, kind: HabitKind, reward: Reward): String = when (reward) {
    is Reward.Coin -> s.coinName(kind, reward.tier)
    is Reward.Comeback -> s.comebackName(kind)
    is Reward.Record -> s.journeyRecordName
}

private fun quote(s: Strings, kind: HabitKind, reward: Reward): String = when (reward) {
    is Reward.Coin -> s.coinQuote(kind, reward.tier)
    is Reward.Comeback -> s.comebackQuote(kind)
    is Reward.Record -> s.journeyRecordQuote
}

/** "2 days", or "2 weeks" for a weekly habit. */
internal fun units(s: Strings, journey: HabitJourney, n: Int) = if (journey.weekly) s.weeksCount(n) else s.daysCount(n)

/** The reward notifications' words, from the app's strings (bound in DI for the domain planner). */
internal fun rewardNotificationText(s: Strings): com.adhamelgendy.nixura.domain.notification.RewardNotificationText =
    object : com.adhamelgendy.nixura.domain.notification.RewardNotificationText {
        override fun rewardName(kind: HabitKind, reward: Reward): String = title(s, kind, reward)
        override val rewardLockScreenTitle: String get() = s.rewardLockScreenTitle
    }
