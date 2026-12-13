package com.adhamelgendy.nixura.presentation.voice

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import com.adhamelgendy.nixura.presentation.theme.NixUraPalette
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.coach.ai.CoachAction
import com.adhamelgendy.nixura.domain.model.EventCategory
import com.adhamelgendy.nixura.domain.time.CivilCalendar
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixButtonStyle
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.NixSheet
import com.adhamelgendy.nixura.presentation.components.pressable
import com.adhamelgendy.nixura.presentation.components.softLift
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.strings.Strings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.domain.reminder.HabitReminderRules
import com.adhamelgendy.nixura.domain.reminder.HabitReminderSettings
import com.adhamelgendy.nixura.presentation.util.formatClockMinutes
import com.adhamelgendy.nixura.presentation.util.formatLead
import com.adhamelgendy.nixura.presentation.util.formatDate
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel

/** Shows the voice note sheet whenever the shared [VoiceNoteViewModel] is not idle. Placed once, in the app shell. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun VoiceNoteHost(navigator: Navigator) {
    val vm: VoiceNoteViewModel = koinViewModel()
    val stage by vm.stage.collectAsStateWithLifecycle()
    if (stage == VoiceStage.Idle) return
    val s = LocalStrings.current
    // "Getting started": a voice note that added something ticks "Say what you want".
    val guide: com.adhamelgendy.nixura.presentation.guide.GuideViewModel = koinViewModel()
    LaunchedEffect(stage) {
        if ((stage as? VoiceStage.Done)?.added?.let { it > 0 } == true) {
            guide.onStepDone(com.adhamelgendy.nixura.domain.guide.GettingStartedStep.SAY_IT)
        }
    }

    if (stage == VoiceStage.NeedsPermission) {
        // The system's question is outside the app; look again until the user has answered it.
        LaunchedEffect(Unit) {
            while (true) {
                delay(400)
                vm.onPermissionMaybeGranted()
            }
        }
    }

    // Back from the fix form goes back to the list, not out of the sheet.
    val editing = (stage as? VoiceStage.Review)?.editing != null
    NixSheet(onDismiss = vm::onClose, edgeToEdge = true, onBack = if (editing) vm::onCancelEdit else null) {
        AnimatedContent(
            targetState = stage,
            // The edit form fades in over the list like a new step.
            // Listening, understanding, review and the result share one dawn scene, so the sun rises in place.
            contentKey = {
                when {
                    it is VoiceStage.Review && it.editing != null -> "edit"
                    it is VoiceStage.Recording || it == VoiceStage.Understanding || it is VoiceStage.Review || it is VoiceStage.Done -> "dawn"
                    else -> it::class
                }
            },
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            label = "voice",
        ) { current ->
            // The dawn stages fill the whole sheet; the others get the usual handle and padding.
            val dawn = current is VoiceStage.Recording || current == VoiceStage.Understanding || current is VoiceStage.Done ||
                (current is VoiceStage.Review && current.editing == null)
            Column(
                if (dawn) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 22.dp, end = 22.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!dawn) BottomSheetDefaults.DragHandle(color = Nix.colors.textMuted.copy(alpha = 0.5f))
                // The single place the dawn scene is drawn, so it is never rebuilt between its steps.
                if (dawn) DawnStage(current, vm, s) else when (current) {
                    VoiceStage.Idle -> Unit
                    VoiceStage.NeedsSignIn -> Message(NixIcon.User, s.voiceSignInTitle, s.voiceSignInBody, s.authSignIn, {
                        vm.onClose()
                        navigator.push(Route.Auth.Login)
                    })
                    VoiceStage.NeedsPermission -> Message(NixIcon.Mic, s.voiceAllowMicTitle, s.voiceAllowMicBody, s.voiceAllowMic, vm::onAskPermission)
                    is VoiceStage.Review -> current.items.getOrNull(current.editing ?: -1)?.let {
                        VoiceItemEditor(it.action, vm::problemOf, vm::onSaveEdit, vm::onCancelEdit, s)
                    }
                    is VoiceStage.Recording, VoiceStage.Understanding, is VoiceStage.Done -> Unit // drawn above
                    is VoiceStage.Failed -> {
                        val text = when (current.reason) {
                            VoiceFailure.Microphone -> s.voiceFailMic
                            VoiceFailure.NothingHeard -> s.voiceFailNothingHeard
                            VoiceFailure.NothingToAdd -> s.voiceFailNothingToAdd
                            VoiceFailure.LimitReached -> s.voiceFailLimit
                            VoiceFailure.AiResting -> s.voiceFailResting
                            VoiceFailure.Offline -> s.voiceFailOffline
                        }
                        val canRetry = current.reason != VoiceFailure.LimitReached
                        Message(NixIcon.Info, s.voiceFailTitle, text, if (canRetry) s.voiceTryAgain else s.done, if (canRetry) vm::onRetry else vm::onClose)
                    }
                }
            }
        }
    }
}

@Composable
private fun Message(icon: NixIcon, title: String, body: String, action: String, onAction: () -> Unit) {
    val c = Nix.colors
    Box(Modifier.size(64.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        NixIconView(icon, c.accent, size = 30.dp)
    }
    Spacer(Modifier.height(14.dp))
    Text(title, style = NixType.Heading, color = c.textPrimary, textAlign = TextAlign.Center)
    Spacer(Modifier.height(6.dp))
    Text(body, style = NixType.Body, color = c.textSecondary, textAlign = TextAlign.Center)
    Spacer(Modifier.height(18.dp))
    NixButton(action, onAction, Modifier.fillMaxWidth())
}

/**
 * Every dawn step (listening, understanding, review, result) through one call of [DawnHorizon]. One call site means
 * Compose keeps the same scene from step to step: the sun carries on and the height glides instead of the scene
 * being rebuilt (which made the sheet jump at the result).
 */
