package com.adhamelgendy.nixura.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.adhamelgendy.nixura.domain.event.EventGroup
import com.adhamelgendy.nixura.domain.event.EventTimelineBuilder
import com.adhamelgendy.nixura.presentation.components.EventCompactRow
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.util.forDisplay
import kotlin.time.Duration.Companion.milliseconds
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

    val timeline = remember(state.events, now / 60_000L) { EventTimelineBuilder.build(state.events, now, days::dayIndexOf) }
    var pastOpen by rememberSaveable { mutableStateOf(false) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    fun dateOf(event: Event) = formatDateTime(
        event.targetAtEpochMillis, days, s,
        includeYear = EventTimelineBuilder.showsYear(event.targetAtEpochMillis, now, days::dayIndexOf),
    )

    // Long press (or the card's More button): Edit, Add to Home screen where widgets exist, Delete.
    fun openOptions(event: Event) {
        val actions = listOf(SheetAction(s.editEvent, NixIcon.Pencil) { navigator.push(Route.EventForm(event.id)) }) +
            listOfNotNull(addToHome?.let { pin -> SheetAction(s.widgetAddToHome, NixIcon.Home) { pin(WidgetKind.EVENT, event.id) } })
        deleteFlow.open(DeletableItem.Event(event.id), event.title, actions)
    }

    @Composable
    fun CompactRow(event: Event) {
        val passed = event.targetAtEpochMillis <= now
        val daysLeft = EventTimelineBuilder.daysToGo(event.targetAtEpochMillis, now, days::dayIndexOf)
        EventCompactRow(
            event = event,
            dateText = dateOf(event),
            endValue = when {
                passed -> s.passedAgo(s.durationWords((now - event.targetAtEpochMillis).milliseconds))
                daysLeft == 0L -> s.todayLabel
                else -> s.daysCount(daysLeft.toInt())
            },
            endCaption = if (passed) null else if (daysLeft == 0L) "" else s.eventToGo,
            onClick = { navigator.push(Route.EventForm(event.id)) },
            nowMillis = now,
            onLongClick = { openOptions(event) },
        )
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
                secondaryText = s.eventsImportFromCalendar,
                onSecondary = { navigator.push(Route.Integrations) },
            )
        }
        timeline.next?.let { next ->
            SectionLabel(s.eventsNextUp)
            // The next event keeps the full card and carries the first-visit tip about events.
            Box(Modifier.guideTarget(GuideTarget.EventCard)) {
                EventCard(
                    next, now, dateOf(next),
                    onClick = { navigator.push(Route.EventForm(next.id)) },
                    onLongClick = { openOptions(next) },
                    byThen = vm.byThen(next, now)?.let { s.eventByThen(s.daysCount(it.days.toInt()), it.habit.name.forDisplay()) },
                )
            }
        }
        timeline.later.forEach { (group, events) ->
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(
                    when (group) {
                        EventGroup.THIS_WEEK -> s.eventsThisWeek
                        EventGroup.THIS_MONTH -> s.eventsThisMonth
                        EventGroup.LATER -> s.eventsLater
                    },
                )
                events.forEach { CompactRow(it) }
            }
        }
        if (timeline.past.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Past events are history: folded into one row, opened on request (remembered).
                NixCard(
                    if (timeline.next == null) Modifier.guideTarget(GuideTarget.EventCard) else Modifier,
                    onClick = { pastOpen = !pastOpen },
                    padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                    shapeRadius = 18.dp,
                ) {
                    Row(Modifier.semantics { stateDescription = if (pastOpen) s.foldExpanded else s.foldCollapsed }, verticalAlignment = Alignment.CenterVertically) {
                        Text(s.eventsPastFolded(timeline.past.size), style = NixType.BodyStrong, color = c.textSecondary, modifier = Modifier.weight(1f))
                        NixIconView(NixIcon.Chevron, c.textMuted, size = 18.dp, // Down when open; the chevron is mirrored in right-to-left, so it turns the other way there.
                            modifier = Modifier.rotate(if (!pastOpen) 0f else if (rtl) -90f else 90f))
                    }
                }
                if (pastOpen) timeline.past.forEach { CompactRow(it) }
            }
        }
    }
}
