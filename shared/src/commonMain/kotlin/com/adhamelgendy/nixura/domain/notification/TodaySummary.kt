package com.adhamelgendy.nixura.domain.notification

import com.adhamelgendy.nixura.domain.calculator.GoodHabitStats
import com.adhamelgendy.nixura.domain.calculator.GoodHabitStatsCalculator
import com.adhamelgendy.nixura.domain.model.AppSettings
import com.adhamelgendy.nixura.domain.model.DigitStyle
import com.adhamelgendy.nixura.domain.model.Event
import com.adhamelgendy.nixura.domain.model.GoodHabit
import com.adhamelgendy.nixura.domain.model.GoodHabitWithLogs
import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.recognition.HabitTopic
import com.adhamelgendy.nixura.domain.reminder.HabitReminderRules
import com.adhamelgendy.nixura.domain.reminder.Prayer
import com.adhamelgendy.nixura.domain.reminder.PrayerTimeCalculator
import com.adhamelgendy.nixura.domain.reminder.ReminderDeviceState
import com.adhamelgendy.nixura.domain.reminder.ReminderStrategy
import com.adhamelgendy.nixura.domain.theme.HabitTheme
import com.adhamelgendy.nixura.domain.theme.WaterGoal
import com.adhamelgendy.nixura.domain.time.DayCalculator

/**
 * One ring of "Today": a good habit's progress so far today.
 *
 * @param label the habit's name, first letter capitalised (the stored name is not changed).
 * @param description what a screen reader says: "Drink water: 2 of 4".
 * @param done settled for today (its target reached, or a weekly habit with nothing left to do today).
 * @param initial drawn in the small ring when [topic] has no glyph (an unrecognised habit): "D" for "dandruff
 *   shampoo", "ش" for "شامبو"; `null` when it has a glyph or the name starts with no letter or digit (an emoji).
 */
data class TodayRing(
    val label: String,
    val count: Int,
    val target: Int,
    val theme: HabitTheme,
    val topic: HabitTopic,
    val done: Boolean,
    val description: String,
    val initial: String? = null,
)

/** A quiet line under the rings; [kind] picks its small icon. */
data class TodayDetail(val kind: Kind, val text: String) {
    enum class Kind { NEXT, EVENT, STREAK }
}

/** The next reminder: what and when. */
data class TodayCountdown(val label: String, val atEpochMillis: Long)

/**
 * Everything the "Today" notification shows. Shown to anyone on a locked screen, so it is written to be safe: it
 * never holds an event's name or a quit habit's name. Holds no "now", so equal data gives an equal summary and is
 * not posted again.
 *
 * @param text the one-line plain text (a screen reader, and a phone that cannot draw [rings]).
 * @param lines the expanded plain text, at most [TodaySummaryBuilder.MAX_LINES].
 * @param rings unfinished habits first, at most [TodaySummaryBuilder.MAX_RINGS] (one less when [moreRings] > 0).
 * @param moreRings habits that did not fit, shown as one "+N" ring; 0 = all fit.
 * @param nextShort beside the title when collapsed: "Next 8:40 PM"; `null` = no reminder left today.
 * @param details the quiet lines under the rings: next reminder, event, streak.
 * @param action "+1 glass" or "Asr prayed", for what is next; `null` = nothing to log right now.
 * @param day the local day it is about: a button pressed on an older one must not log on the new day.
 * @param refreshAtEpochMillis midnight, or sooner when something shown stops being true.
 */
data class TodaySummary(
    val title: String,
    val text: String,
    val lines: List<String>,
    val rings: List<TodayRing>,
    val moreRings: Int,
    val moreLabel: String,
    val nextShort: String?,
    val details: List<TodayDetail>,
    val countdown: TodayCountdown?,
    val action: NotificationAction?,
    val hideLabel: String,
    val day: Long,
    val refreshAtEpochMillis: Long,
    val digitStyle: DigitStyle,
)

