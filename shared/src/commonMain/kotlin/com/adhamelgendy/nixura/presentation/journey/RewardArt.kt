package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adhamelgendy.nixura.domain.reward.HabitKind
import com.adhamelgendy.nixura.domain.reward.Reward
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import nixura.shared.generated.resources.Res
import nixura.shared.generated.resources.allDrawableResources

/**
 * A reward's picture. The pictures are exported, unchanged, from the approved sample (docs/design/dawn-coins-v2.html:
 * `reward_dawn_*` are the Sun seal Dawn Badges for good habits, `reward_night_*` the Night Journey coins for quit
 * habits; `reward_*_record` the Further Than Ever coin from docs/design/constellation-art-and-record-token.html), so the
 * app shows exactly what was chosen. Night Journey coins carry their label ("14 DAYS") as text drawn
 * here, so it follows the app language and digits. Only earned rewards are drawn: one still to come is a
 * [MysteryReward].
 */
@Composable
fun RewardArt(kind: HabitKind, reward: Reward, weekly: Boolean, size: Dp, modifier: Modifier = Modifier) {
    val key = artKey(kind, reward, weekly)
    Box(modifier.size(size)) {
        Res.allDrawableResources[key]?.let { resource ->
            val sidePx = with(LocalDensity.current) { size.roundToPx() }
            Image(rememberRewardArt(key, resource, sidePx), contentDescription = null, modifier = Modifier.fillMaxSize())
        }
        // The record coin (the trail past the old flag) has no label, as in its sample.
        if (kind == HabitKind.QUIT && reward !is Reward.Record) NightLabel(reward, weekly, size)
    }
}

/** The resource name of a reward's picture. */
internal fun artKey(kind: HabitKind, reward: Reward, weekly: Boolean): String = when (kind) {
    HabitKind.QUIT -> "reward_night_" + when (reward) {
        is Reward.Coin -> reward.tier.ordinal.toString()
        is Reward.Comeback -> "suhayl"
        is Reward.Record -> "record"
    }
    HabitKind.GOOD -> "reward_dawn_" + when (reward) {
        is Reward.Coin -> (if (weekly) "week_" else "") + reward.tier.ordinal
        is Reward.Comeback -> "rise"
        is Reward.Record -> "record"
    }
}

/** The light tone of each Night Journey coin's metal (the sample's ramp), used for its label. */
private val nightInk = listOf(
    0xFFA39DDB, 0xFFC9A2E4, 0xFFE27C9A, 0xFFF4A7B4, 0xFFFFC48F, 0xFFFFE2C2, 0xFFFFF4F1, 0xFFF3EEFF, 0xFFFFF6EC,
).map { Color(it) }

/** The label inside a Night Journey coin, where the sample has it: centred, its baseline at 84% of the coin. */
@Composable
private fun NightLabel(reward: Reward, weekly: Boolean, size: Dp) {
    val s = LocalStrings.current
    val text = when (reward) {
        is Reward.Coin -> s.rewardSpan(reward.tier.units, weekly)
        else -> s.comebackName(HabitKind.QUIT)
    }.uppercase()
    val ink = nightInk[if (reward is Reward.Coin) reward.tier.ordinal else 3]
    val unit = size.value / 100f
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        // 6.2 units tall text, its box centred on y = 82 (the sample's baseline is 84).
        val density = androidx.compose.ui.platform.LocalDensity.current
        val fontPx = with(density) { (6.2f * unit).dp.toSp() }
        Text(
            text,
            letterSpacing = with(density) { (1.2f * unit).dp.toSp() },
            modifier = Modifier.fillMaxWidth(0.42f).offset(y = (77.5f * unit).dp),
            style = TextStyle(fontSize = fontPx, fontWeight = FontWeight.ExtraBold, color = ink.copy(alpha = 0.9f), textAlign = TextAlign.Center, lineHeight = fontPx * 1.15f),
            maxLines = 1,
            softWrap = false,
        )
    }
}
