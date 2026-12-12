@file:OptIn(ExperimentalLayoutApi::class)

package com.adhamelgendy.nixura.presentation.screen

import com.adhamelgendy.nixura.domain.usecase.DeletableItem
import com.adhamelgendy.nixura.presentation.deletion.rememberDeleteFlow
import com.adhamelgendy.nixura.domain.model.EventSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.model.EventCategory
import com.adhamelgendy.nixura.domain.notification.NotificationKind
import com.adhamelgendy.nixura.presentation.components.rememberNotificationAsk
import com.adhamelgendy.nixura.domain.notification.ReminderCapabilities
import com.adhamelgendy.nixura.domain.time.DayCalculator
import com.adhamelgendy.nixura.presentation.components.ConfirmDialog
import com.adhamelgendy.nixura.presentation.components.DateTimePickerDialog
import com.adhamelgendy.nixura.presentation.components.ErrorBanner
import com.adhamelgendy.nixura.domain.widget.WidgetKind
import com.adhamelgendy.nixura.presentation.components.rememberAddToHomeAction
import com.adhamelgendy.nixura.presentation.components.EventCard
import com.adhamelgendy.nixura.presentation.components.NixIconButton
import com.adhamelgendy.nixura.presentation.deletion.SheetAction
import com.adhamelgendy.nixura.presentation.events.EventFormChange
import com.adhamelgendy.nixura.presentation.events.EventFormDraft
import com.adhamelgendy.nixura.presentation.navigation.BackGuard
import com.adhamelgendy.nixura.presentation.appearance.eventCategoryColor
import com.adhamelgendy.nixura.presentation.util.rememberNowMillis
import com.adhamelgendy.nixura.domain.event.EventTimelineBuilder
import com.adhamelgendy.nixura.domain.model.Event
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixChip
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.NixTextField
import com.adhamelgendy.nixura.presentation.components.SectionLabel
import com.adhamelgendy.nixura.presentation.components.SubScreen
import com.adhamelgendy.nixura.presentation.events.EventsViewModel
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.util.formatDateTime
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private const val MINUTE = 60_000L
private const val HOUR = 60 * MINUTE

private fun encodeLeads(leads: Set<Long>): String = leads.sorted().joinToString(",")
private fun decodeLeads(raw: String): Set<Long> = raw.split(',').mapNotNull { it.trim().toLongOrNull() }.toSet()

