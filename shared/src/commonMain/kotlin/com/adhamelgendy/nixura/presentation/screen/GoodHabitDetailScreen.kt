package com.adhamelgendy.nixura.presentation.screen

import com.adhamelgendy.nixura.presentation.guide.GuideTarget
import com.adhamelgendy.nixura.presentation.guide.guideTarget
import com.adhamelgendy.nixura.presentation.guide.MarkGettingStarted
import com.adhamelgendy.nixura.domain.guide.GettingStartedStep
import com.adhamelgendy.nixura.presentation.util.forDisplay
import com.adhamelgendy.nixura.domain.recognition.GoodHabitFillStyle
import com.adhamelgendy.nixura.domain.recognition.PrayerHabitDetector
import com.adhamelgendy.nixura.presentation.components.GoodHabitButton
import com.adhamelgendy.nixura.presentation.components.PrayerBeads
import com.adhamelgendy.nixura.presentation.components.MAX_PRAYER_BEADS
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.adhamelgendy.nixura.presentation.components.rememberCompletionPulse
import com.adhamelgendy.nixura.presentation.components.rememberGoodFill
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.time.CivilCalendar
import com.adhamelgendy.nixura.domain.usecase.DeletableItem
import com.adhamelgendy.nixura.presentation.deletion.rememberDeleteFlow
import com.adhamelgendy.nixura.presentation.components.ErrorBanner
import com.adhamelgendy.nixura.presentation.components.MonthCalendar
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconButton
import com.adhamelgendy.nixura.presentation.components.NixProgressBar
import com.adhamelgendy.nixura.presentation.components.SectionLabel
import com.adhamelgendy.nixura.presentation.components.SubScreen
import com.adhamelgendy.nixura.presentation.goodhabits.GoodHabitsViewModel
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.util.formatDate
import org.koin.compose.viewmodel.koinViewModel
import com.adhamelgendy.nixura.presentation.appearance.HabitThemes
import com.adhamelgendy.nixura.presentation.goodhabits.water.WaterAddButton
import com.adhamelgendy.nixura.presentation.goodhabits.water.WaterProgress
import com.adhamelgendy.nixura.presentation.goodhabits.water.dayProgress
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.adhamelgendy.nixura.domain.widget.WidgetKind
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.pressable
import com.adhamelgendy.nixura.presentation.components.rememberAddToHomeAction
import com.adhamelgendy.nixura.presentation.deletion.SheetAction
import com.adhamelgendy.nixura.presentation.goodhabits.reminders.rememberHabitReminders
import com.adhamelgendy.nixura.presentation.today.rememberTodaySheetAction