/** What should be on screen for "Today". */
sealed interface TodayState {
    /** Not turned on, or nothing to say. */
    data object Off : TodayState

    /** The user dismissed it: it stays away until [refreshAtEpochMillis], the next midnight. */
    data class Hidden(val refreshAtEpochMillis: Long) : TodayState

    data class Showing(val summary: TodaySummary) : TodayState
}

/**
 * Puts [TodayState] on screen. Android: an ongoing notification (no foreground service, no Live Update).
 * iOS has no ongoing notification, so it is unsupported there and the UI does not offer it.
 */
interface TodayPresenter {
    val isSupported: Boolean get() = true

    fun show(state: TodayState)
}

object NoOpTodayPresenter : TodayPresenter {
    override val isSupported: Boolean get() = false
    override fun show(state: TodayState) = Unit
}

/** The words of "Today". Implemented by `Strings`. */
interface TodayCopy {
    fun todayTitle(done: Int, total: Int): String

    fun todayTitleNoHabits(): String

    fun todayWater(count: Int, target: Int): String

    fun todayPrayers(count: Int, target: Int): String

    fun todayHabit(name: String, count: Int, target: Int): String

    fun todayMore(count: Int): String

    /** Under the "+N" ring, for the habits that did not fit. */
    fun todayRingMore(): String

    /** Beside the title when collapsed: "Next 8:40 PM". */
    fun todayNextShort(minutesOfDay: Int): String

    fun todayNext(label: String, minutesOfDay: Int): String

    /** Timing only. [minutesOfDay] is set only for a timed event today. */
    fun todayEvent(daysAway: Long, minutesOfDay: Int?): String

    fun todayStreak(days: Long): String

    fun todayHide(): String

    fun todayActionPrayed(prayer: Prayer): String

    fun prayerName(prayer: Prayer): String

    fun reminderActionGlass(servingMl: Int): String
}

/** The wording for a resolved language ("en" / "ar"). */
fun interface TodayCopyProvider {
    fun forLanguage(language: String): TodayCopy
}

/**
 * Pure builder of the opt-in "Today" notification (owner decision 1, the one exception to "no summaries").
 * Progress uses the cards' own calculator; "next" is the next reminder that is really planned.
 *
 * The button is for what is next, but never lets the user log something that has not happened: a prayer is offered
 * only once it has started, and by name, because marking prayer N also marks the ones before it. So the first
 * unmarked prayer is the one offered.
 */