@Composable
fun EventFormScreen(editId: Long?, navigator: Navigator) {
    val vm: EventsViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    val c = Nix.colors
    val days = koinInject<DayCalculator>()
    val clock = koinInject<Clock>()
    val notificationAsk = rememberNotificationAsk()
    val capabilities = koinInject<ReminderCapabilities>()
    val editing = editId != null
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val defaultTarget = rememberSaveable {
        days.startOfDayMillis(days.dayIndexOf(clock.nowEpochMillis()) + 1) + 9 * HOUR
    }
    var title by rememberSaveable { mutableStateOf("") }
    var categoryOrdinal by rememberSaveable { mutableStateOf(EventCategory.PERSONAL.ordinal) }
    var target by rememberSaveable { mutableStateOf(defaultTarget) }
    // One save model for New and Edit: reminders are a draft like the name, category and date, saved together on Save
    // (the OS alarms follow from the database then, not on each tap).
    var draftLeadsCsv by rememberSaveable { mutableStateOf("") }
    var loadedEdit by rememberSaveable { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }
    // "Give it a name to save." shows once the name was typed and cleared, or after a tap on the greyed-out button.
    var nameHint by rememberSaveable { mutableStateOf(false) }
    val deleteFlow = rememberDeleteFlow(onDeleted = { navigator.backPastGuard() })
    val addToHome = rememberAddToHomeAction()
    val now by rememberNowMillis()
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumeTick++ } // re-read permissions after system settings

    val stored = if (editId != null) state.events.firstOrNull { it.id == editId } else null
    val leads: Set<Long> = decodeLeads(draftLeadsCsv)
    val category = EventCategory.entries[categoryOrdinal]

    LaunchedEffect(editId, state.events) {
        if (editId != null && !loadedEdit) {
            state.events.firstOrNull { it.id == editId }?.let {
                title = it.title
                categoryOrdinal = it.category.ordinal
                target = it.targetAtEpochMillis
                draftLeadsCsv = encodeLeads(it.reminderLeadMillis.toSet())
                loadedEdit = true
            }
        }
    }

    val draft = EventFormDraft(title, category, target, leads)
    val start = when {
        !editing -> EventFormDraft("", EventCategory.PERSONAL, defaultTarget, emptySet())
        stored != null && loadedEdit -> EventFormDraft.of(stored)
        else -> draft // still loading: nothing has changed yet
    }
    val changes = draft.changesFrom(start)
    val canSave = title.isNotBlank() && (!editing || changes.isNotEmpty())
    BackGuard(navigator, enabled = changes.isNotEmpty() && !state.isSaving) { showDiscard = true }

    Box(Modifier.fillMaxSize()) {
        SubScreen(
            title = if (editing) s.editEvent else s.newEvent,
            onBack = { navigator.back() },
            actions = {
                if (editId != null && stored != null) {
                    // Add to Home screen and Delete live here, in the same sheet as the list's long press.
                    NixIconButton(
                        NixIcon.More,
                        {
                            val pin = addToHome?.let { p -> SheetAction(s.widgetAddToHome, NixIcon.Home) { p(WidgetKind.EVENT, editId) } }
                            deleteFlow.open(DeletableItem.Event(editId), stored.title, listOfNotNull(pin))
                        },
                        modifier = Modifier.semantics { contentDescription = s.cardMoreOptions },
                        size = 40.dp,
                    )
                }
            },
            bottomBar = {
                // Pinned in the thumb zone; greyed out until there is something to save.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .drawBehind { drawLine(c.border, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        // A tap on the disabled button explains why when the name is missing.
                        .pointerInput(canSave, title) { detectTapGestures { if (!canSave && title.isBlank()) nameHint = true } },
                ) {
                    NixButton(
                        text = if (editing) s.saveChanges else s.addEvent,
                        onClick = { vm.onSave(editId, title, category, target, leads.toList()) { navigator.backPastGuard() } },
                        enabled = canSave,
                        loading = state.isSaving,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
        ) {
            state.errorMessage?.let { ErrorBanner(it, vm::onDismissError) }
            state.reminderError?.let { ErrorBanner(s.reminderError(it), vm::onDismissError) }
            if (state.reminderSaveFailed) ErrorBanner(s.reminderSaveFailed, vm::onDismissError)
            com.adhamelgendy.nixura.presentation.guide.FirstTimeTip(com.adhamelgendy.nixura.presentation.guide.FormTip.EVENT, s.formTipEvent, show = !editing)

            // The card this form builds, live and not tappable.
            EventCard(
                Event(
                    id = editId ?: 0L, title = title, category = category, targetAtEpochMillis = target,
                    reminderLeadMillis = leads.toList(), createdAtEpochMillis = 0L, source = stored?.source ?: EventSource.LOCAL,
                ),
                now,
                formatDateTime(target, days, s, includeYear = EventTimelineBuilder.showsYear(target, now, days::dayIndexOf)),
                onClick = null,
                placeholderTitle = s.eventPreviewPlaceholder,
            )

            // Imported events are edited in their calendar; here only the category and reminders can change.
            val importedFrom = when (stored?.source) {
                EventSource.GOOGLE -> s.googleCalendar
                EventSource.NOTION -> s.notion
                else -> null
            }
            if (importedFrom != null) {
                NixCard(color = c.accent.copy(alpha = 0.10f), borderColor = c.accent.copy(alpha = 0.35f)) {
                    Text(s.importedFrom(importedFrom), style = NixType.Body, color = c.textPrimary)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NixTextField(
                        title,
                        { if (it.isBlank() && title.isNotBlank()) nameHint = true; title = it },
                        label = s.eventNameLabel, placeholder = s.eventNamePlaceholder, maxLength = 60,
                    )
                    if (nameHint && title.isBlank()) Text(s.eventNameNeeded, style = NixType.Small, color = c.accentWarm)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(s.eventWhenLabel)
                NixCard(onClick = if (importedFrom == null) ({ showPicker = true }) else null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NixIconView(NixIcon.Calendar, c.accent, size = 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(formatDateTime(target, days, s), style = NixType.BodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                        if (importedFrom == null) NixIconView(NixIcon.Chevron, c.textMuted, size = 18.dp)
                    }
                }
                if (target <= clock.nowEpochMillis() && importedFrom == null) {
                    Text(s.eventPastWarning, style = NixType.Small, color = c.accentWarm)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(s.eventCategoryLabel)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EventCategory.pickerOrder.forEach {
                        NixChip(s.categoryLabel(it), selected = it == category, onClick = { categoryOrdinal = it.ordinal }, dotColor = eventCategoryColor(it))
                    }
                }
            }

            val nowMillis = clock.nowEpochMillis()
            val permissionState = remember(resumeTick, leads.isEmpty()) {
                ReminderPermissionState(
                    capabilities.notificationsAllowed(),
                    capabilities.exactAlarmsAllowed(),
                    capabilities.channelEnabled(NotificationKind.EVENT),
                )
            }
            EventRemindersSection(
                leads = leads,
                permission = permissionState,
                describeTrigger = { lead ->
                    (target - lead).takeIf { it > nowMillis }?.let { formatDateTime(it, days, s) }
                },
                validate = { lead, others -> vm.validateReminder(lead, others, target) },
                onAdd = { lead ->
                    notificationAsk.ensure(s.notificationAskEventReason)
                    draftLeadsCsv = encodeLeads(leads + lead)
                },
                onEdit = { old, new -> draftLeadsCsv = encodeLeads(leads - old + new) },
                onRemove = { lead ->
                    draftLeadsCsv = encodeLeads(leads - lead)
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        val result = snackbar.showSnackbar(s.reminderRemoved, actionLabel = s.undo, duration = SnackbarDuration.Short)
                        if (result == SnackbarResult.ActionPerformed) draftLeadsCsv = encodeLeads(decodeLeads(draftLeadsCsv) + lead)
                    }
                },
                onOpenNotificationSettings = capabilities::openNotificationSettings,
                onOpenExactAlarmSettings = capabilities::openExactAlarmSettings,
                onOpenChannelSettings = { capabilities.openChannelSettings(NotificationKind.EVENT) },
                unsaved = if (editing) draft.addedReminders(start) else emptySet(),
            )
        }
        // Above the pinned button.
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = 88.dp))
    }

    if (showDiscard) {
        ConfirmDialog(
            title = s.discardChangesTitle,
            message = s.discardEventBody(
                changes.map {
                    when (it) {
                        EventFormChange.NAME -> s.discardPartName
                        EventFormChange.DATE -> s.discardPartDate
                        EventFormChange.CATEGORY -> s.discardPartCategory
                        EventFormChange.REMINDERS -> s.discardPartReminders
                    }
                },
            ),
            confirmText = s.keepEditing,
            cancelText = s.discardChanges,
            onConfirm = { showDiscard = false },
            onDismiss = { showDiscard = false },
            onCancel = { showDiscard = false; navigator.backPastGuard() },
        )
    }

    if (showPicker) {
        DateTimePickerDialog(
            initialEpochMillis = target,
            onConfirm = { target = it; showPicker = false },
            onDismiss = { showPicker = false },
        )
    }
}
