package com.adhamelgendy.nixura.presentation.screen

import com.adhamelgendy.nixura.presentation.goodhabits.water.WaterAddButton
import com.adhamelgendy.nixura.domain.widget.WidgetKind
import com.adhamelgendy.nixura.presentation.components.rememberAddToHomeAction
import com.adhamelgendy.nixura.presentation.deletion.SheetAction
import com.adhamelgendy.nixura.presentation.util.forDisplay
import com.adhamelgendy.nixura.domain.recognition.GoodHabitFillStyle
import com.adhamelgendy.nixura.domain.recognition.PrayerHabitDetector
import com.adhamelgendy.nixura.presentation.components.ringSweep
import com.adhamelgendy.nixura.presentation.components.GoodHabitButton
import com.adhamelgendy.nixura.presentation.components.PrayerBeads
import com.adhamelgendy.nixura.presentation.components.MAX_PRAYER_BEADS
import com.adhamelgendy.nixura.domain.usecase.DeletableItem
import com.adhamelgendy.nixura.presentation.deletion.rememberDeleteFlow
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.auth.SessionManager
import com.adhamelgendy.nixura.domain.auth.SessionState
import com.adhamelgendy.nixura.domain.time.DayCalculator
import com.adhamelgendy.nixura.presentation.coach.CoachViewModel
import com.adhamelgendy.nixura.presentation.components.QuitHabitRow
import com.adhamelgendy.nixura.presentation.components.EventCard
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconButton
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.ScoreKind
import com.adhamelgendy.nixura.presentation.components.ScoreSheet
import com.adhamelgendy.nixura.presentation.components.SectionLabel
import com.adhamelgendy.nixura.presentation.components.SeeAllLink
import com.adhamelgendy.nixura.presentation.components.TabScreen
import com.adhamelgendy.nixura.presentation.components.pressable
import com.adhamelgendy.nixura.presentation.components.rememberCompletionPulse
import com.adhamelgendy.nixura.presentation.components.goodProgressText
import com.adhamelgendy.nixura.presentation.components.rememberGoodFill
import com.adhamelgendy.nixura.presentation.events.EventsViewModel
import com.adhamelgendy.nixura.presentation.goodhabits.GoodHabitUi
import com.adhamelgendy.nixura.presentation.goodhabits.GoodHabitsViewModel
import com.adhamelgendy.nixura.presentation.guide.GuideTarget
import com.adhamelgendy.nixura.presentation.guide.guideTarget
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.habits.HabitsViewModel
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.profile.ProfileStats
import com.adhamelgendy.nixura.presentation.profile.ProfileViewModel
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.util.formatDateTime
import com.adhamelgendy.nixura.presentation.util.rememberNowMillis
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private const val MAX_TODAY_ROWS = 4

