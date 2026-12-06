package com.adhamelgendy.nixura.presentation.journey

import androidx.compose.ui.graphics.Color
import com.adhamelgendy.nixura.domain.reward.HabitJourney
import com.adhamelgendy.nixura.domain.reward.HabitKind
import com.adhamelgendy.nixura.domain.recognition.HabitTopic
import com.adhamelgendy.nixura.domain.theme.HabitTheme
import com.adhamelgendy.nixura.presentation.appearance.HabitThemes
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.icon
import com.adhamelgendy.nixura.presentation.theme.DarkNixColors
import com.adhamelgendy.nixura.presentation.theme.LightNixColors
import kotlin.test.Test
import kotlin.test.assertEquals

/** A reward shows which habit it was earned for, in that habit's own colour and icon. */
class HabitMarkTest {
    private fun journey(kind: HabitKind, theme: HabitTheme = HabitTheme.DEFAULT, colorArgb: Long? = null) =
        HabitJourney(1, kind, "Habit", weekly = false, rewards = emptyList(), currentUnits = 0, theme = theme, colorArgb = colorArgb)

    @Test
    fun goodHabitsUseTheirStoredTheme() {
        listOf(DarkNixColors, LightNixColors).forEach { c ->
            HabitTheme.entries.forEach { theme ->
                val visual = HabitThemes.visualFor(theme, c)
                val look = habitMarkLook(journey(HabitKind.GOOD, theme), c)
                assertEquals(visual.accent, look.accent, "$theme")
                assertEquals(visual.icon, look.icon, "$theme")
            }
        }
    }

    @Test
    fun quitHabitsUseTheColourPickedForTheirCard() {
        val look = habitMarkLook(journey(HabitKind.QUIT, colorArgb = 0xFF2E78C4), DarkNixColors)
        assertEquals(Color(0xFF2E78C4), look.accent)
        assertEquals(NixIcon.Shield, look.icon)
    }

    @Test
    fun quitHabitsShowTheIconTheirCardShows() {
        val look = habitMarkLook(journey(HabitKind.QUIT).copy(topic = HabitTopic.SMOKING), DarkNixColors)
        assertEquals(HabitTopic.SMOKING.icon(), look.icon)
    }

    @Test
    fun quitHabitsWithoutATopicUseTheShield() {
        assertEquals(NixIcon.Shield, habitMarkLook(journey(HabitKind.QUIT), DarkNixColors).icon)
    }

    @Test
    fun theIconStaysReadableOnLightAndDarkColours() {
        assertEquals(Color.White, habitMarkLook(journey(HabitKind.QUIT, colorArgb = 0xFF1D1A39), DarkNixColors).ink)
        assertEquals(
            com.adhamelgendy.nixura.presentation.theme.NixUraPalette.Navy,
            habitMarkLook(journey(HabitKind.QUIT, colorArgb = 0xFFE8BCB9), DarkNixColors).ink,
        )
    }
}
