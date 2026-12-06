package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.adhamelgendy.nixura.domain.reward.HabitJourney
import com.adhamelgendy.nixura.domain.reward.HabitKind
import com.adhamelgendy.nixura.presentation.appearance.HabitThemes
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.components.icon
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixColors
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.theme.NixUraPalette
import com.adhamelgendy.nixura.presentation.util.forDisplay

/** How a habit is recognised next to its rewards: the colour and icon its own card uses. */
internal data class HabitMarkLook(val fill: Brush, val accent: Color, val icon: NixIcon, val ink: Color)

/**
 * Good habits: their stored theme ([HabitThemes.visualFor]: water blue, prayer gold, the theme's icon). Quit habits:
 * the colour the user picked for the card, or the brand's night-to-dawn colours, with the icon their card shows
 * (the recognised topic; the quit shield when there is none).
 */
internal fun habitMarkLook(journey: HabitJourney, c: NixColors): HabitMarkLook = when (journey.kind) {
    HabitKind.GOOD -> {
        val visual = HabitThemes.visualFor(journey.theme, c)
        HabitMarkLook(SolidColor(visual.accent), visual.accent, visual.icon, inkOn(visual.accent))
    }
    HabitKind.QUIT -> {
        val icon = journey.topic?.icon() ?: NixIcon.Shield
        journey.colorArgb?.let { argb ->
            val color = Color(argb.toInt())
            HabitMarkLook(SolidColor(color), color, icon, inkOn(color))
        } ?: HabitMarkLook(
            Brush.linearGradient(listOf(NixUraPalette.Plum, NixUraPalette.Rose, NixUraPalette.Orange)),
            NixUraPalette.Orange,
            icon,
            Color.White,
        )
    }
}

private fun inkOn(color: Color): Color = if (color.luminance() > 0.4f) NixUraPalette.Navy else Color.White

/** A small disc in the habit's colour with its icon. Decorative: the habit's name is always said next to it. */
@Composable
internal fun HabitMark(journey: HabitJourney, size: Dp, modifier: Modifier = Modifier, ring: Color? = null) {
    val look = habitMarkLook(journey, Nix.colors)
    Box(
        modifier.size(size)
            .then(if (ring != null) Modifier.border(2.dp, ring, CircleShape) else Modifier)
            .padding(if (ring != null) 2.dp else 0.dp)
            .background(look.fill, CircleShape),
        contentAlignment = Alignment.Center,
    ) { NixIconView(look.icon, look.ink, size = size * 0.55f) }
}

/** "Earned for: Drink water", with the habit's mark: shown under a reward wherever it is shown up close. */
@Composable
internal fun EarnedForPill(journey: HabitJourney, modifier: Modifier = Modifier) {
    val c = Nix.colors
    val accent = habitMarkLook(journey, c).accent
    Row(
        modifier
            .background(accent.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HabitMark(journey, 24.dp)
        Text(
            LocalStrings.current.journeyEarnedFor(journey.name.forDisplay()),
            style = NixType.SmallStrong,
            color = c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