/** The dashboard: progress at a glance, today's check-ins in one tap, then what's running and what's next. */
@Composable
fun HomeScreen(navigator: Navigator) {
    val habitsVm: HabitsViewModel = koinViewModel()
    val goodVm: GoodHabitsViewModel = koinViewModel()
    val eventsVm: EventsViewModel = koinViewModel()
    val profileVm: ProfileViewModel = koinViewModel()
    val coachVm: CoachViewModel = koinViewModel()
    val habits by habitsVm.uiState.collectAsStateWithLifecycle()
    val good by goodVm.uiState.collectAsStateWithLifecycle()
    val events by eventsVm.uiState.collectAsStateWithLifecycle()
    val profile by profileVm.uiState.collectAsStateWithLifecycle()
    val coach by coachVm.uiState.collectAsStateWithLifecycle()
    val session by koinInject<SessionManager>().state.collectAsStateWithLifecycle()
    val now by rememberNowMillis()
    val days = koinInject<DayCalculator>()
    val reducedMotion = rememberReducedMotion()
    val s = LocalStrings.current
    val c = Nix.colors
    var scoreSheet by remember { mutableStateOf<ScoreKind?>(null) }
    val voiceVm: com.adhamelgendy.nixura.presentation.voice.VoiceNoteViewModel = koinViewModel()
    val deleteFlow = rememberDeleteFlow()
    val addToHome = rememberAddToHomeAction()
    val reminders = com.adhamelgendy.nixura.presentation.goodhabits.reminders.rememberHabitReminders()
    val today = com.adhamelgendy.nixura.presentation.today.rememberTodaySheetAction()
    // Long-press sheet of a good habit: Edit, Reminders, Show in Today notification, Add to Home screen (where widgets exist), then Delete.
    fun goodHabitSheetActions(id: Long): List<SheetAction> = listOf(
        SheetAction(s.editHabit, NixIcon.Pencil) { navigator.push(Route.GoodHabitForm(id)) },
    ) + listOfNotNull(
        // Phase C: "Reminders: On · every 2 h", between Edit and Add to Home screen (PLAN.md).
        reminders.sheetAction(id),
        today?.sheetAction(id), // phase D: "Show in Today notification" for this habit
        addToHome?.let { pin -> SheetAction(s.widgetAddToHome, NixIcon.Home) { pin(WidgetKind.GOOD_QUICK_LOG, id) } },
    )
    val quitActions = rememberQuitCardActions(navigator, deleteFlow)

    val hour = (days.millisOfDay(now) / 3_600_000L).toInt()
    val dayPart = com.adhamelgendy.nixura.domain.time.DayPart.ofHour(hour)
    // Up late is when cravings hit hardest, so at night the Quitting list comes first; daytime keeps the usual order.
    val quittingFirst = dayPart == com.adhamelgendy.nixura.domain.time.DayPart.NIGHT
    val greeting = when (dayPart) {
        com.adhamelgendy.nixura.domain.time.DayPart.NIGHT -> s.greetingNight
        com.adhamelgendy.nixura.domain.time.DayPart.MORNING -> s.greetingMorning
        com.adhamelgendy.nixura.domain.time.DayPart.AFTERNOON -> s.greetingAfternoon
        com.adhamelgendy.nixura.domain.time.DayPart.EVENING -> s.greetingEvening
    }
    val nextEvent = events.events.firstOrNull { it.targetAtEpochMillis > now }
    val stats = profile.stats
    val nothingYet = habits.habits.isEmpty() && good.habits.isEmpty() && nextEvent == null

    TabScreen {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                // First name only. The mic takes room at the end, so a long name wraps to a second line instead of being cut.
                if (profile.name.isBlank()) greeting else "$greeting, ${profile.name.trim().substringBefore(' ').forDisplay()}",
                style = NixType.Title,
                color = c.textPrimary,
                modifier = Modifier.weight(1f),
            )
            // Voice sits by the greeting, not on a card of its own: Home is where the app opens, and it adds anything.
            if (voiceVm.supported) {
                Spacer(Modifier.width(8.dp))
                com.adhamelgendy.nixura.presentation.voice.VoiceMicButton(onClick = voiceVm::open, modifier = Modifier.guideTarget(GuideTarget.Voice))
            }
        }

        if (session is SessionState.SignedOut) GuestBanner { navigator.push(Route.Auth.Login) }

        // Loading, empty or ready, from the ViewModels' own state. A skeleton only after 300 ms, then a crossfade.
        val phase = homePhase(habits.isLoading, good.isLoading, events.isLoading, hasAnything = !nothingYet)
        val showSkeleton = rememberShowSkeleton(phase == HomePhase.Loading)
        val firstContent = koinInject<com.adhamelgendy.nixura.presentation.startup.FirstContentSignal>()
        if (phase != HomePhase.Loading) androidx.compose.runtime.LaunchedEffect(Unit) { firstContent.contentShown() }
        val shown: HomePhase? = if (phase != HomePhase.Loading) phase else HomePhase.Loading.takeIf { showSkeleton }
        Crossfade(shown, animationSpec = tween(if (reducedMotion) 0 else 260), label = "homeContent") { current ->
            // Sections sit 16dp apart; a label stays close to its own cards (4dp: the See-all link already brings
            // ~14dp of touch padding), so each label reads as belonging to what is under it (owner, 2026-12-12).
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                when (current) {
                    null -> Unit
                    HomePhase.Loading -> HomeSkeleton()
                    HomePhase.Empty -> StartCard(navigator)
                    HomePhase.Ready -> {
                        val quittingBlock: @Composable () -> Unit = {
                            if (habits.habits.isNotEmpty()) HomeSection({ SectionLabel(s.quittingSection) { SeeAllLink(onClick = { navigator.selectTab(Route.BadHabits) }) } }) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    habits.habits.take(MAX_QUIT_ROWS).forEach {
                                        QuitHabitRow(
                                            it,
                                            onClick = { navigator.push(Route.BadHabitDetail(it.habitId)) },
                                            onLongClick = { quitActions.openOptions(it) },
                                            onCraving = { quitActions.craving(it) },
                                        )
                                    }
                                }
                            }
                        }
                        if (quittingFirst) quittingBlock()

                        // New rewards play as their own moment (a notification, or on opening the app), not on this card.
                        // Discipline is a 7-day score, so the card is labelled "This week" (owner choice); the habit list below is "Building".
                        HomeSection({ SectionLabel(s.homeThisWeek) }, gap = 10.dp) { ProgressCard(stats, onOpen = { scoreSheet = it }) }

                        // The coach's one-line read of the scores sits right under them.
                        coach.insight?.let { insight ->
                            NixCard(Modifier.fillMaxWidth(), onClick = { navigator.selectTab(Route.Coach) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NixIconView(NixIcon.Sparkle, c.accentWarm, size = 20.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(s.homeThought.uppercase(), style = NixType.Eyebrow, color = c.textMuted)
                                        Spacer(Modifier.height(2.dp))
                                        Text(insight.body, style = NixType.Small, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    NixIconView(NixIcon.Chevron, c.textMuted, size = 16.dp)
                                }
                            }
                        }

                        com.adhamelgendy.nixura.presentation.guide.GettingStartedCard(
                            navigator,
                            com.adhamelgendy.nixura.presentation.guide.GettingStartedData(
                                firstQuitHabitId = habits.habits.firstOrNull()?.habitId,
                                firstGoodHabitId = good.habits.firstOrNull()?.id,
                                anyGoodHabitLogged = good.habits.any { h -> h.countsByDay.values.any { it > 0 } },
                                hasEvent = events.events.isNotEmpty(),
                            ),
                            voiceAvailable = voiceVm.supported,
                            onSayIt = voiceVm::open,
                        )

                        if (good.habits.isNotEmpty()) HomeSection({ SectionLabel(s.buildingSection) { SeeAllLink(onClick = { navigator.selectTab(Route.GoodHabits) }) } }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                good.habits.take(MAX_TODAY_ROWS).forEach { habit ->
                                    TodayRow(
                                        habit,
                                        onOpen = { navigator.push(Route.GoodHabitDetail(habit.id)) },
                                        onLongClick = { deleteFlow.open(DeletableItem.GoodHabit(habit.id), habit.name, goodHabitSheetActions(habit.id)) },
                                        onPlus = { goodVm.onChangeToday(habit.id, +1) },
                                    )
                                }
                            }
                        }

                        if (!quittingFirst) quittingBlock()

                        if (nextEvent != null) HomeSection({ SectionLabel(s.nextEventSection) { SeeAllLink(onClick = { navigator.selectTab(Route.Events) }) } }) {
                            EventCard(
                                nextEvent, now, formatDateTime(nextEvent.targetAtEpochMillis, days, s),
                                onClick = { navigator.push(Route.EventForm(nextEvent.id)) },
                                onLongClick = { deleteFlow.open(DeletableItem.Event(nextEvent.id), nextEvent.title, listOf(SheetAction(s.editEvent, NixIcon.Pencil) { navigator.push(Route.EventForm(nextEvent.id)) }) + listOfNotNull(addToHome?.let { pin -> SheetAction(s.widgetAddToHome, NixIcon.Home) { pin(WidgetKind.EVENT, nextEvent.id) } })) },
                            )
                        }
                    }
                }
            }
        }
    }

    scoreSheet?.let { kind -> ScoreSheet(kind, stats, onDismiss = { scoreSheet = null }) }
}

