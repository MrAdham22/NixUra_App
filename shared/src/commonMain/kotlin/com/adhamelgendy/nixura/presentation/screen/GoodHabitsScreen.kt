package com.adhamelgendy.nixura.presentation.screen

import androidx.compose.foundation.layout.Box
import com.adhamelgendy.nixura.presentation.components.GlowIconButton
import com.adhamelgendy.nixura.presentation.deletion.SheetAction
import com.adhamelgendy.nixura.domain.widget.WidgetKind
import com.adhamelgendy.nixura.presentation.components.rememberAddToHomeAction
import com.adhamelgendy.nixura.domain.usecase.DeletableItem
import com.adhamelgendy.nixura.presentation.deletion.rememberDeleteFlow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.adhamelgendy.nixura.presentation.guide.GuideTarget
import com.adhamelgendy.nixura.presentation.guide.guideTarget
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.presentation.components.EmptyState
import com.adhamelgendy.nixura.presentation.components.ErrorBanner
import com.adhamelgendy.nixura.presentation.components.GoodHabitCard
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconButton
import com.adhamelgendy.nixura.presentation.components.NixProgressBar
import com.adhamelgendy.nixura.presentation.components.ScreenHeader
import com.adhamelgendy.nixura.presentation.components.TabScreen
import com.adhamelgendy.nixura.presentation.goodhabits.GoodHabitsViewModel
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GoodHabitsScreen(navigator: Navigator) {
    val vm: GoodHabitsViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    val c = Nix.colors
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

    TabScreen {
        ScreenHeader(
            eyebrow = s.goodEyebrow,
            title = s.goodTitle,
            subtitle = s.goodSubtitle,
            trailing = {
                GlowIconButton(
                    NixIcon.Plus,
                    { navigator.push(Route.GoodHabitForm()) },
                    label = s.goodAdd,
                )
            },
        )
        state.errorMessage?.let { ErrorBanner(it, vm::onDismissError) }

        if (!state.isLoading && state.habits.isEmpty()) {
            EmptyState(
                icon = NixIcon.CircleCheck,
                title = s.goodEmptyTitle,
                body = s.goodEmptyBody,
                actionText = s.goodAdd,
                onAction = { navigator.push(Route.GoodHabitForm()) },
            )
        } else if (state.habits.isNotEmpty()) {
            // Only what today asks for: a weekly habit on a rest day (or with its goal met) is not part of today.
            val today = state.habits.filter { it.countsToday }
            val done = today.count { it.settledToday }
            NixCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.todayLabel.uppercase(), style = NixType.Eyebrow, color = c.textMuted, modifier = Modifier.weight(1f))
                    Text(
                        if (today.isEmpty()) s.weeklyNothingDueToday else s.habitsDoneToday(done, today.size),
                        style = NixType.SmallStrong,
                        color = c.textSecondary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                // Partial progress counts too: a prayer card at 4 of 5 fills most of its share of the bar.
                val progress = if (today.isEmpty()) 1.0 else today.sumOf { h ->
                    if (h.settledToday) 1.0 else (h.progressCount.toDouble() / h.progressTarget.coerceAtLeast(1)).coerceIn(0.0, 1.0)
                } / today.size
                NixProgressBar(progress.toFloat(), color = c.positive)
            }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                state.habits.forEachIndexed { index, habit ->
                    Box(if (index == 0) Modifier.guideTarget(GuideTarget.GoodCard) else Modifier) {
                        GoodHabitCard(
                            habit = habit,
                            todayIndex = state.todayIndex,
                            onClick = { navigator.push(Route.GoodHabitDetail(habit.id)) },
                            onPlus = { vm.onChangeToday(habit.id, +1) },
                            onMinus = { vm.onChangeToday(habit.id, -1) },
                            onLongClick = { deleteFlow.open(DeletableItem.GoodHabit(habit.id), habit.name, goodHabitSheetActions(habit.id)) },
                        )
                    }
                }
            }
        }
    }
}
