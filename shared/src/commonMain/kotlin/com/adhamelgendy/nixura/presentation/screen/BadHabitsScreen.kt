package com.adhamelgendy.nixura.presentation.screen

import androidx.compose.foundation.layout.Box
import com.adhamelgendy.nixura.presentation.components.FitText
import com.adhamelgendy.nixura.presentation.components.GlowIconButton
import com.adhamelgendy.nixura.presentation.util.forDisplay
import com.adhamelgendy.nixura.domain.usecase.DeletableItem
import com.adhamelgendy.nixura.presentation.deletion.rememberDeleteFlow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.adhamelgendy.nixura.presentation.components.InfoSheet
import com.adhamelgendy.nixura.presentation.guide.GuideTarget
import com.adhamelgendy.nixura.presentation.guide.guideTarget
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.presentation.components.BadHabitCard
import com.adhamelgendy.nixura.presentation.components.EmptyState
import com.adhamelgendy.nixura.presentation.components.ErrorBanner
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.ScreenHeader
import com.adhamelgendy.nixura.presentation.components.TabScreen
import com.adhamelgendy.nixura.presentation.habits.HabitsViewModel
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.domain.money.Currencies
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.ReorderableColumn
import com.adhamelgendy.nixura.presentation.components.SkeletonCircle
import com.adhamelgendy.nixura.presentation.components.SkeletonLine
import com.adhamelgendy.nixura.presentation.components.SkeletonTextHeight
import com.adhamelgendy.nixura.presentation.habits.QuitListSummary
import com.adhamelgendy.nixura.presentation.strings.Strings
import kotlin.time.Duration
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BadHabitsScreen(navigator: Navigator) {
    val vm: HabitsViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    val c = Nix.colors
    var summaryInfo by remember { mutableStateOf(false) }
    val deleteFlow = rememberDeleteFlow()
    val quitActions = rememberQuitCardActions(navigator, deleteFlow)

    TabScreen {
        ScreenHeader(
            eyebrow = s.badEyebrow,
            title = s.badTitle,
            subtitle = s.badSubtitle,
            trailing = {
                GlowIconButton(
                    NixIcon.Plus,
                    { navigator.push(Route.BadHabitForm()) },
                )
            },
        )
        state.errorMessage?.let { ErrorBanner(it, vm::onDismissError) }

        val showSkeleton = rememberShowSkeleton(state.isLoading && state.habits.isEmpty())
        if (!state.isLoading && state.habits.isEmpty()) {
            EmptyState(
                icon = NixIcon.Shield,
                title = s.badEmptyTitle,
                body = s.badEmptyBody,
                actionText = s.badAdd,
                onAction = { navigator.push(Route.BadHabitForm()) },
            )
        } else if (state.habits.isNotEmpty()) {
            val summary = QuitListSummary.of(state.habits)
            // What only the list knows (all clear time, the record) and the money in the cards' exact format.
            // Two rows so nothing is cut on a 360dp phone: the all-habits total on top, then money and the record as
            // two equal small stats. Values shrink to fit (FitText) rather than being clipped.
            NixCard(onClick = { summaryInfo = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.summaryClearTotal.uppercase(), style = NixType.Eyebrow, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        FitText(summary.totalClear.compactText(s), NixType.counter(28), c.textPrimary, minSize = 18.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    NixIconView(NixIcon.Chevron, c.textMuted, size = 20.dp)
                }
                Spacer(Modifier.height(12.dp))
                Row {
                    Column(Modifier.weight(1f)) {
                        if (summary.savedMinor != null && summary.currency != null) {
                            Text(s.statSaved.uppercase(), style = NixType.Eyebrow, color = c.textMuted, maxLines = 1)
                            Spacer(Modifier.height(2.dp))
                            FitText(Currencies.format(summary.savedMinor, summary.currency), NixType.counter(17), c.textPrimary)
                        } else {
                            Text(s.statHabitsQuitting.uppercase(), style = NixType.Eyebrow, color = c.textMuted, maxLines = 1)
                            Spacer(Modifier.height(2.dp))
                            FitText(state.habits.size.toString(), NixType.counter(17), c.textPrimary)
                        }
                    }
                    summary.longest?.let { longest ->
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.summaryLongestLabel.uppercase(), style = NixType.Eyebrow, color = c.textMuted, maxLines = 1)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${longest.name.forDisplay()} · ${s.durationWords(longest.activeElapsed)}",
                                style = NixType.BodyStrong,
                                color = c.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            // Long-press a card and drag it to change the order (saved in habits.sort_order); ⋯ still opens the options.
            ReorderableColumn(
                items = state.habits,
                keyOf = { it.habitId },
                onReorder = { ordered -> vm.onReorder(ordered.map { it.habitId }) },
            ) { habit, index, startDrag, _ ->
                // The first card carries the first-visit tip about quit cards.
                Box(if (index == 0) Modifier.guideTarget(GuideTarget.QuitCard) else Modifier) {
                    BadHabitCard(
                        habit,
                        onClick = { navigator.push(Route.BadHabitDetail(habit.habitId)) },
                        onLongClick = startDrag,
                        onMore = { quitActions.openOptions(habit) },
                        onCraving = { quitActions.craving(habit) },
                    )
                }
            }
        } else if (showSkeleton) {
            QuitListSkeleton()
        }
    }
    if (summaryInfo) {
        val summary = QuitListSummary.of(state.habits)
        InfoSheet(
            s.summaryClearTotal,
            summary.longest?.let { "${summary.totalClear.compactText(s)} · ${s.summaryLongest(it.name.forDisplay(), s.durationWords(it.activeElapsed))}" },
            s.infoNextWin,
            onDismiss = { summaryInfo = false },
        )
    }
}

/** "10d 1h", "5h 12m": the summary's total in the same short form as the time-left labels. */
private fun Duration.compactText(s: Strings): String = toComponents { d, h, m, _, _ -> s.timeLeftShort(d, h.toLong(), m.toLong()) }

/** Shaped like the summary card and two quit cards (26 dp corners), so nothing jumps when the list arrives. */
@Composable
private fun QuitListSkeleton() {
    val s = LocalStrings.current
    val c = Nix.colors
    Column(
        Modifier.fillMaxWidth().semantics { contentDescription = s.homeLoading },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        NixCard(Modifier.fillMaxWidth()) {
            SkeletonLine(0.4f, SkeletonTextHeight)
            Spacer(Modifier.height(8.dp))
            SkeletonLine(0.3f, 28.dp)
        }
        repeat(2) {
            val shape = RoundedCornerShape(26.dp)
            Column(
                Modifier.fillMaxWidth().background(c.surface, shape).border(1.dp, c.border, shape).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkeletonCircle(40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SkeletonLine(0.5f, 14.dp)
                        SkeletonLine(0.7f, SkeletonTextHeight)
                    }
                }
                SkeletonLine(0.8f, 48.dp)
            }
        }
    }
}
