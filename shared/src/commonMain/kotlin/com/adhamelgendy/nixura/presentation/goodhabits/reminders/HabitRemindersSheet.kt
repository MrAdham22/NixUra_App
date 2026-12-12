package com.adhamelgendy.nixura.presentation.goodhabits.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.model.GoodHabit
import com.adhamelgendy.nixura.domain.notification.NotificationKind
import com.adhamelgendy.nixura.domain.notification.ReminderCapabilities
import com.adhamelgendy.nixura.domain.reminder.HabitReminderRules
import com.adhamelgendy.nixura.domain.reminder.LocationAccess
import com.adhamelgendy.nixura.domain.reminder.ReminderDeviceState
import com.adhamelgendy.nixura.domain.reminder.ReminderStrategy
import com.adhamelgendy.nixura.domain.time.DayCalculator
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixButtonStyle
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixChip
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconButton
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.NixSheet
import com.adhamelgendy.nixura.presentation.components.NixSwitch
import com.adhamelgendy.nixura.presentation.components.SectionLabel
import com.adhamelgendy.nixura.presentation.components.Stepper
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.components.TimePickerDialog
import com.adhamelgendy.nixura.presentation.components.rememberNotificationAsk
import com.adhamelgendy.nixura.presentation.deletion.SheetAction
import com.adhamelgendy.nixura.presentation.screen.NoticeCard
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.strings.Strings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.util.formatClockMinutes
import com.adhamelgendy.nixura.presentation.util.formatDate
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Opens a good habit's reminder controls. Get one with [rememberHabitReminders]. */
class HabitReminders internal constructor(
    private val status: (Long) -> String?,
    private val open: (Long) -> Unit,
) {
    /** The row for the long-press sheet ("Reminders: On · every 2 h"), or null while the habit is not loaded yet. */
    fun sheetAction(habitId: Long): SheetAction? = status(habitId)?.let { SheetAction(it, NixIcon.Bell) { open(habitId) } }

    /** "Reminders: On · every 2 h", or null while the habit is not loaded yet. */
    fun rowText(habitId: Long): String? = status(habitId)

    /** Opens the reminder controls of this habit. */
    fun openFor(habitId: Long) = open(habitId)
}

/** The reminder controls of good habits: a row in the long-press sheet that opens [HabitRemindersSheet]. */
@Composable
fun rememberHabitReminders(): HabitReminders {
    val s = LocalStrings.current
    val vm: HabitRemindersViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val clock = koinInject<Clock>()
    val days = koinInject<DayCalculator>()
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }

    openId?.let { id ->
        val habit = state.habits[id]
        if (habit == null) openId = null else HabitRemindersSheet(habit, state, vm, onDismiss = { openId = null })
    }
    val current by androidx.compose.runtime.rememberUpdatedState(state)
    return remember(s) {
        HabitReminders(
            status = { id -> current.habits[id]?.let { s.reminderSheetRow(reminderStatusText(it, current.device, clock.nowEpochMillis(), days, s)) } },
            open = { openId = it },
        )
    }
}

/** "Off", "Paused until Sat", "Needs your location", "On · every 5 h"... */
fun reminderStatusText(habit: GoodHabit, device: ReminderDeviceState, now: Long, days: DayCalculator, s: Strings): String {
    if (!HabitReminderRules.isEnabled(habit)) return s.reminderStatusOff
    val paused = maxOf(habit.reminder.pausedUntilEpochMillis ?: 0L, device.pausedUntilEpochMillis ?: 0L)
    if (paused > now) return s.reminderStatusPausedUntil(formatDate(days.dayIndexOf(paused), s, includeWeekday = true, includeYear = false))
    return when (HabitReminderRules.strategyOf(habit)) {
        ReminderStrategy.PRAYER -> if (device.location == null) s.reminderStatusNeedsLocation else s.reminderStatusPrayer
        ReminderStrategy.WATER ->
            if (HabitReminderRules.isSpreadOut(HabitReminderRules.windowOf(habit), HabitReminderRules.intervalOf(habit))) {
                s.reminderStatusWaterSpread
            } else {
                s.reminderStatusEvery(HabitReminderRules.intervalOf(habit) / 60)
            }
        ReminderStrategy.DAILY_TIME, ReminderStrategy.WEEKLY_TIME -> HabitReminderRules.setTimesOf(habit).takeIf { it.isNotEmpty() }
            ?.let { s.reminderStatusTimes(it.size) }
            ?: s.reminderStatusEvery(HabitReminderRules.intervalOf(habit) / 60)
    }
}

/** The time picker the sheet has open: the window's ends, a new set time, or the set time [from] being changed. */
private sealed interface TimeField {
    data object From : TimeField
    data object Until : TimeField
    data object NewTime : TimeField
    data class SetTime(val from: Int) : TimeField
}

/** A window past midnight ends after 24:00; its time of day is the remainder. */
private const val MINUTES_PER_DAY = 24 * 60

