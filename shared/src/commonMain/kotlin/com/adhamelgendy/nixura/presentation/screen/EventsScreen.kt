package com.adhamelgendy.nixura.presentation.screen

import androidx.compose.foundation.layout.Box
import com.adhamelgendy.nixura.domain.model.Event
import com.adhamelgendy.nixura.presentation.components.GlowIconButton
import com.adhamelgendy.nixura.domain.widget.WidgetKind
import com.adhamelgendy.nixura.presentation.components.rememberAddToHomeAction
import com.adhamelgendy.nixura.presentation.deletion.SheetAction
import com.adhamelgendy.nixura.domain.usecase.DeletableItem
import com.adhamelgendy.nixura.presentation.deletion.rememberDeleteFlow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.adhamelgendy.nixura.presentation.guide.GuideTarget
import com.adhamelgendy.nixura.presentation.guide.guideTarget
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.time.DayCalculator
import com.adhamelgendy.nixura.presentation.components.EmptyState
import com.adhamelgendy.nixura.presentation.components.ErrorBanner
import com.adhamelgendy.nixura.presentation.components.EventCard
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconButton
import com.adhamelgendy.nixura.presentation.components.ScreenHeader
import com.adhamelgendy.nixura.presentation.components.SectionLabel
import com.adhamelgendy.nixura.presentation.components.TabScreen
import com.adhamelgendy.nixura.presentation.events.EventsViewModel
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.util.formatDateTime
import com.adhamelgendy.nixura.presentation.util.rememberNowMillis
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun EventsScreen(navigator: Navigator) {
    val vm: EventsViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val now by rememberNowMillis()
    val days = koinInject<DayCalculator>()
    val s = LocalStrings.current
    val c = Nix.colors
    val deleteFlow = rememberDeleteFlow()
    val addToHome = rememberAddToHomeAction()

    val upcoming = state.events.filter { it.targetAtEpochMillis > now }
    val past = state.events.filter { it.targetAtEpochMillis <= now }.sortedByDescending { it.targetAtEpochMillis }

    // One card for both lists. Long press (or the card's More button): Edit, Add to Home screen where widgets exist, Delete.
    @Composable
    fun EventRow(event: Event, tipped: Boolean = false) {
        val actions = listOf(SheetAction(s.editEvent, NixIcon.Pencil) { navigator.push(Route.EventForm(event.id)) }) +
            listOfNotNull(addToHome?.let { pin -> SheetAction(s.widgetAddToHome, NixIcon.Home) { pin(WidgetKind.EVENT, event.id) } })
        // The first event on screen carries the first-visit tip about events.
        Box(if (tipped) Modifier.guideTarget(GuideTarget.EventCard) else Modifier) {
            EventCard(
                event, now, formatDateTime(event.targetAtEpochMillis, days, s),
                onClick = { navigator.push(Route.EventForm(event.id)) },
                onLongClick = { deleteFlow.open(DeletableItem.Event(event.id), event.title, actions) },
            )
        }
    }

    TabScreen {
        ScreenHeader(
            eyebrow = s.eventsEyebrow,
            title = s.eventsTitle,
            subtitle = s.eventsSubtitle,
            trailing = {
                GlowIconButton(
                    NixIcon.Plus,
                    { navigator.push(Route.EventForm()) },
                    label = s.eventsAdd,
                )
            },
        )
        state.errorMessage?.let { ErrorBanner(it, vm::onDismissError) }

        if (!state.isLoading && state.events.isEmpty()) {
            EmptyState(
                icon = NixIcon.Calendar,
                title = s.eventsEmptyTitle,
                body = s.eventsEmptyBody,
                actionText = s.eventsAdd,
                onAction = { navigator.push(Route.EventForm()) },
            )
        }
        if (upcoming.isNotEmpty()) {
            SectionLabel(s.upcoming)
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { upcoming.forEachIndexed { i, e -> EventRow(e, tipped = i == 0) } }
        }
        if (past.isNotEmpty()) {
            SectionLabel(s.pastEvents)
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) { past.forEachIndexed { i, e -> EventRow(e, tipped = i == 0 && upcoming.isEmpty()) } }
        }
    }
}