/** A clear way back to signing in for guests, and a reminder that their data is only on this phone. */
@Composable
private fun GuestBanner(onSignIn: () -> Unit) {
    val s = LocalStrings.current
    val c = Nix.colors
    NixCard(
        Modifier.fillMaxWidth(),
        onClick = onSignIn,
        color = c.accent.copy(alpha = 0.10f),
        borderColor = c.accent.copy(alpha = 0.30f),
        padding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.guestBannerTitle, style = NixType.SmallStrong, color = c.textPrimary)
                Text(s.guestBannerBody, style = NixType.Small, color = c.textSecondary)
            }
            Spacer(Modifier.width(10.dp))
            Text(s.authSignIn, style = NixType.SmallStrong, color = c.accent)
        }
    }
}

/** Shown instead of empty sections when there is nothing yet: one calm place to begin. */
@Composable
private fun StartCard(navigator: Navigator) {
    val s = LocalStrings.current
    val c = Nix.colors
    NixCard(Modifier.fillMaxWidth()) {
        Text(s.homeStartTitle, style = NixType.Heading, color = c.textPrimary)
        Spacer(Modifier.height(10.dp))
        StartRow(NixIcon.Shield, s.homeStartQuit, c.accent) { navigator.push(Route.BadHabitForm()) }
        StartRow(NixIcon.CircleCheck, s.homeStartBuild, c.positive) { navigator.push(Route.GoodHabitForm()) }
        StartRow(NixIcon.Calendar, s.homeStartEvent, c.accentWarm) { navigator.push(Route.EventForm()) }
    }
}

