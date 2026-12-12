@file:OptIn(ExperimentalLayoutApi::class)

package com.adhamelgendy.nixura.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.semantics.Role
import com.adhamelgendy.nixura.domain.coach.HabitCategory
import com.adhamelgendy.nixura.domain.time.DayCalculator
import com.adhamelgendy.nixura.presentation.components.ConfirmDialog
import com.adhamelgendy.nixura.presentation.habits.duplicateQuitHabit
import com.adhamelgendy.nixura.presentation.util.forDisplay
import com.adhamelgendy.nixura.presentation.util.formatDateTime
import kotlin.time.Duration.Companion.hours
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.saveable.listSaver
import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.money.CostUnit
import com.adhamelgendy.nixura.domain.money.CountableHabits
import com.adhamelgendy.nixura.domain.money.CountableProfile
import com.adhamelgendy.nixura.domain.money.Currencies
import com.adhamelgendy.nixura.presentation.habits.CostInput
import com.adhamelgendy.nixura.presentation.platform.localeCurrencyCode
import com.adhamelgendy.nixura.domain.coach.CoachEngine
import com.adhamelgendy.nixura.domain.recognition.HabitNameHandoff
import com.adhamelgendy.nixura.domain.recognition.HabitPolarity
import com.adhamelgendy.nixura.domain.recognition.HabitRecognition
import com.adhamelgendy.nixura.domain.recognition.HabitRecognizer
import com.adhamelgendy.nixura.presentation.components.ColorPickerRow
import com.adhamelgendy.nixura.presentation.components.ErrorBanner
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixButtonStyle
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixChip
import com.adhamelgendy.nixura.presentation.components.NixTextField
import com.adhamelgendy.nixura.presentation.components.SectionLabel
import com.adhamelgendy.nixura.presentation.components.ShadePreview
import com.adhamelgendy.nixura.presentation.components.NumberWheel
import com.adhamelgendy.nixura.presentation.components.SubScreen
import com.adhamelgendy.nixura.presentation.habits.HabitsViewModel
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.NixSwitch

private const val HOUR_MILLIS = 3_600_000L

/** Keeps the money answers through rotation and process death. */
private val CostInputSaver = listSaver<CostInput, String>(
    save = { listOf(it.enabled.toString(), it.item, it.unit.name, it.perDay, it.inPacks.toString(), it.perPack, it.price, it.currency) },
    restore = {
        CostInput(
            enabled = it[0].toBoolean(), item = it[1], unit = CostUnit.valueOf(it[2]), perDay = it[3],
            inPacks = it[4].toBoolean(), perPack = it[5], price = it[6], currency = it[7],
        )
    },
)

