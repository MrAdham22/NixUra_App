package com.adhamelgendy.nixura.presentation.guide

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adhamelgendy.nixura.domain.reward.CoinTier
import com.adhamelgendy.nixura.domain.reward.HabitKind
import com.adhamelgendy.nixura.domain.reward.Reward
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.journey.MysteryReward
import com.adhamelgendy.nixura.presentation.journey.RewardArt
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType

/**
 * The rewards teaser (owner, 2026-12-05): the first Night Journey coin and the first Dawn Badge, the two a new user
 * can earn tomorrow, and one locked reward for everything else, drawn as the rewards screen draws it (the dark "?"
 * mystery tile, never the art). Never more examples: the rest stay to be found.
 */
@Composable
internal fun RewardsTeaser(modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    val first = Reward.Coin(CoinTier.HILAL, 0)
    val oneDay = s.daysCount(1)
    Row(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                contentDescription = "${s.journeyNightJourney}, $oneDay. ${s.journeyDawnBadges}, $oneDay. ${s.rewardsTeaserMore}"
            },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Example(s.journeyNightJourney, oneDay, Modifier.weight(1f)) { RewardArt(HabitKind.QUIT, first, weekly = false, size = 76.dp) }
        Example(s.journeyDawnBadges, oneDay, Modifier.weight(1f)) { RewardArt(HabitKind.GOOD, first, weekly = false, size = 76.dp) }
        Example(s.rewardsTeaserMore, "", Modifier.weight(1f)) { MysteryReward(76.dp) }
    }
}

@Composable
private fun Example(title: String, detail: String, modifier: Modifier, art: @Composable () -> Unit) {
    val c = Nix.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        art()
        Text(title, style = NixType.SmallStrong, color = c.textPrimary, textAlign = TextAlign.Center)
        if (detail.isNotEmpty()) Text(detail, style = NixType.Small, color = c.textMuted, textAlign = TextAlign.Center)
    }
}