@Composable
private fun StartRow(icon: NixIcon, label: String, tint: Color, onClick: () -> Unit) {
    val c = Nix.colors
    Row(
        Modifier.fillMaxWidth().pressable(pressedScale = 0.98f, onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NixIconView(icon, tint, size = 22.dp)
        Spacer(Modifier.width(14.dp))
        Text(label, style = NixType.Body, color = c.textPrimary, modifier = Modifier.weight(1f))
        NixIconView(NixIcon.Plus, c.textMuted, size = 18.dp)
    }
}

/** Two rings with Momentum in the middle. Every part opens the explanation of its number. */
@Composable
private fun ProgressCard(stats: ProfileStats, onOpen: (ScoreKind) -> Unit) {
    val s = LocalStrings.current
    val c = Nix.colors
    NixCard(Modifier.fillMaxWidth().guideTarget(GuideTarget.Progress)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier.width(128.dp).pressable(pressedScale = 0.95f, haptic = true) { onOpen(ScoreKind.Momentum) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(128.dp), contentAlignment = Alignment.Center) {
                    ScoreRings(stats.quitScore, stats.disciplineScore, Modifier.size(128.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stats.momentum?.let { "$it%" } ?: "—", style = NixType.counter(24), color = c.textPrimary)
                        Text(s.momentum, style = NixType.Smaller, color = c.textMuted)
                    }
                }
                // Says what Momentum is made of, so the middle number is not a mystery.
                Text(
                    s.momentumCaption,
                    style = NixType.Smaller,
                    color = c.textMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ScoreLegend(s.quitScoreTitle, stats.quitScore, c.accentWarm) { onOpen(ScoreKind.BreakingFree) }
                ScoreLegend(s.disciplineScoreTitle, stats.disciplineScore, c.positive) { onOpen(ScoreKind.Discipline) }
                stats.disciplineDelta?.let {
                    Text(s.momentumDelta(it), style = NixType.Small, color = c.textMuted, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun ScoreLegend(label: String, score: Int?, color: Color, onClick: () -> Unit) {
    val c = Nix.colors
    Row(
        Modifier.fillMaxWidth().pressable(pressedScale = 0.97f, haptic = true, onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = NixType.Small, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(score?.let { "$it%" } ?: "—", style = NixType.counter(22), color = if (score == null) c.textMuted else color)
        }
        NixIconView(NixIcon.Chevron, c.textMuted, size = 14.dp)
    }
}

@Composable
private fun ScoreRings(quit: Int?, discipline: Int?, modifier: Modifier = Modifier, stroke: Dp = 11.dp) {
    val c = Nix.colors
    val settle = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessVeryLow)
    val outer by animateFloatAsState((quit ?: 0) / 100f, settle, label = "quitRing")
    val inner by animateFloatAsState((discipline ?: 0) / 100f, settle, label = "disciplineRing")
    val accent = c.accentWarm
    val positive = c.positive
    Canvas(modifier) {
        val width = stroke.toPx()
        val gap = width + 3.dp.toPx()
        ring(accent, outer, width, inset = width / 2)
        ring(positive, inner, width, inset = width / 2 + gap)
    }
}

private fun DrawScope.ring(color: Color, progress: Float, width: Float, inset: Float) {
    val diameter = size.minDimension - inset * 2
    val topLeft = Offset(inset, inset)
    val arc = Size(diameter, diameter)
    // The track is the "empty" state, strong enough to read as a ring on its own.
    drawArc(color.copy(alpha = 0.26f), 0f, 360f, false, topLeft, arc, style = Stroke(width))
    val sweep = ringSweep(progress)
    if (sweep > 0f) drawArc(color, -90f, sweep, false, topLeft, arc, style = Stroke(width, cap = StrokeCap.Round))
}

/** One line per good habit: it fills with green as you tap +, like its full card. */
@Composable
private fun TodayRow(habit: GoodHabitUi, onOpen: () -> Unit, onPlus: () -> Unit, onLongClick: () -> Unit) {
    // Its fill loops (water wave, prayer art): held still while the row is scrolled out of view.
    com.adhamelgendy.nixura.presentation.components.OnScreenGate { TodayRowBody(habit, onOpen, onPlus, onLongClick) }
}

@Composable
private fun TodayRowBody(habit: GoodHabitUi, onOpen: () -> Unit, onPlus: () -> Unit, onLongClick: () -> Unit) {
    val s = LocalStrings.current
    val look = rememberGoodFill(habit.progressCount, habit.progressTarget, habit.fillStyle)
    val pulse = rememberCompletionPulse(habit.goalReached)
    val water = habit.water
    NixCard(
        Modifier.fillMaxWidth().graphicsLayer { scaleX = pulse.value; scaleY = pulse.value },
        onClick = onOpen,
        onLongClick = onLongClick,
        paint = look.paint,
        lift = look.background,
        padding = PaddingValues(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        shapeRadius = 18.dp,
        scene = com.adhamelgendy.nixura.presentation.components.themeanim.rememberWorkoutLogScene(habit.theme, habit.todayCount, habit.totalTimesDone),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(habit.name.forDisplay(), style = NixType.BodyStrong, color = look.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(goodProgressText(habit, s), style = NixType.Small, color = look.contentMuted, maxLines = 1)
            }
            Spacer(Modifier.width(10.dp))
            // Water: "+1 cup" / "+250 ml" (one serving).
            if (water != null) WaterAddButton(water, look, onPlus, height = 40.dp) else GoodHabitButton(
                habit.fillStyle, look,
                if (habit.doneToday) NixIcon.Tick else NixIcon.Plus,
                onPlus,
                size = 40.dp,
                tint = if (habit.doneToday) look.background else Nix.colors.onAccent,
                background = if (habit.doneToday) look.content else Nix.colors.accent,
                haptic = true,
            )
        }
    }
}

/** Quit habits shown on Home as short rows; the Quit tab has them all as full cards. */
private const val MAX_QUIT_ROWS = 3

/**
 * A Home section: its label close to its own content ([gap]), apart from the next section. A label with a See-all
 * link is 48dp tall for the touch target; up to 12dp of that is trimmed from the top and bottom of the layout (the
 * link is still drawn and tapped at full size, it only overlaps the free space), so the label sits as close to its
 * cards as one without a link.
 */
@Composable
private fun HomeSection(label: @Composable () -> Unit, gap: androidx.compose.ui.unit.Dp = 4.dp, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
        Box(
            Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val trim = ((placeable.height - 24.dp.roundToPx()) / 2).coerceIn(0, 12.dp.roundToPx())
                layout(placeable.width, placeable.height - 2 * trim) { placeable.place(0, -trim) }
            },
        ) { label() }
        content()
    }
}