@Composable
fun BadHabitFormScreen(editId: Long?, navigator: Navigator) {
    val vm: HabitsViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val engine = koinInject<CoachEngine>()
    val recognizer = koinInject<HabitRecognizer>()
    val handoff = koinInject<HabitNameHandoff>()
    val clock = koinInject<Clock>()
    val days = koinInject<DayCalculator>()
    val s = LocalStrings.current
    val c = Nix.colors
    val editing = editId != null

    var name by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableStateOf<Long?>(null) }
    var hideName by rememberSaveable { mutableStateOf(false) }
    var startChoice by rememberSaveable { mutableStateOf(0) }
    var customDays by rememberSaveable { mutableStateOf(0) }
    var customHours by rememberSaveable { mutableStateOf(0) }
    var loadedEdit by rememberSaveable { mutableStateOf(false) }
    val countable = koinInject<CountableHabits>()
    val defaultCurrency = remember { Currencies.defaultFor(localeCurrencyCode()) }
    var cost by rememberSaveable(stateSaver = CostInputSaver) { mutableStateOf(CostInput.from(null, null, defaultCurrency)) }
    var showCostErrors by remember { mutableStateOf(false) }
    // Only habits that are bought and counted get the money questions.
    val profile = remember(name) { name.takeIf { it.isNotBlank() }?.let(countable::profileFor) }
    LaunchedEffect(profile) {
        if (profile != null && !cost.enabled) cost = cost.adaptedTo(profile)
    }

    // A name carried over from the Build form ("Track it as a quit habit instead").
    LaunchedEffect(Unit) {
        if (!editing) handoff.take()?.let { name = it }
    }

    LaunchedEffect(editId, state.habits) {
        if (editId != null && !loadedEdit) {
            state.habits.firstOrNull { it.habitId == editId }?.let {
                name = it.name
                color = it.colorArgb
                hideName = it.hideNameOutside
                cost = CostInput.from(it.cost, countable.profileFor(it.name), defaultCurrency)
                loadedEdit = true
            }
        }
    }

    // Start options: hours ago
    val presets = listOf(
        s.startNow to 0L,
        s.startHourAgo to 1L,
        s.startYesterday to 24L,
        s.startThreeDays to 72L,
        s.startWeek to 168L,
    )
    val hoursAgo = if (startChoice < presets.size) presets[startChoice].second else customDays * 24L + customHours

    val presetLabel = if (startChoice < presets.size) presets[startChoice].first else s.passedAgo(s.durationWords(hoursAgo.hours))

    // "Discard this habit?" when Back would drop a typed name (new habits only; Edit keeps the saved one anyway).
    var askDiscard by remember { mutableStateOf(false) }
    val wouldLoseInput = !editing && name.isNotBlank()
    // Guarded only while there is something to lose, so an empty form still goes straight back.
    DisposableEffect(navigator, wouldLoseInput) {
        val guard = { askDiscard = true }
        if (wouldLoseInput) navigator.setBackGuard(guard)
        onDispose { navigator.clearBackGuard(guard) }
    }

    SubScreen(title = if (editing) s.editHabit else s.newBadHabit, onBack = { navigator.userBack() }) {
        state.errorMessage?.let { ErrorBanner(it, vm::onDismissError) }
        com.adhamelgendy.nixura.presentation.guide.FirstTimeTip(com.adhamelgendy.nixura.presentation.guide.FormTip.QUIT, s.formTipQuit, show = !editing)

        NixTextField(
            value = name,
            onValueChange = { name = it },
            label = s.habitNameLabel,
            placeholder = s.habitNamePlaceholder,
            maxLength = 80,
        )

        if (name.isNotBlank()) {
            val recognition = remember(name) { recognizer.recognize(name) }
            if (!editing) {
                RecognitionHints(
                    recognition = recognition,
                    formPolarity = HabitPolarity.BAD,
                    switchBanner = s.looksGoodBanner,
                    switchLabel = s.moveToBuild,
                    onSwitch = {
                        handoff.put(name)
                        navigator.back()
                        navigator.push(Route.GoodHabitForm())
                    },
                    onApplyCorrection = { name = it },
                )
                // Already tracked: say so with a way to it. Never blocks saving (a second card can be on purpose).
                val duplicate = remember(name, state.habits) {
                    duplicateQuitHabit(name, state.habits, recognition.confidentCategoryId()) { recognizer.recognize(it).confidentCategoryId() }
                }
                if (duplicate != null) {
                    NixCard(color = c.accentWarm.copy(alpha = 0.10f), borderColor = c.accentWarm.copy(alpha = 0.35f)) {
                        Text(s.alreadyTrackingQuit(duplicate.name.forDisplay()), style = NixType.Body, color = c.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        NixButton(
                            text = s.openHabitNamed(duplicate.name.forDisplay()),
                            onClick = {
                                navigator.back()
                                navigator.push(Route.BadHabitDetail(duplicate.habitId))
                            },
                            style = NixButtonStyle.Secondary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            CoachRecognitionCard(recognition.category ?: engine.categoryFor(name))
        }

        if (!editing) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(s.lastTimeLabel)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEachIndexed { index, (label, _) ->
                        NixChip(label, selected = startChoice == index, onClick = { startChoice = index })
                    }
                    NixChip(s.startCustom, selected = startChoice == presets.size, onClick = { startChoice = presets.size })
                }
                if (startChoice == presets.size) {
                    NixCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(s.unitDays, style = NixType.BodyStrong, color = c.textSecondary)
                                Spacer(Modifier.height(10.dp))
                                NumberWheel(customDays, 0..MAX_CUSTOM_DAYS, { customDays = it }, s.unitDays)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(s.unitHours, style = NixType.BodyStrong, color = c.textSecondary)
                                Spacer(Modifier.height(10.dp))
                                NumberWheel(customHours, 0..23, { customHours = it }, s.unitHours, loop = true)
                            }
                        }
                    }
                }
                Text(s.lastTimeHint, style = NixType.Small, color = c.textMuted)
            }
        } else {
            // Read only: the start time is not editable here (slips are recorded from the card).
            val since = state.habits.firstOrNull { it.habitId == editId }
                ?.let { it.activePeriodStartEpochMillis ?: it.trackingStartEpochMillis }
            if (since != null) {
                NixCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NixIconView(NixIcon.Clock, c.textMuted, size = 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(s.countingSince, style = NixType.Small, color = c.textMuted)
                            Text(formatDateTime(since, days, s), style = NixType.BodyStrong, color = c.textPrimary)
                        }
                    }
                }
            }
        }

        // Kept visible after a rename if a tracker is already set, so it can still be edited or turned off.
        val shownProfile = profile ?: cost.takeIf { it.enabled }?.let { CountableProfile("", listOf(it.unit), 1, packs = it.inPacks) }
        if (shownProfile != null) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(s.moneyTitle)
                HabitCostSection(shownProfile, cost, showCostErrors, onChange = { cost = it })
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(s.cardColor)
            ColorPickerRow(selected = color, onSelect = { color = it })
            ShadePreview(color)
            Text(s.cardColorHint, style = NixType.Small, color = c.textMuted)
        }

        NixCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Muted: rose is kept for actions (DESIGN.md).
                    NixIconView(if (hideName) NixIcon.EyeOff else NixIcon.Eye, c.textMuted, size = 22.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(s.hideNameTitle, style = NixType.BodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    NixSwitch(hideName, { hideName = it })
                }
                // Lined up under the title, the same 8 dp apart.
                Text(s.hideNameHint, style = NixType.Small, color = c.textMuted, modifier = Modifier.padding(start = 34.dp))
                if (hideName) {
                    Text(s.hideNameLimits, style = NixType.Small, color = c.textMuted, modifier = Modifier.padding(start = 34.dp))
                }
            }
        }

        NixButton(
            text = when {
                editing -> s.saveChanges
                hoursAgo == 0L -> s.startTracking
                else -> s.startTrackingFrom(presetLabel)
            },
            onClick = {
                if (cost.enabled && !cost.isComplete) {
                    showCostErrors = true
                } else if (editId != null) {
                    vm.onUpdateHabit(editId, name, color, cost.toCost(), hideName) { navigator.back() }
                } else {
                    val start = clock.nowEpochMillis() - hoursAgo * HOUR_MILLIS
                    vm.onCreateHabit(name, color, start, cost.toCost(), hideName) { navigator.back() }
                }
            },
            enabled = name.isNotBlank(),
            loading = state.isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (askDiscard) {
        ConfirmDialog(
            title = s.quitDiscardTitle,
            message = s.quitDiscardBody,
            confirmText = s.quitDiscardConfirm,
            cancelText = s.quitDiscardKeep,
            onConfirm = {
                askDiscard = false
                navigator.back()
            },
            onDismiss = { askDiscard = false },
            danger = true,
        )
    }
}