@Composable
fun GoodHabitDetailScreen(habitId: Long, navigator: Navigator) {
    MarkGettingStarted(GettingStartedStep.TIMELINE)
    val vm: GoodHabitsViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    val c = Nix.colors
    val habit = state.habits.firstOrNull { it.id == habitId }
    val deleteFlow = rememberDeleteFlow(onDeleted = { navigator.back() })
    val reminders = rememberHabitReminders()
    val todayRows = rememberTodaySheetAction()
    val addToHome = rememberAddToHomeAction()

    val todayCivil = CivilCalendar.civilFromDayIndex(state.todayIndex)
    // months since year 0, so it survives rotation as a single Int
    var monthIndex by rememberSaveable { mutableStateOf(todayCivil.year * 12 + todayCivil.month - 1) }
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val shownYear = monthIndex.floorDiv(12)
    val shownMonth = monthIndex.mod(12) + 1
    val currentMonthIndex = todayCivil.year * 12 + todayCivil.month - 1

    SubScreen(
        title = habit?.name?.forDisplay() ?: "",
        onBack = { navigator.back() },
        actions = {
            if (habit != null) {
                NixIconButton(NixIcon.Pencil, { navigator.push(Route.GoodHabitForm(habitId)) }, size = 40.dp)
                Spacer(Modifier.width(8.dp))
                // The card's long-press sheet (Edit, Reminders, Today, Add to Home screen, Delete), so both detail screens share one header.
                NixIconButton(NixIcon.More, {
                    deleteFlow.open(
                        DeletableItem.GoodHabit(habit.id),
                        habit.name,
                        listOf(SheetAction(s.editHabit, NixIcon.Pencil) { navigator.push(Route.GoodHabitForm(habit.id)) }) + listOfNotNull(
                            reminders.sheetAction(habit.id),
                            todayRows?.sheetAction(habit.id),
                            addToHome?.let { pin -> SheetAction(s.widgetAddToHome, NixIcon.Home) { pin(WidgetKind.GOOD_QUICK_LOG, habit.id) } },
                        ),
                    )
                }, size = 40.dp)
            }
        },
    ) {
        state.errorMessage?.let { ErrorBanner(it, vm::onDismissError) }
        if (habit == null) {
            if (!state.isLoading) Text(s.habitNotFound, style = NixType.Body, color = c.textSecondary)
            return@SubScreen
        }

        // Today (a weekly habit: this week)
        val weekly = habit.isWeekly
        val look = rememberGoodFill(habit.progressCount, habit.progressTarget, habit.fillStyle)
        val pulse = rememberCompletionPulse(habit.goalReached)
        val water = habit.water
        val accent = HabitThemes.visualFor(habit.theme, c).accent
        NixCard(Modifier.graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }, paint = look.paint) {
            Text((if (weekly) s.thisWeekLabel else s.todayLabel).uppercase(), style = NixType.Eyebrow, color = look.contentMuted)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    if (water != null) {
                        // "1.2 / 2 L" or "5 / 8 cups": the goal's own unit.
                        Text(WaterProgress.text(water, habit.todayCount, s), style = NixType.counter(32), color = look.content, maxLines = 1)
                        Text(WaterProgress.leftText(water, habit.todayCount, s) ?: s.goalReached, style = NixType.Small, color = look.contentMuted)
                    } else {
                        Text("${habit.progressCount} / ${habit.progressTarget}", style = NixType.counter(40), color = look.content)
                        val left = habit.progressTarget - habit.progressCount
                        val note = when {
                            weekly && habit.weekGoalMet -> s.weekGoalReached
                            weekly -> s.daysToGoThisWeek(left)
                            habit.doneToday -> s.goalReached
                            else -> s.timesToGo(left)
                        }
                        Text(note, style = NixType.Small, color = look.contentMuted)
                        // The same calm line as the card ("Rest day · next one Thursday"); the goal line above already says a met week.
                        if (weekly && !habit.weekGoalMet) {
                            com.adhamelgendy.nixura.presentation.components.weeklyStatusText(habit, state.todayIndex, s)?.let {
                                Text(it, style = NixType.Small, color = look.contentMuted)
                            }
                        }
                    }
                }
                GoodHabitButton(habit.fillStyle, look, NixIcon.Minus, { vm.onChangeToday(habit.id, -1) }, size = 46.dp, tint = look.content, background = look.content.copy(alpha = 0.10f), secondary = true)
                Spacer(Modifier.width(10.dp))
                if (water != null) WaterAddButton(water, look, { vm.onChangeToday(habit.id, +1) }, height = 52.dp) else GoodHabitButton(
                    habit.fillStyle, look,
                    if (weekly && habit.doneToday) NixIcon.Tick else NixIcon.Plus, { vm.onChangeToday(habit.id, +1) }, size = 52.dp,
                    tint = if (habit.doneToday) look.background else c.onAccent,
                    background = if (habit.doneToday) look.content else c.accent,
                    haptic = true,
                )
            }
            if (habit.fillStyle == GoodHabitFillStyle.PRAYER && !weekly && habit.dailyTarget in 2..MAX_PRAYER_BEADS) {
                Spacer(Modifier.height(14.dp))
                PrayerBeads(habit.todayCount, habit.dailyTarget, look, if (habit.dailyTarget == PrayerHabitDetector.DAILY_PRAYERS) s.prayerNames else emptyList())
            }
        }

        // When it reminds you; tap to change it.
        reminders.rowText(habit.id)?.let { text ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(14.dp))
                    .pressable(pressedScale = 0.98f) { reminders.openFor(habit.id) }.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NixIconView(NixIcon.Bell, tint = c.textMuted, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(text, style = NixType.Small, color = c.textSecondary, modifier = Modifier.weight(1f))
                NixIconView(NixIcon.Chevron, tint = c.textMuted, modifier = Modifier.size(16.dp))
            }
        }

        // Stats. Days completed reads "x of y" (y = days so far, today only once it is done) so it explains itself.
        val ageDays = (state.todayIndex - habit.createdDayIndex + 1).toInt()
        if (weekly) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(s.statCurrentStreak, s.weeksCount(habit.currentStreak), Modifier.weight(1f), info = s.infoCurrentStreakWeekly)
                StatTile(s.statBestStreak, s.weeksCount(habit.bestStreak), Modifier.weight(1f), info = s.infoBestStreakWeekly)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(s.statDaysDone, habit.totalTimesDone.toString(), Modifier.weight(1f), info = s.infoDaysDoneWeekly)
                StatTile(s.statWeeksCompleted, habit.daysCompleted.toString(), Modifier.weight(1f), info = s.infoWeeksCompleted)
            }
        } else {
            val daysSoFar = ageDays - 1 + if (habit.doneToday) 1 else 0
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(s.statCurrentStreak, s.daysCount(habit.currentStreak), Modifier.weight(1f), info = s.infoCurrentStreak)
                StatTile(s.statBestStreak, s.daysCount(habit.bestStreak), Modifier.weight(1f), info = s.infoBestStreak)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(s.statTotalTimes, habit.totalTimesDone.toString(), Modifier.weight(1f), info = s.infoTotalTimes)
                StatTile(
                    s.statDaysCompleted,
                    if (daysSoFar > 0) s.statOutOf(habit.daysCompleted, daysSoFar) else habit.daysCompleted.toString(),
                    Modifier.weight(1f), info = s.infoDaysCompleted,
                )
            }
        }
        // Each share only counts the days the habit has existed, so a short window is named for what it is,
        // and the 30-day (4-week) share waits until the habit is that old instead of showing a misleading number.
        val longWindow = if (weekly) 28 else 30
        NixCard {
            Row {
                Text(if (weekly) s.thisWeekLabel else if (ageDays < 7) s.sinceYouStarted else s.last7Days, style = NixType.BodyStrong, color = c.textSecondary, modifier = Modifier.weight(1f))
                Text("${(habit.completion7 * 100).toInt()}%", style = NixType.BodyStrong, color = c.textPrimary)
            }
            Spacer(Modifier.height(8.dp))
            // Same colour as a reached day on this habit's calendar.
            NixProgressBar(habit.completion7, color = accent)
            Spacer(Modifier.height(14.dp))
            Row {
                Text(if (weekly) s.last4Weeks else s.last30Days, style = NixType.BodyStrong, color = c.textSecondary, modifier = Modifier.weight(1f))
                if (ageDays >= longWindow) {
                    Text("${(habit.completion30 * 100).toInt()}%", style = NixType.BodyStrong, color = c.textPrimary)
                } else {
                    Text(s.shareShowsIn(longWindow - ageDays), style = NixType.Small, color = c.textMuted)
                }
            }
            if (ageDays >= longWindow) {
                Spacer(Modifier.height(8.dp))
                NixProgressBar(habit.completion30, color = accent)
            }
        }

        // Calendar
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(s.calendarTitle)
            NixCard(Modifier.guideTarget(GuideTarget.Calendar)) {
                MonthCalendar(
                    year = shownYear,
                    month = shownMonth,
                    countsByDay = habit.countsByDay,
                    progressOf = habit::dayProgress,
                    accent = accent,
                    todayIndex = state.todayIndex,
                    createdDayIndex = habit.createdDayIndex,
                    selectedDay = selectedDay,
                    onSelectDay = { selectedDay = if (selectedDay == it) null else it },
                    onPrevMonth = { monthIndex -= 1 },
                    onNextMonth = { monthIndex += 1 },
                    canGoNext = monthIndex < currentMonthIndex,
                    legendLess = if (water != null) s.calendarLessWater else null,
                    legendMore = if (water != null) s.calendarMoreWater else null,
                )
            }
            val day = selectedDay
            if (day != null) {
                val count = habit.countsByDay[day] ?: 0
                NixCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(formatDate(day, s, includeWeekday = true), style = NixType.BodyStrong, color = c.textPrimary)
                            Text(
                                when {
                                    water != null -> WaterProgress.text(water, count, s)
                                    !weekly -> s.todayProgress(count, habit.dailyTarget)
                                    count > 0 -> s.legendDone
                                    day == state.todayIndex -> s.notDoneYet
                                    else -> s.legendMissed
                                },
                                style = NixType.Small,
                                color = c.textSecondary,
                            )
                        }
                        NixIconButton(NixIcon.Minus, { vm.onSetCount(habit.id, day, count - 1) }, size = 40.dp)
                        Spacer(Modifier.width(8.dp))
                        // A weekly habit's day counts once: done shows a tick instead of a + that would do nothing.
                        NixIconButton(if (weekly && count > 0) NixIcon.Tick else NixIcon.Plus, { vm.onSetCount(habit.id, day, count + 1) }, size = 40.dp)
                    }
                }
                Text(s.editPastHint, style = NixType.Small, color = c.textMuted)
            }
        }
    }
}
