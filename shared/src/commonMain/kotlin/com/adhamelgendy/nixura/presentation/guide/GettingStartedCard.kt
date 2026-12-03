package com.adhamelgendy.nixura.presentation.guide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.guide.GettingStarted
import com.adhamelgendy.nixura.domain.guide.GettingStartedStep
import com.adhamelgendy.nixura.domain.widget.WidgetKind
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.NixProgressBar
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.components.pressable
import com.adhamelgendy.nixura.presentation.components.rememberAddToHomeAction
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.strings.Strings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import org.koin.compose.viewmodel.koinViewModel

/** The user's data the checklist reads; Home already has it, so it is passed in instead of read twice. */
data class GettingStartedData(
    val firstQuitHabitId: Long?,
    val firstGoodHabitId: Long?,
    val anyGoodHabitLogged: Boolean,
    val hasEvent: Boolean,
)

/**
 * "Getting started" on Home: a few real actions that teach the rest of the app. Each row opens the place where it
 * happens (and its first-visit tip plays there). Ticks come from the user's data or from doing the thing; the card
 * leaves once every row is ticked or the user hides it.
 */
@Composable
fun GettingStartedCard(navigator: Navigator, data: GettingStartedData, voiceAvailable: Boolean, onSayIt: () -> Unit) {
    val vm: GuideViewModel = koinViewModel()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val current = progress ?: return
    val addToHome = rememberAddToHomeAction()
    val facts = GettingStarted.Facts(
        hasQuitHabit = data.firstQuitHabitId != null,
        hasEvent = data.hasEvent,
        anyGoodHabitLogged = data.anyGoodHabitLogged,
    )
    // What the data proves is saved, so the row stays ticked if that habit is deleted later.
    val proven = GettingStarted.provenByData(facts)
    LaunchedEffect(proven) { proven.forEach(vm::onStepDone) }

    val steps = GettingStarted.steps(widgetsAvailable = addToHome != null, voiceAvailable = voiceAvailable)
    if (!GettingStarted.isVisible(current, facts, steps)) return
    val done = GettingStarted.done(current, facts)
    val s = LocalStrings.current
    val c = Nix.colors

    fun open(step: GettingStartedStep) = when (step) {
        GettingStartedStep.QUIT -> navigator.push(Route.BadHabitForm())
        GettingStartedStep.LOG_GOOD ->
            if (data.firstGoodHabitId == null) navigator.push(Route.GoodHabitForm()) else navigator.selectTab(Route.GoodHabits)
        GettingStartedStep.EVENT -> navigator.push(Route.EventForm())
        GettingStartedStep.TIMELINE -> when {
            data.firstQuitHabitId != null -> navigator.push(Route.BadHabitDetail(data.firstQuitHabitId))
            data.firstGoodHabitId != null -> navigator.push(Route.GoodHabitDetail(data.firstGoodHabitId))
            else -> navigator.push(Route.BadHabitForm())
        }
        GettingStartedStep.SAY_IT -> onSayIt()
        GettingStartedStep.COACH -> navigator.selectTab(Route.Coach)
        GettingStartedStep.HOME_WIDGET -> when {
            addToHome == null -> Unit
            data.firstQuitHabitId != null -> addToHome(WidgetKind.QUIT_COUNTER, data.firstQuitHabitId)
            data.firstGoodHabitId != null -> addToHome(WidgetKind.GOOD_QUICK_LOG, data.firstGoodHabitId)
            else -> navigator.push(Route.BadHabitForm())
        }
    }

    NixCard(Modifier.fillMaxWidth(), color = c.surfaceRaised) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(s.gsTitle, style = NixType.Heading, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text(s.gsCount(steps.count { it in done }, steps.size), style = NixType.Small, color = c.textMuted)
        }
        Spacer(Modifier.height(10.dp))
        NixProgressBar(steps.count { it in done }.toFloat() / steps.size, height = 6.dp)
        Spacer(Modifier.height(6.dp))
        steps.forEach { step ->
            val ticked = step in done
            Row(
                Modifier
                    .fillMaxWidth()
                    .pressable(enabled = !ticked, pressedScale = 0.98f) { open(step) }
                    .padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(22.dp).clip(CircleShape).background(if (ticked) c.positive else c.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    if (ticked) NixIconView(NixIcon.Tick, c.onAccent, size = 14.dp, strokeWidth = 2.4f)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    stepLabel(step, s), style = NixType.Body,
                    color = if (ticked) c.textMuted else c.textPrimary, modifier = Modifier.weight(1f),
                )
                if (!ticked) NixIconView(NixIcon.Chevron, c.textMuted, size = 16.dp)
            }
        }
        Text(
            s.gsHide, style = NixType.SmallStrong, color = c.accent,
            modifier = Modifier.align(Alignment.End).pressable { vm.onHideChecklist() }.padding(top = 6.dp, start = 12.dp, bottom = 2.dp),
        )
    }
}

internal fun stepLabel(step: GettingStartedStep, s: Strings): String = when (step) {
    GettingStartedStep.QUIT -> s.gsQuit
    GettingStartedStep.LOG_GOOD -> s.gsLogGood
    GettingStartedStep.EVENT -> s.gsEvent
    GettingStartedStep.TIMELINE -> s.gsTimeline
    GettingStartedStep.SAY_IT -> s.gsSayIt
    GettingStartedStep.COACH -> s.gsCoach
    GettingStartedStep.HOME_WIDGET -> s.gsWidget
}