class TodaySummaryBuilder(
    private val days: DayCalculator,
    /** The card's glyph for a ring (`HabitTopicDetector.buildTopic`). */
    private val topicOf: (String) -> HabitTopic = { HabitTopic.OTHER_BUILD },
    private val copies: TodayCopyProvider,
) {

    private class Row(val habit: GoodHabit, val stats: GoodHabitStats, val strategy: ReminderStrategy) {
        val name: String = displayName(habit.name)
    }

    fun build(
        nowMillis: Long,
        language: String,
        settings: AppSettings,
        goodHabits: List<GoodHabitWithLogs>,
        quitHabits: List<HabitTracking>,
        events: List<Event>,
        reminders: List<PlannedNotification>,
        device: ReminderDeviceState,
    ): TodayState {
        if (!settings.todayNotification || !settings.notificationsEnabled) return TodayState.Off
        val today = days.dayIndexOf(nowMillis)
        val midnight = days.startOfDayMillis(today + 1)
        if (device.todayHiddenDay == today) return TodayState.Hidden(midnight)

        val copy = copies.forLanguage(language)
        // The habit sheet's "Show in Today notification": a habit taken out leaves no ring, line, next or button.
        val rows = goodHabits.filter { it.habit.id !in device.todayExcluded }.map {
            Row(
                habit = it.habit,
                stats = GoodHabitStatsCalculator.compute(it, today, days.dayIndexOf(it.habit.createdAtEpochMillis)),
                strategy = HabitReminderRules.strategyOf(it.habit),
            )
        }
        val event = events
            .filter { it.targetAtEpochMillis > nowMillis || (it.allDay && days.dayIndexOf(it.targetAtEpochMillis) == today) }
            .minByOrNull { it.targetAtEpochMillis }
        // The longest running streak, and only with the opt-in. Its habit's name is never read.
        val streakStart = if (settings.todayShowStreak) quitHabits.mapNotNull { it.tracking.activePeriodStartEpochMillis }.minOrNull() else null
        if (rows.isEmpty() && event == null && streakStart == null) return TodayState.Off

        val next = reminders
            .filter { it.kind == NotificationKind.GOOD_HABIT && it.triggerAtEpochMillis > nowMillis && it.targetId !in device.todayExcluded }
            .minByOrNull { it.triggerAtEpochMillis }
        val countdown = next?.let { item ->
            val prayer = item.actions.firstNotNullOfOrNull { it.prayerIndex }?.let(Prayer::ofIndex)
            val label = prayer?.let(copy::prayerName) ?: rows.firstOrNull { it.habit.id == item.targetId }?.name
            label?.let { TodayCountdown(it, item.triggerAtEpochMillis) }
        }

        val water = rows.firstOrNull { it.strategy == ReminderStrategy.WATER }
        val prayers = rows.firstOrNull { it.strategy == ReminderStrategy.PRAYER }
        // The collapsed line: water and prayer, else the first two habits, so it is never the title alone.
        val highlights = listOfNotNull(
            water?.let { copy.todayWater(it.stats.progressCount, it.stats.progressTarget) },
            prayers?.let { copy.todayPrayers(it.stats.progressCount, it.stats.progressTarget) },
        ).ifEmpty { rows.take(2).map { copy.todayHabit(it.name, it.stats.progressCount, it.stats.progressTarget) } }
        val nextLine = countdown?.let { copy.todayNext(it.label, minutesOfDay(it.atEpochMillis)) }
        val eventLine = event?.let {
            val away = days.dayIndexOf(it.targetAtEpochMillis) - today
            copy.todayEvent(away, if (away == 0L && !it.allDay) minutesOfDay(it.targetAtEpochMillis) else null)
        }
        val streakDays = streakStart?.let { (nowMillis - it).coerceAtLeast(0) / DayCalculator.MILLIS_PER_DAY }
        val streakLine = streakDays?.let(copy::todayStreak)
        // The title counts only what today asks for: a weekly habit on a rest day (or with its goal met) drops out.
        val counted = rows.filter { it.stats.countsToday }
        val settled = counted.count { it.stats.settledToday }

        val prayerTimes = if (prayers != null) device.location?.let { PrayerTimeCalculator.forDay(today, it) } else null
        val unmarked = prayers?.let { Prayer.ofIndex(it.stats.todayCount + 1) }
        val unmarkedStart = unmarked?.let { prayerTimes?.get(it) }
        val markPrayer = if (prayers != null && unmarked != null && unmarkedStart != null && unmarkedStart <= nowMillis) {
            NotificationAction(NotificationActionType.LOG_PRAYER, copy.todayActionPrayed(unmarked), prayers.habit.id, prayerIndex = unmarked.index)
        } else {
            null
        }
        val addGlass = water?.takeUnless { it.stats.doneToday }?.let {
            val serving = it.habit.water?.servingMl ?: WaterGoal.DEFAULT_SERVING_ML
            NotificationAction(NotificationActionType.LOG_ONE, copy.reminderActionGlass(serving), it.habit.id)
        }
        val action = if (next?.theme == HabitTheme.WATER) addGlass ?: markPrayer else markPrayer ?: addGlass

        val refreshAt = listOfNotNull(
            midnight,
            countdown?.let { it.atEpochMillis + COUNTDOWN_GRACE_MILLIS }, // else it would count below zero
            unmarkedStart?.takeIf { it > nowMillis }, // the "prayed" button appears
            event?.targetAtEpochMillis?.takeIf { it > nowMillis },
            streakStart?.let { it + ((streakDays ?: 0) + 1) * DayCalculator.MILLIS_PER_DAY },
        ).min()

        val shownRows = rows.take(MAX_HABIT_LINES)
        val lines = shownRows.map { copy.todayHabit(it.name, it.stats.progressCount, it.stats.progressTarget) } +
            listOfNotNull(
                (rows.size - shownRows.size).takeIf { it > 0 }?.let(copy::todayMore),
                nextLine,
                eventLine,
                streakLine,
            )
        // Unfinished first, so the eye lands on what is left; past MAX_RINGS the last ring says "+N".
        val ringRows = rows.sortedBy { it.stats.settledToday || !it.stats.countsToday }
        val ringCount = if (ringRows.size > MAX_RINGS) MAX_RINGS - 1 else ringRows.size
        val rings = ringRows.take(ringCount).map {
            TodayRing(
                label = it.name,
                count = it.stats.progressCount,
                target = it.stats.progressTarget,
                theme = it.habit.theme,
                topic = topicOf(it.habit.name),
                done = it.stats.settledToday,
                description = copy.todayHabit(it.name, it.stats.progressCount, it.stats.progressTarget),
            ).let { ring -> if (hasGlyph(ring)) ring else ring.copy(initial = initialOf(ring.label)) }
        }

        return TodayState.Showing(
            TodaySummary(
                title = if (counted.isEmpty()) copy.todayTitleNoHabits() else copy.todayTitle(settled, counted.size),
                text = (highlights + listOfNotNull(nextLine, eventLine, streakLine)).joinToString(" · "),
                lines = lines,
                rings = rings,
                moreRings = ringRows.size - ringCount,
                moreLabel = copy.todayRingMore(),
                nextShort = countdown?.let { copy.todayNextShort(minutesOfDay(it.atEpochMillis)) },
                details = listOfNotNull(
                    nextLine?.let { TodayDetail(TodayDetail.Kind.NEXT, it) },
                    eventLine?.let { TodayDetail(TodayDetail.Kind.EVENT, it) },
                    streakLine?.let { TodayDetail(TodayDetail.Kind.STREAK, it) },
                ),
                countdown = countdown,
                action = action,
                hideLabel = copy.todayHide(),
                day = today,
                refreshAtEpochMillis = refreshAt,
                digitStyle = settings.digitStyle,
            ),
        )
    }

    private fun minutesOfDay(epochMillis: Long): Int = (days.millisOfDay(epochMillis) / 60_000L).toInt()

    companion object {
        private const val MAX_HABIT_LINES = 4

        /** Two rows of four (owner decision 2026-12-03): a notification cannot scroll sideways. */
        const val MAX_RINGS = 8

        /** Habits, "+N more", next, event, streak: what still fits an expanded notification. */
        const val MAX_LINES = MAX_HABIT_LINES + 4

        private const val COUNTDOWN_GRACE_MILLIS = 60_000L
    }
}

/**
 * A name as "Today" shows it: trimmed, first letter capitalised ("dandruff shampoo" → "Dandruff shampoo"), the same
 * rule as the cards' `forDisplay` (which lives in presentation, out of the domain's reach).
 */
/** Water and prayer have their own glyph; so does every recognised topic. Mirrors the Android ring's glyph choice. */
internal fun hasGlyph(ring: TodayRing): Boolean =
    ring.theme == HabitTheme.WATER || ring.theme == HabitTheme.PRAYER ||
        (ring.topic != HabitTopic.OTHER_BUILD && ring.topic != HabitTopic.OTHER_QUIT)

/** The first character when it is a letter or digit, capitalised; `null` for an emoji or symbol. */
internal fun initialOf(label: String): String? =
    label.firstOrNull()?.takeIf { it.isLetterOrDigit() }?.titlecase()

internal fun displayName(name: String): String =
    name.trim().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
