@file:OptIn(ExperimentalLayoutApi::class)

package com.adhamelgendy.nixura.presentation.screen

import com.adhamelgendy.nixura.presentation.util.forDisplay
import com.adhamelgendy.nixura.presentation.theme.ProvideNixColors
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.calculator.WeekDays
import com.adhamelgendy.nixura.domain.calculator.WeeklyGoalCalculator
import com.adhamelgendy.nixura.domain.time.CivilCalendar
import com.adhamelgendy.nixura.presentation.components.NixSwitch
import com.adhamelgendy.nixura.domain.theme.HabitTheme
import com.adhamelgendy.nixura.domain.theme.WaterUnit
import com.adhamelgendy.nixura.presentation.appearance.HabitThemes
import com.adhamelgendy.nixura.presentation.components.themeanim.HabitThemeBackdrop
import com.adhamelgendy.nixura.presentation.goodhabits.form.WaterGoalForm
import com.adhamelgendy.nixura.presentation.goodhabits.form.WaterGoalFields
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import kotlinx.coroutines.delay
import com.adhamelgendy.nixura.domain.recognition.HabitNameHandoff
import com.adhamelgendy.nixura.domain.recognition.HabitPolarity
import com.adhamelgendy.nixura.domain.recognition.HabitRecognizer
import com.adhamelgendy.nixura.domain.recognition.PrayerHabitDetector
import com.adhamelgendy.nixura.presentation.components.PrayerGoldWash
import com.adhamelgendy.nixura.presentation.components.PrayerWordTransformation
import com.adhamelgendy.nixura.presentation.theme.PrayerPalette
import com.adhamelgendy.nixura.presentation.components.ConfirmDialog
import com.adhamelgendy.nixura.presentation.components.ErrorBanner
import com.adhamelgendy.nixura.presentation.components.NixButtonStyle
import com.adhamelgendy.nixura.presentation.components.sky.frostRim
import com.adhamelgendy.nixura.presentation.theme.withWaterSelections
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.PrayerGoldButton
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixChip
import com.adhamelgendy.nixura.presentation.components.NixTextField
import com.adhamelgendy.nixura.presentation.components.SectionLabel
import com.adhamelgendy.nixura.presentation.components.Stepper
import com.adhamelgendy.nixura.presentation.components.SubScreen
import com.adhamelgendy.nixura.presentation.goodhabits.GoodHabitsViewModel
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GoodHabitFormScreen(editId: Long?, navigator: Navigator) {
    val vm: GoodHabitsViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val recognizer = koinInject<HabitRecognizer>()
    val handoff = koinInject<HabitNameHandoff>()
    val s = LocalStrings.current
    val c = Nix.colors
    val editing = editId != null

    var name by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf(1) }
    var weekly by rememberSaveable { mutableStateOf(false) }
    var daysPerWeek by rememberSaveable { mutableStateOf(DEFAULT_DAYS_PER_WEEK) }
    var loadedEdit by rememberSaveable { mutableStateOf(false) }
    var remindersOn by rememberSaveable { mutableStateOf(true) }
    // Weekly "Advanced": the user picks the weekdays (off = the app spreads them). Bits as in WeekDays, Saturday first.
    var pickDays by rememberSaveable { mutableStateOf(false) }
    var pickedDays by rememberSaveable { mutableStateOf(0) }
    val nameFocus = remember { FocusRequester() }

    // The theme the name would get if saved now (debounced, detected off the main thread by the view model). It picks
    // the background animation and shows the water goal section; the screen never matches names itself.
    var previewKey by rememberSaveable { mutableStateOf(HabitTheme.DEFAULT.storageKey) }
    val previewed = HabitTheme.fromStorageKey(previewKey) ?: HabitTheme.DEFAULT
    LaunchedEffect(name) {
        if (name.isBlank()) {
            previewKey = HabitTheme.DEFAULT.storageKey
        } else {
            delay(THEME_PREVIEW_DEBOUNCE_MS)
            previewKey = vm.previewTheme(name).storageKey
        }
    }

    // Water goal, always in ml (see WaterGoalForm). Kept as plain values so it survives rotation.
    var waterGoalMl by rememberSaveable { mutableStateOf(WaterGoalForm().goalMl) }
    var waterServingMl by rememberSaveable { mutableStateOf(WaterGoalForm().servingMl) }
    var waterUnitKey by rememberSaveable { mutableStateOf(WaterGoalForm().unit.storageKey) }
    var savedServingMl by rememberSaveable { mutableStateOf<Int?>(null) }
    var editFillLevel by rememberSaveable { mutableStateOf(1f) }
    val waterForm = WaterGoalForm(waterGoalMl, waterServingMl, WaterUnit.fromStorageKey(waterUnitKey) ?: WaterUnit.CUPS)
    val setWaterForm: (WaterGoalForm) -> Unit = {
        waterGoalMl = it.goalMl
        waterServingMl = it.servingMl
        waterUnitKey = it.unit.storageKey
    }
    // A daily water habit: the goal section replaces the "daily target" stepper.
    val water = previewed == HabitTheme.WATER && !weekly

    // A prayer habit ("pray", "Salah", "صلاة"...): five a day, and the whole page turns gold from the word down.
    val prayer = remember(name) { PrayerHabitDetector.isPrayer(name) }
    var prayerApplied by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(prayer) {
        if (prayer && !prayerApplied && !editing) {
            target = PrayerHabitDetector.DAILY_PRAYERS
            weekly = false
        }
        prayerApplied = prayer
    }

    // A name carried over from the Quit form ("Add it to Build instead").
    LaunchedEffect(Unit) {
        if (!editing) handoff.take()?.let { name = it }
    }

    LaunchedEffect(editId, state.habits) {
        if (editId != null && !loadedEdit) {
            state.habits.firstOrNull { it.id == editId }?.let {
                name = it.name
                target = it.dailyTarget
                weekly = it.isWeekly
                it.weeklyTarget?.let { days -> daysPerWeek = days }
                it.weeklyDays?.let { mask ->
                    pickDays = true
                    pickedDays = mask
                }
                previewKey = it.theme.storageKey
                it.water?.let { goal ->
                    setWaterForm(WaterGoalForm.from(goal))
                    savedServingMl = goal.servingMl
                    // The page fills as far as today's progress (a little water even at zero, so the theme shows).
                    editFillLevel = 0.15f + 0.85f * goal.progress(it.todayCount)
                }
                loadedEdit = true
            }
        }
    }

    // Unsaved changes: Back (system or arrow) asks before throwing them away; Save and "Open" leave without asking.
    val snapshot = listOf(name, target, weekly, daysPerWeek, pickDays, pickedDays, waterGoalMl, waterServingMl, waterUnitKey, remindersOn).joinToString("|")
    var initialSnapshot by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(loadedEdit) { if (initialSnapshot == null && (!editing || loadedEdit)) initialSnapshot = snapshot }
    val dirty = initialSnapshot != null && snapshot != initialSnapshot
    var askDiscard by remember { mutableStateOf(false) }
    val leave: () -> Unit = { if (dirty) askDiscard = true else navigator.back() }
    val latestLeave by rememberUpdatedState(leave)
    DisposableEffect(navigator) {
        val guard: () -> Unit = { latestLeave() }
        navigator.setBackGuard(guard)
        onDispose { navigator.clearBackGuard(guard) }
    }
    if (askDiscard) {
        ConfirmDialog(
            title = s.formDiscardTitle,
            message = s.formDiscardBody,
            confirmText = s.formDiscardConfirm,
            cancelText = s.formKeepEditing,
            onConfirm = { askDiscard = false; navigator.back() },
            onDismiss = { askDiscard = false },
            danger = true,
        )
    }
    // "Add a second card" on the duplicate strip hides it for that name; the form never blocks a duplicate.
    var duplicateOkFor by rememberSaveable { mutableStateOf("") }

    val reducedMotion = rememberReducedMotion()
    val base = Nix.colors
    val visual = HabitThemes.visualFor(previewed, base)
    Box(Modifier.fillMaxSize()) {
    PrayerGoldWash(prayer)
    // The theme's animation sits behind the whole form; it only watches taps, so every field and button works as before.
    HabitThemeBackdrop(
        kind = visual.animation,
        accent = visual.accent,
        colors = base,
        modifier = Modifier.fillMaxSize(),
        fillLevel = if (editing) editFillLevel else 1f,
    ) {
    // In the prayer look, selections (chips, "Every day", the stepper, the cursor) are gold like the gold button,
    // instead of the app's rose: one world on the page. The water look does the same in deep water blue.
    val pageColors = when {
        prayer -> base.copy(accent = PrayerPalette.Gold, onAccent = PrayerPalette.Night)
        previewed == HabitTheme.WATER -> base.withWaterSelections()
        else -> base
    }
    ProvideNixColors(pageColors) {
    SubScreen(title = if (editing) s.editHabit else s.newGoodHabit, onBack = { navigator.userBack() }) {
        state.errorMessage?.let { ErrorBanner(it, vm::onDismissError) }
        com.adhamelgendy.nixura.presentation.guide.FirstTimeTip(com.adhamelgendy.nixura.presentation.guide.FormTip.GOOD, s.formTipGood, show = !editing)

        NixTextField(
            value = name,
            onValueChange = { name = it },
            label = s.goodHabitNameLabel,
            placeholder = s.goodNamePlaceholder,
            maxLength = 80,
            focusRequester = nameFocus,
            visualTransformation = if (prayer) PrayerWordTransformation(PrayerPalette.Gold) else VisualTransformation.None,
        )
        if (prayer) Text(s.prayerHint, style = NixType.Small, color = PrayerPalette.GoldLight)
        // Same name (or a second prayer habit): say so, the user may have meant the one they already have.
        val existing = if (editing) null else state.habits.firstOrNull { it.isSameHabitAs(name) }
        val typedKey = name.trim().lowercase()
        if (existing != null && duplicateOkFor != typedKey) {
            DuplicateStrip(
                name = existing.name.forDisplay(),
                onOpen = {
                    navigator.back()
                    navigator.push(Route.GoodHabitDetail(existing.id))
                },
                onAddSecond = { duplicateOkFor = typedKey },
            )
        }

        if (!editing && name.isNotBlank()) {
            val recognition = remember(name) { recognizer.recognize(name) }
            RecognitionHints(
                recognition = recognition,
                formPolarity = HabitPolarity.GOOD,
                switchBanner = s.looksBadBanner,
                switchLabel = s.moveToQuit,
                onSwitch = {
                    handoff.put(name)
                    navigator.back()
                    navigator.push(Route.BadHabitForm())
                },
                onApplyCorrection = { name = it },
            )
        }

        // Quick picks fold away once a name is typed (a picked one fills the name, so they fold too).
        AnimatedVisibility(
            visible = !editing && name.isBlank(),
            enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
            exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(s.quickPicks, color = if (prayer) PrayerPalette.GoldLight else c.textMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Picks the user already tracks are left out.
                    s.goodSuggestions.filter { (label, _) -> state.habits.none { it.isSameHabitAs(label) } }.forEach { (label, suggestedTarget) ->
                        NixChip(label, selected = false, onClick = { name = label; target = suggestedTarget; weekly = false })
                    }
                }
            }
        }

        NixCard(Modifier.fillMaxWidth()) {
            Text(s.habitFrequency, style = NixType.BodyStrong, color = c.textPrimary)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NixChip(s.frequencyDaily, selected = !weekly, onClick = { weekly = false })
                NixChip(s.frequencyWeekly, selected = weekly, onClick = { weekly = true })
            }
            // A daily water habit: the water goal takes the "Daily target" row's place.
            AnimatedVisibility(
                visible = water,
                enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
                exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut(),
            ) {
                Column {
                    Spacer(Modifier.height(16.dp))
                    WaterGoalFields(
                        form = waterForm,
                        onChange = setWaterForm,
                        cupSizeChanged = editing && savedServingMl != null && savedServingMl != waterServingMl,
                    )
                }
            }
            if (!water) {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                    Text(if (weekly) s.weeklyTarget else s.dailyTarget, style = NixType.BodyStrong, color = c.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(if (weekly) s.weeklyTargetHint else s.dailyTargetHint, style = NixType.Small, color = c.textMuted)
                }
                if (weekly && pickDays) {
                    // Picked days set the target: shown, not editable, so the two never disagree.
                    Text(
                        WeekDays.count(pickedDays).toString(),
                        style = NixType.Heading,
                        color = c.textPrimary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        // The stepper's width (two 40 dp buttons around a 72 dp value), so the row keeps its shape.
                        modifier = Modifier.width(152.dp),
                    )
                } else if (weekly) {
                    Stepper(daysPerWeek, { daysPerWeek = it }, min = 1, max = WeeklyGoalCalculator.MAX_DAYS_PER_WEEK)
                } else {
                    Stepper(target, { target = it }, min = 1, max = 99)
                }
            }
            if (weekly) {
                WeeklyDaysPicker(
                    on = pickDays,
                    picked = pickedDays,
                    onToggle = { on ->
                        pickDays = on
                        // Start from the days the app would spread, so turning it on changes nothing by itself.
                        if (on && pickedDays == 0) pickedDays = spreadDays(daysPerWeek)
                    },
                    onPick = { mask ->
                        pickedDays = mask
                        if (WeekDays.count(mask) > 0) daysPerWeek = WeekDays.count(mask)
                    },
                )
            }
            }
        }

        // Every new habit gets reminders by default; one line to turn them off right here.
        val remindable = !editing
        if (remindable) {
            com.adhamelgendy.nixura.presentation.goodhabits.reminders.ReminderFormCard(
                prayer = !weekly && !water && prayer && target == PrayerHabitDetector.DAILY_PRAYERS,
                water = !weekly && water,
                on = remindersOn,
                onChange = { remindersOn = it },
            )
        }

        val daysValid = !(weekly && pickDays && pickedDays == 0)
        val save = {
            val weeklyDays = if (weekly && pickDays) pickedDays else null
            val weeklyTarget = if (weekly) weeklyDays?.let(WeekDays::count) ?: daysPerWeek else null
            // Every save of a water habit carries its goal (null would reset a custom cup size).
            val goal = if (water) waterForm.toGoal() else null
            val dailyTarget = goal?.servingsPerDay ?: target
            if (editId != null) vm.onUpdate(editId, name, dailyTarget, null, weeklyTarget, water = goal, weeklyDays = weeklyDays) { navigator.back() }
            else vm.onCreate(name, dailyTarget, null, weeklyTarget, water = goal, remindersOn = remindersOn.takeIf { remindable }, weeklyDays = weeklyDays) { navigator.back() }
        }
        if (prayer) {
            PrayerGoldButton(
                text = if (editing) s.saveChanges else s.addHabit,
                onClick = save,
                enabled = name.isNotBlank() && daysValid,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            NixButton(
                text = if (editing) s.saveChanges else s.addHabit,
                onClick = save,
                enabled = name.isNotBlank() && daysValid,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        // The space under the form is where a theme figure may stand (the workout man).
        com.adhamelgendy.nixura.presentation.components.themeanim.ThemeFreeSpaceMarker()
        if (name.isBlank()) {
            Text(
                s.giveNameFirst,
                style = NixType.Small,
                color = c.textMuted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    }
    }
    }
}

/**
 * "You already track X" on a frosted strip, so it reads over the water and prayer backdrops. Open goes to that habit;
 * "Add a second card" hides the strip. Saving is never blocked.
 */
@Composable
private fun DuplicateStrip(name: String, onOpen: () -> Unit, onAddSecond: () -> Unit) {
    val s = LocalStrings.current
    val c = Nix.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.surface.copy(alpha = DUPLICATE_STRIP_ALPHA))
            .frostRim(shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(s.alreadyTracking(name), style = NixType.BodyStrong, color = c.textPrimary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                s.openExistingHabit(name),
                // Underlined in the page's ink: the selection colour (deep water blue, say) is too dim on the strip.
                style = NixType.SmallStrong.copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
                color = c.textPrimary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClick = onOpen).padding(vertical = 10.dp),
            )
            Spacer(Modifier.width(10.dp))
            NixButton(s.addSecondCard, onAddSecond, style = NixButtonStyle.Secondary)
        }
    }
}

