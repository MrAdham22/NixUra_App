package com.adhamelgendy.nixura.presentation.guide

import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.strings.ArabicStrings
import com.adhamelgendy.nixura.presentation.strings.EnglishStrings
import com.adhamelgendy.nixura.presentation.strings.HelpTopicId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScreenTipsTest {

    private val routes: List<Route> = listOf(
        Route.Home, Route.BadHabits, Route.GoodHabits, Route.Events, Route.Coach, Route.Profile, Route.Settings,
        Route.BadHabitDetail(1), Route.GoodHabitDetail(1), Route.Help,
    )

    @Test fun idsAreUniqueAndEachTargetHasOneTip() {
        assertEquals(screenTips.size, screenTips.map { it.id }.toSet().size)
        assertEquals(screenTips.size, screenTips.map { it.target }.toSet().size)
        assertEquals(GuideTarget.entries.toSet(), screenTips.map { it.target }.toSet())
    }

    @Test fun atMostTwoTipsPerScreen() {
        routes.forEach { route -> assertTrue(screenTips.count { it.on(route) } <= 2, "too many tips on $route") }
    }

    @Test fun everyTipHasTextInBothLanguages() {
        for (tip in screenTips) for (signedIn in listOf(true, false)) {
            val (enTitle, enBody) = tip.text(EnglishStrings, signedIn)
            val (arTitle, arBody) = tip.text(ArabicStrings, signedIn)
            assertTrue(enTitle.isNotBlank() && enBody.isNotBlank())
            assertTrue(arTitle != enTitle && arBody != enBody, "${tip.id} is not translated")
        }
    }

    @Test fun pendingUntilEveryTipIsSeen() {
        assertTrue(tipsPending(emptySet()))
        assertTrue(!tipsPending(screenTips.map { it.id }.toSet()))
    }

    @Test fun everyHelpTopicIsWrittenInBothLanguagesInTheSameOrder() {
        assertEquals(HelpTopicId.entries, EnglishStrings.helpTopics.map { it.id })
        assertEquals(HelpTopicId.entries, ArabicStrings.helpTopics.map { it.id })
        EnglishStrings.helpTopics.zip(ArabicStrings.helpTopics).forEach { (en, ar) ->
            assertEquals(en.sections.size, ar.sections.size, "${en.id}: section count differs")
        }
    }
}