@Composable
private fun HabitRemindersSheet(habit: GoodHabit, state: HabitRemindersUiState, vm: HabitRemindersViewModel, onDismiss: () -> Unit) {
    val s = LocalStrings.current
    val c = Nix.colors
    val clock = koinInject<Clock>()
    val days = koinInject<DayCalculator>()
    val capabilities = koinInject<ReminderCapabilities>()
    val ask = rememberNotificationAsk()
    val strategy = HabitReminderRules.strategyOf(habit)
    val enabled = HabitReminderRules.isEnabled(habit)
    val window = HabitReminderRules.windowOf(habit)
    val fromText = formatClockMinutes(window.first, s)
    val untilText = formatClockMinutes(window.last % MINUTES_PER_DAY, s)
    // The same hint line, in warm color, when the window holds fewer reminders than the day's goal (no new element).
    val tooFew = if (enabled) HabitReminderRules.tooFewFit(habit) else null
    val setTimes = HabitReminderRules.setTimesOf(habit)
    var editing by remember { mutableStateOf<TimeField?>(null) }
    // Re-read what the OS allows when the user comes back from a system dialog or settings.
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumeTick++ }
    val notificationsAllowed = remember(resumeTick, enabled) { capabilities.notificationsAllowed() }
    val channelOn = remember(resumeTick, enabled) { capabilities.channelEnabled(NotificationKind.GOOD_HABIT) }
    val exactOn = remember(resumeTick, enabled) { capabilities.exactAlarmsAllowed() }

    NixSheet(onDismiss) {
        Text(habit.name, style = NixType.Heading, color = c.textPrimary)
        Spacer(Modifier.height(4.dp))
        SectionLabel(s.remindersTitle)
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NixCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NixIconView(NixIcon.Bell, c.accent, size = 22.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(s.reminderSwitch, style = NixType.BodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
                    NixSwitch(enabled, { on ->
                        if (on) ask.ensure(s.notificationAskHabitReason)
                        vm.setEnabled(habit, on)
                    })
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (tooFew != null) s.reminderTooFewFit(tooFew, fromText, untilText) else when (strategy) {
                        ReminderStrategy.PRAYER -> s.reminderExplainPrayer
                        ReminderStrategy.WATER -> s.reminderExplainWater
                        ReminderStrategy.DAILY_TIME -> if (setTimes.isEmpty()) s.reminderExplainDaily else s.reminderExplainTimes
                        ReminderStrategy.WEEKLY_TIME -> if (setTimes.isEmpty()) s.reminderExplainWeekly else s.reminderExplainTimes
                    },
                    style = NixType.Small,
                    color = if (tooFew != null) c.accentWarm else c.textMuted,
                )
            }

            if (enabled) {
                // What the OS blocks, with the screen that fixes it (phase B's capabilities).
                when {
                    !notificationsAllowed -> NoticeCard(s.habitReminderNotificationsOff, s.reminderOpenSettings, capabilities::openNotificationSettings)
                    !channelOn ->
                        NoticeCard(s.reminderChannelOff, s.turnOnInSettings) { capabilities.openChannelSettings(NotificationKind.GOOD_HABIT) }
                    // Off after a reinstall on Android 14+; one tap opens the switch (the app re-arms on return).
                    !exactOn -> NoticeCard(s.reminderExactOff, s.reminderAllowExact, capabilities::openExactAlarmSettings)
                }

                when (strategy) {
                    ReminderStrategy.PRAYER -> LocationCard(state, vm, resumeTick)
                    else -> {
                        if (HabitReminderRules.canUseSetTimes(habit)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NixChip(s.reminderModeInterval, selected = setTimes.isEmpty(), onClick = { if (setTimes.isNotEmpty()) vm.setTimesMode(habit, false) })
                                NixChip(s.reminderModeTimes, selected = setTimes.isNotEmpty(), onClick = { if (setTimes.isEmpty()) vm.setTimesMode(habit, true) })
                            }
                        }
                        if (setTimes.isEmpty()) {
                            IntervalRow(HabitReminderRules.intervalOf(habit) / 60) { hours -> vm.setInterval(habit, hours * 60) }
                            TimeRow(s.reminderFrom, fromText) { editing = TimeField.From }
                            TimeRow(s.reminderUntil, untilText, warn = tooFew != null) { editing = TimeField.Until }
                        } else {
                            setTimes.forEach { minute ->
                                val text = formatClockMinutes(minute, s)
                                SetTimeRow(
                                    text,
                                    onRemove = if (setTimes.size > 1) ({ vm.removeTime(habit, minute) }) else null,
                                    removeLabel = s.reminderRemoveTime(text),
                                ) { editing = TimeField.SetTime(minute) }
                            }
                            if (setTimes.size < HabitReminderRules.MAX_PER_DAY) {
                                NixButton(s.reminderAddTime, { editing = TimeField.NewTime }, style = NixButtonStyle.Secondary, icon = NixIcon.Plus, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }

                val pausedUntil = habit.reminder.pausedUntilEpochMillis?.takeIf { it > clock.nowEpochMillis() }
                if (pausedUntil != null) {
                    Text(
                        s.reminderStatusPausedUntil(formatDate(days.dayIndexOf(pausedUntil), s, includeWeekday = true, includeYear = false)),
                        style = NixType.SmallStrong,
                        color = c.accentWarm,
                    )
                    NixButton(s.reminderResume, { vm.resume(habit) }, style = NixButtonStyle.Secondary, modifier = Modifier.fillMaxWidth())
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NixChip(s.reminderPauseToday, selected = false, onClick = { vm.pauseToday(habit) })
                        NixChip(s.reminderPauseWeek, selected = false, onClick = { vm.pauseWeek(habit) })
                    }
                }
            }
        }
    }

    editing?.let { field ->
        TimePickerDialog(
            initialMinutes = when (field) {
                TimeField.From -> window.first
                TimeField.Until -> window.last % MINUTES_PER_DAY
                // A new time starts an hour after the last one (or at noon), the nearest likely pick.
                TimeField.NewTime -> ((setTimes.lastOrNull() ?: (11 * 60)) + 60) % MINUTES_PER_DAY
                is TimeField.SetTime -> field.from
            },
            title = when (field) {
                TimeField.From -> s.reminderFrom
                TimeField.Until -> s.reminderUntil
                TimeField.NewTime, is TimeField.SetTime -> s.reminderTimeTitle
            },
            onConfirm = { minutes ->
                when (field) {
                    TimeField.From -> vm.setWindowStart(habit, minutes)
                    TimeField.Until -> vm.setWindowEnd(habit, minutes)
                    TimeField.NewTime -> vm.addTime(habit, minutes)
                    is TimeField.SetTime -> vm.changeTime(habit, field.from, minutes)
                }
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun TimeRow(label: String, value: String, warn: Boolean = false, onClick: () -> Unit) {
    val c = Nix.colors
    NixCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NixIconView(NixIcon.Clock, c.accent, size = 22.dp)
            Spacer(Modifier.width(12.dp))
            Text(label, style = NixType.BodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
            Text(value, style = NixType.BodyStrong, color = if (warn) c.accentWarm else c.accent)
        }
    }
}

/** One set time: tap to change it, the cross removes it (no cross on the last one). */
@Composable
private fun SetTimeRow(value: String, onRemove: (() -> Unit)?, removeLabel: String, onClick: () -> Unit) {
    val c = Nix.colors
    NixCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NixIconView(NixIcon.Clock, c.accent, size = 22.dp)
            Spacer(Modifier.width(12.dp))
            Text(value, style = NixType.BodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
            if (onRemove != null) {
                NixIconButton(
                    NixIcon.Close,
                    onRemove,
                    modifier = Modifier.semantics { contentDescription = removeLabel },
                    tint = c.textMuted,
                    size = 36.dp,
                    bordered = false,
                )
            }
        }
    }
}

/** "Every  − 5 h +": the time between reminders, 1 h to 12 h. */
@Composable
private fun IntervalRow(hours: Int, onChange: (Int) -> Unit) {
    val s = LocalStrings.current
    val c = Nix.colors
    NixCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NixIconView(NixIcon.Reset, c.accent, size = 22.dp)
            Spacer(Modifier.width(12.dp))
            Text(s.reminderEvery, style = NixType.BodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
            Stepper(
                value = hours,
                onChange = onChange,
                min = HabitReminderRules.MIN_INTERVAL_MINUTES / 60,
                max = HabitReminderRules.MAX_INTERVAL_MINUTES / 60,
                suffix = s.reminderHoursSuffix,
            )
        }
    }
}

/** Prayer times need the phone's location: why, and the button that reads it (or updates it). */
@Composable
private fun LocationCard(state: HabitRemindersUiState, vm: HabitRemindersViewModel, resumeTick: Int) {
    val s = LocalStrings.current
    val c = Nix.colors
    val access = remember(resumeTick, state.location) { vm.locationAccess() }
    val saved = state.device.location != null
    NixCard(color = c.surfaceRaised) {
        Text(if (saved) s.locationSaved else s.locationTitle, style = NixType.BodyStrong, color = c.textPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                state.location == LocationReading.READING -> s.locationReading
                state.location == LocationReading.FAILED -> s.locationFailed
                access == LocationAccess.OPEN_SETTINGS -> s.locationBlocked
                else -> s.locationBody
            },
            style = NixType.Small,
            color = if (state.location == LocationReading.FAILED || access == LocationAccess.OPEN_SETTINGS) c.accentWarm else c.textMuted,
        )
        if (access != LocationAccess.UNAVAILABLE) {
            Spacer(Modifier.height(12.dp))
            NixButton(
                text = when {
                    access == LocationAccess.OPEN_SETTINGS -> s.reminderOpenSettings
                    saved -> s.locationUpdate
                    else -> s.locationUse
                },
                onClick = vm::useLocation,
                style = if (saved) NixButtonStyle.Secondary else NixButtonStyle.Primary,
                loading = state.location == LocationReading.READING,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