/**
 * The weekly "Advanced" row: one quiet line with a switch while off; on, the seven weekday chips in the app's week order
 * (Saturday to Friday; the row runs right to left in Arabic). At least one day must stay picked to save.
 */
@Composable
private fun WeeklyDaysPicker(on: Boolean, picked: Int, onToggle: (Boolean) -> Unit, onPick: (Int) -> Unit) {
    val s = LocalStrings.current
    val c = Nix.colors
    Spacer(Modifier.height(14.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(s.weeklyPickDays, style = NixType.Body, color = c.textSecondary, modifier = Modifier.weight(1f))
        NixSwitch(on, onToggle)
    }
    if (!on) return
    Text(s.weeklyPickDaysOnHint, style = NixType.Small, color = c.textMuted)
    Spacer(Modifier.height(10.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (position in 0 until WeeklyGoalCalculator.DAYS_IN_WEEK) {
            // Position 0 is Saturday (the week's first day); weekdayShort is Monday first.
            val iso = (CivilCalendar.WEEK_START_ISO_DAY - 1 + position) % 7 + 1
            NixChip(
                s.weekdayShort[iso - 1],
                selected = WeekDays.has(picked, position),
                onClick = { onPick(WeekDays.toggle(picked, position)) },
            )
        }
    }
    if (picked == 0) {
        Spacer(Modifier.height(6.dp))
        Text(s.weeklyPickAtLeastOne, style = NixType.Small, color = c.textMuted)
    }
}

/** The weekdays the automatic schedule starts a full week with for [days] a week (3 → Sat, Mon, Wed). */
private fun spreadDays(days: Int): Int {
    val n = days.coerceIn(1, WeeklyGoalCalculator.DAYS_IN_WEEK)
    return (0 until n).fold(0) { mask, k -> mask or (1 shl (k * WeeklyGoalCalculator.DAYS_IN_WEEK / n)) }
}

private const val DEFAULT_DAYS_PER_WEEK = 3
private const val DUPLICATE_STRIP_ALPHA = 0.78f
private const val THEME_PREVIEW_DEBOUNCE_MS = 400L

/** True when [typed] names this habit: the same words ignoring case and spaces, or both are prayer habits. */
private fun com.adhamelgendy.nixura.presentation.goodhabits.GoodHabitUi.isSameHabitAs(typed: String): Boolean {
    val a = name.trim().lowercase()
    val b = typed.trim().lowercase()
    if (b.isEmpty()) return false
    return a == b || (PrayerHabitDetector.isPrayer(name) && PrayerHabitDetector.isPrayer(typed))
}