/** The recognised category only when the recogniser is sure of it (used to spot a habit that is already tracked). */
private fun HabitRecognition.confidentCategoryId(): String? = category?.id?.takeIf { categoryConfidence >= SWITCH_CONFIDENCE }

/**
 * "Your coach understood": a quiet, neutral card (rose is for actions). The category, its first milestone and the
 * safety note (orange) show at once; the longer "why it matters" opens with "More about this".
 */
@Composable
private fun CoachRecognitionCard(category: HabitCategory) {
    val s = LocalStrings.current
    val c = Nix.colors
    var expanded by rememberSaveable(category.id) { mutableStateOf(false) }
    NixCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NixIconView(NixIcon.Sparkle, c.textMuted, size = 14.dp)
            Spacer(Modifier.width(6.dp))
            Text(s.coachUnderstood.uppercase(), style = NixType.Eyebrow, color = c.textMuted)
        }
        Spacer(Modifier.height(6.dp))
        Text(category.label, style = NixType.Heading, color = c.textPrimary)
        category.milestones.firstOrNull()?.let {
            Spacer(Modifier.height(4.dp))
            Text("${s.firstMilestone}: ${it.title}", style = NixType.Small, color = c.textSecondary)
        }
        category.safetyNote?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, style = NixType.Small, color = c.accentWarm)
        }
        if (expanded) {
            Spacer(Modifier.height(8.dp))
            Text(category.whyItMatters, style = NixType.Body, color = c.textSecondary)
        }
        Text(
            if (expanded) s.coachShowLess else s.coachMoreAbout,
            style = NixType.SmallStrong,
            color = c.textSecondary,
            modifier = Modifier
                .heightIn(min = 44.dp)
                .clickable(role = Role.Button) { expanded = !expanded }
                .wrapContentHeight(Alignment.CenterVertically),
        )
    }
}

/** Confidence needed before a form offers to move the habit to the other list. */
private const val SWITCH_CONFIDENCE = 0.7f

/**
 * Non-blocking hints under the name field: "this looks like a good/bad habit" with a switch button, and a
 * "Did you mean ...?" chip for typos. Never prevents saving.
 */
@Composable
internal fun RecognitionHints(
    recognition: HabitRecognition,
    formPolarity: HabitPolarity,
    switchBanner: String,
    switchLabel: String,
    onSwitch: () -> Unit,
    onApplyCorrection: (String) -> Unit,
) {
    val s = LocalStrings.current
    val c = Nix.colors
    val suggestsOtherList = recognition.polarity != HabitPolarity.UNKNOWN &&
        recognition.polarity != formPolarity &&
        recognition.polarityConfidence >= SWITCH_CONFIDENCE
    val fixedText = recognition.correctedText
    val fixedWord = recognition.suggestedCorrection

    if (fixedText != null && fixedWord != null) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NixChip(s.didYouMean(fixedWord), selected = false, onClick = { onApplyCorrection(fixedText) })
        }
    }
    if (suggestsOtherList) {
        NixCard(color = c.accentWarm.copy(alpha = 0.10f), borderColor = c.accentWarm.copy(alpha = 0.35f)) {
            Text(switchBanner, style = NixType.Body, color = c.textPrimary)
            Spacer(Modifier.height(10.dp))
            NixButton(
                text = switchLabel,
                onClick = onSwitch,
                style = NixButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Ten years. */
private const val MAX_CUSTOM_DAYS = 3650