@Composable
private fun DawnStage(stage: VoiceStage, vm: VoiceNoteViewModel, s: Strings) {
    val recording = stage as? VoiceStage.Recording
    val review = stage as? VoiceStage.Review
    val done = stage as? VoiceStage.Done
    DawnHorizon(
        mode = when {
            recording != null -> DawnMode.Listening
            review != null -> DawnMode.Review
            done != null -> DawnMode.Done
            else -> DawnMode.Understanding
        },
        level = recording?.level ?: 0f,
        title = when {
            recording != null -> s.voiceListening
            review != null -> if (review.transcript.isBlank()) s.voiceSuggestTitle else s.voiceReviewTitle
            done != null -> s.voiceDoneTitle(done.added)
            else -> s.voiceUnderstanding
        },
        subtitle = when {
            recording != null -> s.voiceExample
            review != null -> s.voiceReviewSubtitle
            done != null -> if (done.failed > 0) s.voiceDoneFailed(done.failed) else s.voiceDoneBody
            else -> s.voiceUnderstandingHint
        },
        onTap = if (recording != null) vm::onStop else null,
        tapLabel = if (recording != null) s.voiceTapToStop else null,
        // The review and the result share one height, so only the cards under the hills change.
        height = if (review != null || done != null) 400.dp else 520.dp,
        footer = when {
            recording != null -> { { DawnTimer(recording.seconds, s.voiceTapToStop) } }
            review != null -> { { ReviewCards(review, vm, s) } }
            done != null -> { { DoneCards(done, vm, s) } }
            else -> null
        },
    )
}

/** The proposal's review: the items as cards under the hills, then the add button. */
@Composable
private fun ReviewCards(review: VoiceStage.Review, vm: VoiceNoteViewModel, s: Strings) {
    val chosen = review.items.count { it.checked }
    review.items.forEachIndexed { index, item ->
        val d = describe(item.action, s)
        DawnAppear(index) {
            DawnReviewChip(
                text = "${d.kind}: ${d.title}",
                detail = if (item.action is CoachAction.Quit) d.reminder else listOfNotNull(d.detail, d.reminder).joinToString(" · "),
                checked = item.checked,
                problem = if (item.problem != null) s.voiceNeedsFix else null,
                openLabel = s.voiceEditItem,
                onOpen = { vm.onEdit(index) },
                onToggle = { vm.onToggle(index) },
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    DawnAppear(review.items.size) {
        NixButton(s.voiceAdd(chosen), vm::onConfirm, Modifier.fillMaxWidth(), icon = NixIcon.Plus, enabled = chosen > 0, loading = review.adding)
    }
}

/** What was added, as cards, then Done and Record another. */
@Composable
private fun DoneCards(done: VoiceStage.Done, vm: VoiceNoteViewModel, s: Strings) {
    done.items.forEachIndexed { i, action ->
        val d = describe(action, s)
        DawnAppear(i) { DawnChip("${d.kind}: ${d.title}") }
    }
    Spacer(Modifier.height(8.dp))
    DawnAppear(done.items.size) {
        Column {
            NixButton(s.done, vm::onClose, Modifier.fillMaxWidth())
            if (vm.supported) {
                Spacer(Modifier.height(8.dp))
                NixButton(s.voiceRecordAnother, vm::onRetry, Modifier.fillMaxWidth(), style = NixButtonStyle.Secondary, icon = NixIcon.Mic)
            }
        }
    }
}

private data class ActionText(val icon: NixIcon, val kind: String, val title: String, val detail: String, val reminder: String? = null)

private fun describe(action: CoachAction, s: Strings): ActionText = when (action) {
    is CoachAction.Quit -> ActionText(NixIcon.Shield, s.actionQuit, action.name, s.actionQuitDetail)
    is CoachAction.Build -> ActionText(
        NixIcon.CircleCheck, s.actionBuild, action.name,
        action.daysPerWeek?.let { s.actionDaysAWeek(it) } ?: s.actionTimesADay(action.perDay),
        action.reminder?.let { reminderText(it, s) },
    )
    is CoachAction.Event -> {
        val date = formatDate(CivilCalendar.dayIndexFromCivil(action.year, action.month, action.day), s, includeWeekday = true)
        val time = action.hour?.let { formatClockMinutes(it * 60 + (action.minute ?: 0), s) }
        val category = if (action.category == EventCategory.EVENT) "" else " · ${s.categoryLabel(action.category)}"
        val leads = action.remindBeforeMinutes.takeIf { it.isNotEmpty() }
            ?.joinToString(", ") { formatLead(it * 60_000L, s) }
            ?.let(s::actionReminderBefore)
        ActionText(NixIcon.Calendar, s.actionEvent, action.title, (if (time != null) "$date · $time" else date) + category, leads)
    }
}

/** The reminder a voice note asked for; a part that was not said shows the app's default (09:00 to 21:00). */
private fun reminderText(r: HabitReminderSettings, s: Strings): String {
    val times = HabitReminderRules.cleanTimes(r.timesMinutes)
    if (times.isNotEmpty()) return s.actionReminderTimes(times.size, times.joinToString(", ") { formatClockMinutes(it, s) })
    val from = formatClockMinutes(r.windowStartMinutes ?: HabitReminderRules.WINDOW_START_MINUTES, s)
    val until = formatClockMinutes(r.windowEndMinutes ?: HabitReminderRules.WINDOW_END_MINUTES, s)
    return r.intervalMinutes?.let { s.actionReminderEvery(it / 60, from, until) } ?: s.actionReminderWindow(from, until)
}

/** Home's voice entry: a round gradient mic in the greeting row (54dp sunrise disc with a halo, 64dp touch area, read out as "Say it, I'll add it"). */
@Composable
fun VoiceMicButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Nix.colors
    val label = LocalStrings.current.voiceCardTitle
    // Sunrise, not rose (2026-12-12): the log "+" buttons are rose, so the mic takes the warm orange-to-gold end of the
    // palette, a soft halo and a navy icon. It is the brightest thing at the top of Home.
    val gold = lerp(c.accentWarm, Color(0xFFFFE2B8), 0.45f)
    Box(
        modifier.size(64.dp).pressable(pressedScale = 0.92f, haptic = true, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(c.accentWarm.copy(alpha = 0.18f)))
        Box(
            Modifier.size(54.dp).softLift(CircleShape, c.accentWarm).clip(CircleShape).background(Brush.linearGradient(listOf(c.accentWarm, gold))),
            contentAlignment = Alignment.Center,
        ) {
            NixIconView(NixIcon.Mic, NixUraPalette.Navy, size = 26.dp, strokeWidth = 2.2f)
        }
    }
}
