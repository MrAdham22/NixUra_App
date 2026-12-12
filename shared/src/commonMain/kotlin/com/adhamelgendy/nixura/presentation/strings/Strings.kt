package com.adhamelgendy.nixura.presentation.strings

import com.adhamelgendy.nixura.domain.reward.CoinTier
import com.adhamelgendy.nixura.domain.reward.HabitKind

import com.adhamelgendy.nixura.domain.money.CostUnit
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.adhamelgendy.nixura.domain.model.EventCategory
import com.adhamelgendy.nixura.domain.reminder.HabitReminderCopy
import com.adhamelgendy.nixura.domain.reminder.Prayer
import com.adhamelgendy.nixura.domain.theme.HabitTheme
import com.adhamelgendy.nixura.domain.notification.LockScreenCopy
import com.adhamelgendy.nixura.domain.notification.TodayCopy
import com.adhamelgendy.nixura.domain.notification.copy.CopyTemplate
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopy
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyType
import com.adhamelgendy.nixura.presentation.util.formatClockMinutes

/**
 * All user-visible UI text. Defaults are English. To add a language, subclass it and override only
 * what differs (e.g. `object ArabicStrings : Strings() { override val navHome = "…" }`), then register
 * it in [availableLanguages] and [stringsFor]. Any member you do not override falls back to English.
 *
 * Why this is a plain class with body properties and NOT a `data class` with one constructor
 * parameter per string: with ~256 parameters the compiler generates a synthetic default-constructor
 * call with ~265 arguments for `Strings()`. D8 mis-encodes such a huge invoke and Android's verifier
 * rejects `StringsKt.<clinit>` with `VerifyError: expected N argument registers, method signature has
 * 11 or more`. Keep every new string as an `open val` in the body; never move them back into a
 * constructor.
 *
 * Note: the offline coach's habit knowledge base (domain/coach) is English-only for now.
 */
@Immutable
open class Strings : HabitReminderCopy, LockScreenCopy, TodayCopy, NotificationCopy {
    // Navigation
    open val navHome: String = "Home"
    open val navQuit: String = "Quit"
    open val navBuild: String = "Build"
    open val navEvents: String = "Events"
    open val navCoach: String = "Coach"

    // Common
    open val cancel: String = "Cancel"
    open val save: String = "Save"
    open val saveChanges: String = "Save changes"
    open val done: String = "Done"
    open val add: String = "Add"
    open val delete: String = "Delete"
    open val remove: String = "Remove"
    open val seeAll: String = "See all"
    open val reached: String = "Reached"
    open val habitNotFound: String = "This habit is no longer available."
    /**
     * An error message for the screen. Use cases and repositories fail with English messages (they are pure
     * Kotlin, with no access to the UI language); each language turns the ones it knows into its own words.
     */
    open fun errorText(message: String): String = message
    open val am: String = "AM"
    open val pm: String = "PM"
    open val pickerHour: String = "Hour"
    open val pickerMinute: String = "Minute"

    // Units
    open val unitDays: String = "days"
    open val unitHours: String = "hrs"
    open val unitMinutes: String = "min"
    open val unitSeconds: String = "sec"
    open val weekdayLetters: List<String> = listOf("M", "T", "W", "T", "F", "S", "S")
    open val weekdayShort: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    open val monthNames: List<String> = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )
    open val monthShort: List<String> = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    open val daysCount: (Int) -> String = { if (it == 1) "1 day" else "$it days" }
    /** A length in words, largest unit: "3 days", "5 hours", "12 minutes". */
    open fun durationWords(duration: kotlin.time.Duration): String = com.adhamelgendy.nixura.domain.coach.durationText(duration)
    /** Time left until something, rounded up to whole days once it is a day or more: 6 d 23 h reads "7 days", not "6 days". */
    fun untilWords(duration: kotlin.time.Duration): String {
        val day = kotlin.time.Duration.parse("1d")
        val rounded = if (duration >= day) day * ((duration.inWholeSeconds + day.inWholeSeconds - 1) / day.inWholeSeconds).toInt() else duration
        return durationWords(rounded)
    }
    /** A date in this language's order: "Tue, 20 Oct 2026", "20 Oct". [weekday] / [year] are null when not shown. */
    open fun dateText(weekday: String?, day: Int, month: String, year: Int?): String {
        val base = if (year != null) "$day $month $year" else "$day $month"
        return if (weekday != null) "$weekday, $base" else base
    }
    /** A time of day: "8:30 PM". */
    open fun clockText(hour12: Int, minute: String, suffix: String): String = "$hour12:$minute $suffix"
    /** "Tue, 20 Oct 2026 · 8:30 PM". */
    open fun dateTimeText(date: String, time: String): String = "$date · $time"
    /** The month above a calendar: "November 2026". */
    open fun monthYear(month: String, year: Int): String = "$month $year"

    // Onboarding

    // Home
    open val greetingMorning: String = "Good morning"
    open val greetingAfternoon: String = "Good afternoon"
    open val greetingEvening: String = "Good evening"
    open val greetingNight: String = "Up late"
    open val todaysFocus: String = "Today's focus"
    open val momentum: String = "Momentum"
    open val momentumDelta: (Int) -> String = { if (it >= 0) "+$it pts vs last week" else "$it pts vs last week" }
    open val quittingSection: String = "Quitting"
    open val buildingSection: String = "Building"
    open val nextEventSection: String = "Next event"

    // Bad habits
    open val badEyebrow: String = "Break free"
    open val badTitle: String = "Habits to quit"
    open val badSubtitle: String = "Your cards lighten as your streak grows."
    open val badEmptyTitle: String = "Nothing to quit yet"
    open val badEmptyBody: String = "Tell NixUra about a habit you want to leave behind and the counter starts right away."
    open val badAdd: String = "Add a habit to quit"
    open val statHabitsQuitting: String = "Quitting"
    open val statBestActive: String = "Best active streak"
    open val clearFor: String = "Clear for"
    open val longestLabel: (String) -> String = { "Longest streak $it" }
    open val longestYet: String = "Your longest streak yet"
    open fun moneySavedShort(amount: String): String = "$amount saved"
    open val cravingAction: String = "Craving? Talk it through"
    open val cravingShort: String = "Craving?"
    /** A counter read aloud by a screen reader: "3 days, 4 hours, 56 minutes, 12 seconds". */
    open fun counterSpoken(days: Long?, hours: Long?, minutes: Long?, seconds: Long?): String = listOfNotNull(
        days?.let { if (it == 1L) "1 day" else "$it days" },
        hours?.let { if (it == 1L) "1 hour" else "$it hours" },
        minutes?.let { if (it == 1L) "1 minute" else "$it minutes" },
        seconds?.let { if (it == 1L) "1 second" else "$it seconds" },
    ).joinToString(", ")
    open fun passedAgo(duration: String): String = "$duration ago"
    open val slipAction: String = "I slipped"
    open val cardMoreOptions: String = "More options"
    open fun cravingPrompt(habit: String): String = "I'm having a craving for $habit right now. Help me get through it."
    open val statNextWin: String = "Next win"
    open val statSaved: String = "Saved"
    open val infoNextWin: String = "Clear time adds up the current streaks of all your quit habits. Longest is the habit that has been clear the longest right now. Saved adds up your money trackers, in the same amounts as the cards."
    open val summaryClearTotal: String = "Clear time, all habits"
    open fun summaryLongest(habit: String, duration: String): String = "Longest: $habit · $duration"
    open val summaryLongestLabel: String = "Longest now"
    open fun nextWinLine(habit: String, left: String): String = "$habit · in $left"
    open fun nextMilestone(milestone: String, left: String): String = "Next: $milestone · $left"
    open fun stageOf(stage: Int, count: Int): String = "Stage $stage of $count"
    open fun milestoneName(days: Int): String = when {
        days == 1 -> "1 day"
        days < 7 -> "$days days"
        days == 7 -> "1 week"
        days < 30 && days % 7 == 0 -> "${days / 7} weeks"
        days == 30 -> "1 month"
        days < 365 && days % 30 == 0 -> "${days / 30} months"
        days == 180 -> "6 months"
        days == 365 -> "1 year"
        days % 365 == 0 -> "${days / 365} years"
        else -> "$days days"
    }
    /** Time left, short: "3d 20h", "5h 12m", "12m", "under 1m". */
    open fun timeLeftShort(days: Long, hours: Long, minutes: Long): String = when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m"
        else -> "under 1m"
    }

    // Bad habit form
    open val newBadHabit: String = "New habit to quit"
    open val editHabit: String = "Edit habit"
    open val habitNameLabel: String = "What do you want to stop?"
    open val goodHabitNameLabel: String = "What do you want to build?"
    open val habitNamePlaceholder: String = "e.g. Smoking, soda, late-night scrolling"
    open val coachUnderstood: String = "Your coach understood"
    open val firstMilestone: String = "First milestone"
    open val coachMoreAbout: String = "More about this"
    open val coachShowLess: String = "Show less"
    open fun alreadyTrackingQuit(name: String): String = "You're already tracking $name."
    open fun openHabitNamed(name: String): String = "Open $name"
    /** Screen-reader names of the card colour circles, in the order of the presets. */
    open val habitColorNames: List<String> = listOf("Rose", "Plum", "Orange", "Purple", "Teal", "Blue", "Green", "Gold")
    open fun cardColorOption(name: String): String = "Card color: $name"
    open val cardColor: String = "Card color"
    open val colorAuto: String = "Auto"
    open val cardColorHint: String = "Your card starts at a deep shade of this color and grows lighter day after day."
    open val shadeDayZero: String = "Day 0"
    open val shadeDayThirty: String = "Day 30+"
    open val lastTimeLabel: String = "When was the last time?"
    open val startNow: String = "Just now"
    open val startHourAgo: String = "1 hour ago"
    open val startYesterday: String = "Yesterday"
    open val startThreeDays: String = "3 days ago"
    open val startWeek: String = "1 week ago"
    open val startCustom: String = "Custom"
    open val lastTimeHint: String = "The counter starts from the moment you pick."
    open val startTracking: String = "Start tracking"
    /** The add button once a start time other than "Just now" is picked: "Start tracking · Counter starts yesterday". */
    open fun startTrackingFrom(choice: String): String = "Start tracking · Counter starts ${choice.replaceFirstChar { it.lowercase() }}"
    open val countingSince: String = "Counting since"
    open val quitDiscardTitle: String = "Discard this habit?"
    open val quitDiscardBody: String = "What you typed won't be saved."
    open val quitDiscardKeep: String = "Keep editing"
    open val quitDiscardConfirm: String = "Discard"

    // Bad habit detail
    open val nextShadeIn: (String) -> String = { "Next card shade in $it" }
    open val shadeMax: String = "Your card has reached its lightest shade."
    open val statCurrent: String = "Current streak"
    open val statBest: String = "Best streak"
    open val statRelapses: String = "Relapses"
    open val statTrackingSince: String = "Tracking since"
    open val coachNote: String = "Coach note"
    open val askCoach: String = "Talk to your coach"
    open val timelineTitle: String = "How your body & mind recover"
    open val timelineMilestones: String = "Milestones"
    open fun timelineReachedCount(reached: Int, total: Int): String = "$reached of $total reached"
    open val timelineUpNext: String = "Up next"
    open fun timelineIn(time: String): String = "in $time"
    open fun timelineAfter(time: String): String = "After $time"
    open val timelineAllReached: String = "Every milestone reached. Keep it going."
    open fun timelineShowEarlier(count: Int): String = if (count == 1) "Show 1 earlier milestone" else "Show $count earlier milestones"
    open val timelineHideEarlier: String = "Hide earlier milestones"
    open val timelineSeeAll: String = "See the full timeline"
    open val timelineShowLess: String = "Show less"
    open val recordBest: String = "Best"
    open fun statOutOf(done: Int, total: Int): String = "$done of $total"
    open val sinceYouStarted: String = "Since you started"
    open fun shareShowsIn(days: Int): String = "Shows in ${daysCount(days)}"
    open val calendarLessWater: String = "Less water"
    open val calendarMoreWater: String = "More water"
    open val recordSlips: String = "Slips"
    open val moveUp: String = "Move up"
    open val moveDown: String = "Move down"
    open val recordSince: String = "Since"
    open fun timelineEarlierCount(count: Int): String = "+$count"
    open val medicalDisclaimer: String = "General wellbeing information, not medical advice. Talk to a doctor about any health concerns."
    open val relapseHistory: String = "Relapse history"
    open fun slipsThisMonth(count: Int): String = when (count) { 0 -> "No slips this month"; 1 -> "1 slip this month"; else -> "$count slips this month" }
    open fun slipsOnDay(count: Int): String = if (count == 1) "1 slip" else "$count slips"
    open val slipLegend: String = "Day with a slip"
    open val slipDayHint: String = "Tap a marked day to see the time."
    open val recordRelapse: String = "Record relapse"
    open val relapseHint: String = "A slip is not failure. Recording it keeps your progress honest and restarts the counter."
    open val relapseConfirmTitle: String = "Record this slip?"
    open val relapseConfirmBody: String = "Being honest is part of getting better. Your counter starts again from now, and your longest streak stays in your history."
    open val relapseConfirmAction: String = "Yes, record it"

    // Support right after a slip (presentation/relapse)
    open val slipFeelingPrompt: String = "How are you feeling?"
    open fun slipFeeling(feeling: com.adhamelgendy.nixura.domain.relapse.SlipFeeling): String = when (feeling) {
        com.adhamelgendy.nixura.domain.relapse.SlipFeeling.SAD -> "Sad"
        com.adhamelgendy.nixura.domain.relapse.SlipFeeling.ANGRY -> "Angry"
        com.adhamelgendy.nixura.domain.relapse.SlipFeeling.ASHAMED -> "Ashamed"
        com.adhamelgendy.nixura.domain.relapse.SlipFeeling.TIRED -> "Tired"
        com.adhamelgendy.nixura.domain.relapse.SlipFeeling.HOPELESS -> "Hopeless"
        com.adhamelgendy.nixura.domain.relapse.SlipFeeling.OKAY -> "Okay"
    }
    open val slipTalk: String = "Talk it through"
    open val slipBreathe: String = "Breathe 1 min"
    open val slipImOkay: String = "I'm okay"
    /** What the coach chat receives when the user taps "Talk it through". */
    open fun slipTalkMessage(habit: String, feeling: com.adhamelgendy.nixura.domain.relapse.SlipFeeling?): String {
        val first = "I just slipped with $habit."
        return when (feeling) {
            null -> "$first Can you help me get back on track?"
            com.adhamelgendy.nixura.domain.relapse.SlipFeeling.OKAY -> "$first I feel okay, but I want to get back on track."
            else -> "$first I feel ${slipFeeling(feeling).lowercase()}. Can you help me?"
        }
    }
    open val breatheTitle: String = "Breathe with me"
    open val breatheIn: String = "Breathe in"
    open val breatheOut: String = "Breathe out"
    open val breatheHint: String = "In for 4, out for 6. Let your shoulders drop."
    open val breatheSkip: String = "Skip"
    open val breatheDoneTitle: String = "Well done"
    open val breatheDoneBody: String = "You slowed down instead of spiralling. That's real strength. What would help most now?"
    open val slipFailedTitle: String = "That didn't save"
    open val slipFailedBody: String = "Nothing changed. Try again in a moment."

    // ---- Agent 1: smart recognition ----
    open val looksGoodBanner: String = "This looks like a good habit. Add it to Build instead?"
    open val moveToBuild: String = "Add to Build"
    open val looksBadBanner: String = "This looks like a habit to quit. Track it as a quit habit instead?"
    open val moveToQuit: String = "Track as quit habit"
    open val didYouMean: (String) -> String = { "Did you mean \u201C$it\u201D?" }

    // Good habits
    open val goodEyebrow: String = "Replace the old"
    open val goodTitle: String = "Habits to build"
    open val goodSubtitle: String = "Small wins that take the old habit's place."
    open val goodEmptyTitle: String = "No good habits yet"
    open val goodEmptyBody: String = "Add something small — a glass of water, a short walk — and check in every day."
    open val goodAdd: String = "Add a good habit"
    open val newGoodHabit: String = "New good habit"
    /** Back on the good-habit form with changes not saved. */
    open val formDiscardTitle: String = "Discard your changes?"
    open val formDiscardBody: String = "What you set here won't be saved."
    open val formDiscardConfirm: String = "Discard"
    open val formKeepEditing: String = "Keep editing"
    open val goodNamePlaceholder: String = "e.g. Drink water, Morning walk"
    open val quickPicks: String = "Quick picks"
    open val goodSuggestions: List<Pair<String, Int>> = listOf(
        "Drink water" to 8,
        "Morning walk" to 1,
        "Workout" to 1,
        "Meditate" to 1,
        "Pray" to 5,
    )
    /** Shown on the stars of a five-a-day prayer habit. */
    open val prayerNames: List<String> = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
    open val prayerHint: String = "Set to the five daily prayers. Change the number whenever you like."
    open val dailyTarget: String = "Daily target"
    open val dailyTargetHint: String = "How many times counts as done for the day"
    open val addHabit: String = "Add habit"
    /** Under the disabled Add button while the name is empty. */
    open val giveNameFirst: String = "Give it a name first"
    open val todayLabel: String = "Today"
    open val habitsDoneToday: (Int, Int) -> String = { done, total -> "$done of $total done" }
    /** Screen-reader labels for a good-habit card's + and - buttons. */
    open val goodPlusA11y: (String) -> String = { name -> "Log one for $name" }
    open val goodMinusA11y: (String) -> String = { name -> "Remove one from $name" }
    open val todayProgress: (Int, Int) -> String = { count, target -> "$count / $target today" }
    open val streakDays: (Int) -> String = { if (it == 1) "1 day streak" else "$it day streak" }
    open val timesDoneTotal: (Int) -> String = { if (it == 1) "1 time in total" else "$it times in total" }
    open val goalReached: String = "Daily goal reached"
    open val timesToGo: (Int) -> String = { if (it == 1) "1 more to go" else "$it more to go" }
    open val statCurrentStreak: String = "Current streak"
    open val statBestStreak: String = "Best streak"
    open val statTotalTimes: String = "Times done"
    open val statDaysCompleted: String = "Days completed"
    open val last7Days: String = "Last 7 days"
    open val last30Days: String = "Last 30 days"
    open val calendarTitle: String = "Calendar"
    open val legendDone: String = "Done"
    open val legendPartial: String = "Partly"
    open val legendMissed: String = "Missed"
    open val editPastHint: String = "Forgot to log a day? Adjust it here."

    // Weekly good habits ("N days a week", Saturday to Friday)
    open val habitFrequency: String = "How often"
    open val frequencyDaily: String = "Every day"
    open val frequencyWeekly: String = "Days a week"
    open val weeklyTarget: String = "How many days"
    open val notDoneYet: String = "Not done yet"
    open val weeklyTargetHint: String = "Any days from Saturday to Friday. Each day counts once."
    open val weekProgress: (Int, Int) -> String = { done, goal -> "$done / $goal days this week" }
    open val weekGoalReached: String = "Weekly goal reached"
    open val daysToGoThisWeek: (Int) -> String = { if (it == 1) "1 more day this week" else "$it more days this week" }
    open val thisWeekLabel: String = "This week"
    open val last4Weeks: String = "Last 4 weeks"
    open val weeksCount: (Int) -> String = { if (it == 1) "1 week" else "$it weeks" }
    open val streakWeeks: (Int) -> String = { if (it == 1) "1 week streak" else "$it week streak" }
    open val streakStartToday: String = "Start a streak today"
    open fun alreadyTracking(name: String): String = "You already track “$name”."
    /** The duplicate strip on the good-habit form: go to the habit they have, or keep going (never blocks). */
    open fun openExistingHabit(name: String): String = "Open “$name”"
    open val addSecondCard: String = "Add a second card"
    open val streakStartWeek: String = "Start a streak this week"
    open val daysDoneTotal: (Int) -> String = { if (it == 1) "1 day in total" else "$it days in total" }
    open val statDaysDone: String = "Days done"
    open val statWeeksCompleted: String = "Weeks completed"
    open val infoCurrentStreakWeekly: String = "Weeks in a row you reached this habit's weekly goal. This week counts as soon as you reach it, and a missed week starts the count again."
    open val infoBestStreakWeekly: String = "The most weeks in a row you have ever reached the weekly goal."
    open val infoDaysDoneWeekly: String = "Every day you did this habit, all weeks added together. A day counts once."
    open val infoWeeksCompleted: String = "How many weeks you reached the full weekly goal."
    open val disciplineWaiting: String = "Your weekly habits count once this week's goal is met."

    // Events
    open val eventsEyebrow: String = "Look forward"
    open val eventsTitle: String = "Important events"
    open val eventsSubtitle: String = "Countdowns to what matters."
    open val eventsEmptyTitle: String = "No events yet"
    open val eventsEmptyBody: String = "Add a trip, a deadline or a celebration and watch the countdown."
    open val eventsAdd: String = "Add an event"
    open val upcoming: String = "Upcoming"
    open val pastEvents: String = "Past events"
    open val startsIn: String = "Starts in"
    open val passedSince: String = "Passed since"
    open val newEvent: String = "New event"
    open val editEvent: String = "Edit event"
    open val eventNameLabel: String = "Event name"
    open val eventNamePlaceholder: String = "e.g. Trip to Siwa"
    open val eventCategoryLabel: String = "Category"
    open val eventWhenLabel: String = "Date & time"
    open val eventPastWarning: String = "This moment has already passed — reminders won't be sent."
    open val remindMe: String = "Remind me"
    open val customReminder: String = "Custom reminder"
    open val reminderHint: String = "Pick as many reminders as you like. They arrive as notifications on this device."
    open val addOtherReminder: String = "Another time"
    open val addEvent: String = "Add event"
    open val deleteEvent: String = "Delete event"
    open val atEventTime: String = "At event time"

    // --- Event reminders: list, edit, remove, undo, permissions (Agent 1) ---
    open val remindersTitle: String = "Reminders"
    open val remindersEmpty: String = "No reminders yet. Add one to get a notification before this moment."
    open val addReminder: String = "Add reminder"
    open val editReminder: String = "Edit reminder"
    open val removeReminder: String = "Remove reminder"
    open val quickAdd: String = "Quick add"
    open val reminderFiresAt: (String) -> String = { "Notifies you on $it" }
    open val reminderPassed: String = "Already passed, it will not notify you"
    open val reminderRemoved: String = "Reminder removed"
    open val undo: String = "Undo"
    open val reminderUnitLabel: String = "How long before?"
    open val reminderDialogSave: String = "Save reminder"
    open val reminderNotificationsOff: String = "Notifications are off, so reminders cannot reach you."
    open val reminderOpenSettings: String = "Open settings"
    open val reminderExactOff: String = "Exact alarms are off, so reminders can arrive up to an hour late on some phones."
    open val reminderAllowExact: String = "Allow exact alarms"
    open val reminderSaveFailed: String = "Could not update the reminder. Please try again."
    open val reminderError: (com.adhamelgendy.nixura.domain.notification.ReminderError) -> String = {
        when (it) {
            com.adhamelgendy.nixura.domain.notification.ReminderError.NEGATIVE -> "Choose a time before the event."
            com.adhamelgendy.nixura.domain.notification.ReminderError.TOO_FAR_AHEAD -> "Reminders can be at most 365 days before the event."
            com.adhamelgendy.nixura.domain.notification.ReminderError.EVENT_PASSED -> "This event has already passed."
            com.adhamelgendy.nixura.domain.notification.ReminderError.IN_PAST -> "That reminder time has already passed. Choose a shorter lead time."
            com.adhamelgendy.nixura.domain.notification.ReminderError.DUPLICATE -> "You already have this reminder."
            com.adhamelgendy.nixura.domain.notification.ReminderError.TOO_MANY -> "An event can have at most 10 reminders."
        }
    }
    open val minutesBefore: (Int) -> String = { "$it min before" }
    open val hoursBefore: (Int) -> String = { if (it == 1) "1 hour before" else "$it hours before" }
    open val daysBefore: (Int) -> String = { if (it == 1) "1 day before" else "$it days before" }
    open val categoryLabel: (EventCategory) -> String = {
        when (it) {
            EventCategory.PERSONAL -> "Personal"
            EventCategory.TRAVEL -> "Travel"
            EventCategory.WORK -> "Work"
            EventCategory.HEALTH -> "Health"
            EventCategory.CELEBRATION -> "Celebration"
            EventCategory.OTHER -> "Other"
            EventCategory.EVENT -> "Event"
            EventCategory.BIRTHDAY -> "Birthday"
            EventCategory.TASK -> "Task"
            EventCategory.HOLIDAY -> "Holiday"
        }
    }

    // Coach
    open val coachEyebrow: String = "Your coach"
    open val coachTitle: String = "AI Coach"
    open val coachTitleOffline: String = "Coach"
    open val coachInputHint: String = "Ask for help, a plan or motivation…"
    open val coachOfflineNote: String = "Replies are generated on your device. Private, but not a substitute for professional care."
    open val coachPickHabit: String = "Choose a habit to talk about"

    // ---- Agent 4: what happens if I stop for ... ----
    open val coachQuickWhatHappens: String = "What happens if I stop for…"
    open val coachWhatHappensPrefix: String = "What happens if I stop for "
    open val stopExplorerTitle: String = "What happens if I stop for…"
    open val stopExplorerHint: String = "Pick a time or type your own. Timelines vary from person to person."
    open val stopExplorerNow: String = "My streak"
    open val stopExplorerChipLabels: List<String> = listOf("1h", "3h", "6h", "12h", "1d", "3d", "1w", "2w", "1mo")
    open val stopExplorerCustomPlaceholder: String = "e.g. 6 hours, 2 days, 3 weeks"
    open val stopExplorerShow: String = "Show"
    open val stopExplorerUnreadable: String = "I couldn't read that time. Try \"6 hours\" or \"2 days\" (up to 10 years)."
    open val stopExplorerHappeningLabel: String = "What is happening"
    open val stopExplorerNextLabel: String = "Coming next"
    open val stopExplorerNextIn: (String, String) -> String = { title, time -> "$title, about $time later" }
    open val stopExplorerNothingNext: String = "The main milestones on this timeline are behind you."
    open val stopExplorerTipsLabel: String = "If urges show up"
    open val stopExplorerSafetyLabel: String = "Important"

    // Profile
    open val profileTitle: String = "Profile"
    open val profileNoName: String = "Add your name"
    open val editProfile: String = "Edit profile"
    open val nameLabel: String = "Name"
    open val namePlaceholder: String = "What should we call you?"
    open val emailLabel: String = "Email"
    open val ageLabel: String = "Age"
    open val ageYears: (Int) -> String = { "$it years old" }
    open val genderLabel: String = "Gender"
    open val genderMale: String = "Male"
    open val genderFemale: String = "Female"
    open val profileSince: (String) -> String = { "Since $it" }
    open val profileLast30Days: String = "Last 30 days"
    open val statDaysWithApp: String = "Days with NixUra"
    open val infoDaysWithApp: String = "Counted from the day your first habit started, today included."
    open val yourProgress: String = "Your progress"
    open val profileTotals: String = "Totals"
    open val languageHint: String = "Applies right away. The layout turns right-to-left in Arabic."
    open val languageSystem: String = "System default"
    open val digitsTitle: String = "Digits"
    open val digitsHint: String = "How numbers are shown. Your saved data does not change."
    open val nightSkyTitle: String = "Night sky background"
    open val nightSkyHint: String = "Stars behind the app in the dark theme."
    open val glassNavTitle: String = "Glass nav bar"
    open val glassNavHint: String = "The bottom bar is frosted glass, with or without the night sky."
    open val digitsWestern: String = "123"
    open val digitsArabic: String = "١٢٣"
    open val rateAppTitle: String = "Rate NixUra"
    open val rateAppHint: String = "A quick rating in the store helps others find NixUra."
    open val privacyAndData: String = "Privacy and data"
    open val quitScoreTitle: String = "Breaking free"
    open val quitScoreBody: String = "How far you are toward 30 days clear, on average"
    open val disciplineScoreTitle: String = "Discipline"
    open val disciplineScoreBody: String = "Your good-habit completion over the last 7 days"
    open val noBadHabitsYet: String = "Add a habit to quit to see this score."
    open val noGoodHabitsYet: String = "Add a good habit to see this score."
    open val statClearDays: String = "Clear days"
    open val statCheckIns: String = "Check-ins"
    open val statHabitsTracked: String = "Habits tracked"
    open val nearestEvent: String = "Nearest event"
    open val noUpcomingEvents: String = "No upcoming events. Tap to add one."

    // Settings
    open val settingsTitle: String = "Settings"
    open val appearance: String = "Appearance"
    open val darkMode: String = "Dark"
    open val lightMode: String = "Light"
    open val language: String = "Language"
    open val notifications: String = "Notifications"
    open val notificationsToggle: String = "Reminders & coaching"
    open val notificationsHint: String = "Event reminders, streak milestones and a daily check-in."
    open val dailyCheckIn: String = "Daily check-in"
    open val dailyCheckInHint: String = "A short note from your coach"
    open val dataTitle: String = "Your data"
    open val dataBody: String = "Delete all your good and bad habits, events and coach chats."
    open val eraseData: String = "Erase all data"
    open val eraseTitle: String = "Erase everything?"
    open val eraseBody: String = "All your good and bad habits, events and coach chats will be permanently deleted, also from your account and other devices if you're signed in. Your account and settings stay."
    open val eraseConfirm: String = "Erase"
    open val about: String = "About"
    open val versionLabel: String = "Version 1.0"
    open val aboutBody: String = "NixUra helps you break bad habits, build good ones and stay on track for the moments that matter."

    // Home-screen widgets (Android) and their chooser screen
    open val widgetQuitCaption: String = "since your last slip"
    open val widgetDaysSuffix: String = "d"
    open val widgetNoQuitHabits: String = "No quit habits yet"
    open val widgetNoGoodHabits: String = "No good habits yet"
    open val widgetNoEvents: String = "No events yet"
    open val widgetTapToAdd: String = "Tap to add one"
    open val widgetTapToChoose: String = "Tap to choose one"
    open val widgetTapToChooseAnother: String = "Tap to choose another"
    open val widgetHabitRemoved: String = "Habit removed"
    open val widgetEventRemoved: String = "Event removed"
    open val widgetGoodDone: String = "Done for today"
    open val widgetGoodToGo: String = "to go"
    open val widgetAddOne: String = "Add one"
    open val widgetRemoveOne: String = "Remove one"
    open val widgetEventNext: String = "Next event"
    open val widgetEventUntil: String = "until"
    open val widgetEventSince: String = "since"
    open val widgetError: String = "Couldn't load"
    open val widgetTapToOpen: String = "Tap to open NixUra"
    open val widgetConfigTitleQuit: String = "Choose a quit habit"
    open val widgetConfigTitleGood: String = "Choose a good habit"
    open val widgetConfigTitleEvent: String = "Choose an event"
    open val widgetConfigNearestEvent: String = "Nearest upcoming event"
    open val widgetConfigEmptyQuit: String = "You have no quit habits yet. Add one in NixUra first, or place the widget now and tap it later."
    open val widgetConfigEmptyGood: String = "You have no good habits yet. Add one in NixUra first, or place the widget now and tap it later."
    open val widgetConfigPlaceAnyway: String = "Place widget anyway"
    open val widgetConfigCancel: String = "Cancel"
    open val widgetAddToHome: String = "Add to Home screen"
    open val widgetAddToHomeAsk: String = "Confirm in the dialog, then place the widget where you want it. You can resize and move it afterwards."
    open val widgetAddToHomeManual: String = "Your launcher can't add widgets from here. Long-press the Home screen, open Widgets and pick NixUra."
    open val widgetAddToHomeFailed: String = "Couldn't add the widget. Try long-pressing the Home screen and choosing NixUra under Widgets."
    open val widgetTitleQuit: String = "Quit"
    open val widgetTitleBuild: String = "Build"

    // ---- Accounts (Agent 2) ----
    /** The landing line is [landingTagline] followed by [landingFadingWords], which blow away as ash and come back. */
    open val landingTagline: String = "Let's Nix the"
    open val landingFadingWords: List<String> = listOf("bad", "Aura")
    open val landingBody: String = "Quit what drains you. Build what lifts you. Count down to what matters."
    open val landingGetStarted: String = "Create account"
    open val landingHaveAccount: String = "I already have an account"
    open val landingGuestNote: String = "Everything works offline. Your data stays on this phone."
    open val authCreateAccount: String = "Create account"
    open val authSignIn: String = "Sign in"
    open val authContinueOffline: String = "Continue as guest"
    open val authOfflineWarnTitle: String = "Continue as a guest?"
    open val authOfflineWarnBody: String = "As a guest the app works completely offline. Your data won't be saved to the cloud and can be lost if you uninstall the app, clear its data or lose your phone. You can sign in any time from your picture at the top of the app."
    open val authOfflineWarnConfirm: String = "Continue"
    open val authLeftoverTitle: String = "Your last session is still here"
    open val authLeftoverBody: String = "You were signed out, but that account's data is still on this phone. Sign in to keep it. A guest starts empty, so continuing removes it from this phone, including changes that were not uploaded yet."
    open val authLeftoverStartFresh: String = "Start empty"
    open val accountGuestName: String = "Guest"
    open val accountGuestBody: String = "Your data stays on this phone only"
    open val authRegisterTitle: String = "Create your account"
    open val authRegisterSubtitle: String = "We'll email you a link to confirm it's you."
    open val authEmailLabel: String = "Email"
    open val authPasswordLabel: String = "Password"
    open val authNewPasswordLabel: String = "New password"
    open val authCurrentPasswordLabel: String = "Current password"
    open val authPasswordHint: String = "At least 10 characters. A few random words work great."
    open val authShowPassword: String = "Show password"
    open val authHidePassword: String = "Hide password"
    open val authAgreeText: String = "By creating an account you agree to the"
    open val authSignInAgreeText: String = "By signing in you agree to the"
    // The AI coach comes with every account (owner decision 2026-12-03): this is where the user agrees to it.
    open val authAiNote: String = "Your account includes the AI coach: your coach messages, voice notes, habit names with their numbers, and event titles and dates are sent to online AI services to write replies. Never your name, email or account. AI can be wrong, and it is not a doctor."
    open val authTermsLink: String = "Terms of Use"
    open val authPrivacyLink: String = "Privacy Policy"
    open val authAnd: String = "and"
    open val authLoginTitle: String = "Welcome back"
    open val authLoginSubtitle: String = "Sign in to pick up where you left off."
    open val authForgotLink: String = "Forgot password?"
    open val authNewHere: String = "New here?"
    open val authHaveAccount: String = "Already have an account?"
    open val authVerifyTitle: String = "Check your email"
    open fun authVerifySubtitle(email: String): String = "We sent a link to $email. Tap it, then come back here: this screen moves on by itself."
    open val authVerifyButton: String = "I've confirmed it"
    open val authVerifyCheckSpam: String = "Nothing there? Check your spam folder."
    open val authResend: String = "Resend email"
    open fun authResendIn(seconds: Int): String = "Resend email in ${seconds}s"
    open val authLinkResent: String = "If that address can receive mail, a new link is on its way."
    open val authForgotTitle: String = "Reset your password"
    open val authForgotSubtitle: String = "Enter your email and we'll send you a link to choose a new password."
    open val authSendLink: String = "Send link"
    open val authForgotSentTitle: String = "Check your email"
    open fun authForgotSent(email: String): String = "If $email has an account, a link to choose a new password is on its way. Open it, set the new password, then sign in here."
    open val authOrDivider: String = "or"
    open val authContinueWithGoogle: String = "Continue with Google"
    open val authContinueWithFacebook: String = "Continue with Facebook"
    open val authBack: String = "Back"
    open val authStrengthWeak: String = "Weak"
    open val authStrengthFair: String = "Fair"
    open val authStrengthGood: String = "Good"
    open val authStrengthStrong: String = "Strong"
    open fun authStrengthLabel(level: String): String = "Password strength: $level"
    open val authEmailEmpty: String = "Enter your email."
    open val authEmailInvalid: String = "Enter a valid email address."
    open val authCodeIncomplete: String = "Enter all 6 digits."
    open val authPasswordRequired: String = "Enter your password."
    open val pwTooShort: String = "Use at least 10 characters."
    open val pwTooLong: String = "Use at most 128 characters."
    open val pwTooCommon: String = "That password is too common."
    open val pwSameAsEmail: String = "Don't use your email as your password."
    open val pwLowVariety: String = "Use a wider mix of characters."
    open val pwBreached: String = "This password appeared in a data breach. Choose another."
    open val pwSameAsCurrent: String = "Choose a password different from the current one."
    open val errInvalidCredentials: String = "Email or password is incorrect."
    open val errNotVerified: String = "Your email isn't confirmed yet. Tap the link we sent, then try again."
    open val errInvalidCode: String = "That link is wrong or has expired. Request a new one."
    open val errNotAvailable: String = "This way of signing in isn't available on this phone yet."
    open val errAccountExistsOther: String = "This email already has a NixUra account that signs in another way. Sign in that way instead."
    open val errEmailInUse: String = "This email already has a NixUra account. Sign in instead, with your password or with Google or Facebook if you used one."
    open val errRecentLogin: String = "For your safety, sign out, sign back in, then try again."
    open val usageStatsToggle: String = "Share anonymous usage stats"
    open fun errLocked(seconds: Int?): String =
        if (seconds == null) "Too many attempts. Try again later." else "Too many attempts. Try again in ${(seconds + 59) / 60} min."
    open val errRateLimited: String = "Too many requests. Please wait a moment."
    open val errNetwork: String = "Can't reach NixUra. Check your connection and try again."
    open val errServer: String = "Something went wrong on our side. Try again soon."
    open val errSessionExpired: String = "Your session ended. Please sign in again."
    open val errInvalidInput: String = "Please check the fields and try again."
    open val errUnknown: String = "Something went wrong. Please try again."
    open val accountTitle: String = "Account"
    open val accountSignedInAs: String = "Signed in as"
    open val accountSignedOutBody: String = "You're using NixUra on this device only. Create an account to sign in anywhere."
    open val accountSignOut: String = "Sign out"
    open val accountSignOutHint: String = "Removes this account's data from this phone."
    open val accountSecurity: String = "Sign-in and security"
    open val accountChangePasswordHint: String = "Other phones will need the new password."
    open val accountLegal: String = "Legal"
    open val legalPrivacyHint: String = "How NixUra handles your data."
    open val legalTermsHint: String = "The rules for using NixUra."
    open val accountDangerZone: String = "Danger zone"
    open val accountDeleteHint: String = "Permanently deletes your account."
    open val accountSignOutTitle: String = "Sign out?"
    open val accountSignOutBody: String = "We'll save your latest changes to your account, then remove your data from this phone. It all comes back when you sign in again."
    open val accountSignOutUnsavedTitle: String = "Some changes aren't saved"
    open val accountSignOutUnsavedBody: String = "We couldn't reach the server, so your latest changes aren't in your account yet. If you sign out now, they will be lost. Try again when you're online."
    open val accountSignOutAnyway: String = "Sign out anyway"
    open val syncTitle: String = "Cloud sync"
    open val syncNow: String = "Sync now"
    open val syncComingSoon: String = "Coming soon. For now your habits are saved on this phone."
    open val syncSavedOnPhone: String = "Saved on this phone"
    open val syncInProgress: String = "Syncing..."
    open val syncNeverYet: String = "Not synced yet"
    open val syncJustNow: String = "Synced just now"
    open fun syncMinutesAgo(minutes: Long): String = "Synced $minutes min ago"
    open fun syncHoursAgo(hours: Long): String = "Synced $hours h ago"
    open fun syncDaysAgo(days: Long): String = "Synced $days d ago"
    open fun syncOffline(since: String): String = "Offline. $since"
    open fun syncFailed(since: String): String = "Couldn't sync. $since"
    open val accountChangePassword: String = "Change password"
    open val accountDelete: String = "Delete account"
    open val accountEmailManaged: String = "Your email belongs to your account and can't be edited here."
    open val settingsAccountRow: String = "Account, sign-in and privacy"
    open val cpTitle: String = "Change password"
    open val cpButton: String = "Update password"
    open val cpDone: String = "Password updated. Your other devices were signed out."
    open val delTitle: String = "Delete account"
    open val delWarn: String = "This permanently deletes your NixUra account: its email, name and sign-in. Habits stored on this phone are not removed. This can't be undone."
    open val delNoPasswordHint: String = "Your account signs in with Google or Facebook, so no password is needed to confirm."
    open val delPasswordLabel: String = "Enter your password to confirm"
    open val delButton: String = "Delete my account"
    open val delConfirmTitle: String = "Delete your account?"
    open val delConfirmBody: String = "This cannot be undone."
    open val legalPrivacyTitle: String = "Privacy Policy"
    open val legalTermsTitle: String = "Terms of Use"
    /** Shown above the legal text in languages it is not translated into yet (empty in English). */
    open val legalEnglishOnly: String = ""
    open val legalDraftNotice: String = "Draft: the owner must fill in the bracketed details and have this reviewed before release."

    // Score and streak explanations
    open val scoreHowTitle: String = "How it's worked out"
    open val scoreRuleBreakingFree: String = "Each quit habit counts up to 100% over 30 clear days. A relapse starts that habit again. This score is the average of all of them."
    open val scoreRuleDiscipline: String = "For each good habit: how much of its target you reached. A daily habit looks at the last 7 days. A weekly habit looks at this week once its goal is met (or can no longer be met), and at last week until then. This score is the average of all of them."
    open val scoreRuleMomentum: String = "The average of Breaking free and Discipline. If you only track one kind of habit, it is that score."
    open val scoreTipBreakingFree: String = "Every clear hour moves this up."
    open val scoreTipDiscipline: String = "Reach today's targets to lift it. Days before a habit existed don't count against you, and a weekly habit only lowers it once its goal can no longer be met."
    open val scoreTipMomentum: String = "Tap Breaking free or Discipline on the dashboard to see each habit's share."
    open val infoCurrentStreak: String = "Days in a row you reached this habit's daily target. Today counts as soon as you reach it, and a missed day starts the count again."
    open val infoBestStreak: String = "The most days in a row you have ever reached the daily target."
    open val infoTotalTimes: String = "Every time you have logged this habit, all days added together."
    open val infoDaysCompleted: String = "How many days you reached the full daily target, out of the days since you started (today counts once it is done)."
    open val infoClearFor: String = "Time since your last relapse. It keeps counting by itself, and the card gets lighter as this grows: at 1, 3, 7, 14 and 30 days."
    open val infoBestQuit: String = "Your longest time clear on this habit. A relapse never erases it."
    open val infoRelapses: String = "How many relapses you recorded. They are part of your history and never lower your best."
    open val infoTrackingSince: String = "The day you started tracking this habit."
    open val infoClearDays: String = "Full days clear right now, added up across all your quit habits."
    open val infoBestAcross: String = "Your longest time clear on any quit habit."
    open val infoCheckIns: String = "Every time you logged a good habit, all added together."
    open val infoHabitsTracked: String = "Your quit habits and good habits together."
    open val infoBestActive: String = "The quit habit you've been clear on the longest right now."

    // Dashboard
    open val guestBannerTitle: String = "You're using NixUra as a guest"
    open val guestBannerBody: String = "Your data is only on this phone. Sign in to back it up."
    /** Read by screen readers while Home shows its loading placeholders. */
    open val homeLoading: String = "Loading your habits"
    open val homeStartTitle: String = "Start with one thing"
    open val homeStartQuit: String = "Something to quit"
    open val homeStartBuild: String = "A habit to build"
    open val homeStartEvent: String = "An event to count down to"
    open val homeThought: String = "Today's thought"
    open val homeThisWeek: String = "This week"
    open val momentumCaption: String = "Breaking free and Discipline together"

    // Custom habits

    // Coach
    open val coachWelcomeSubtitle: String = "Your private coach. It works offline."
    open val coachWelcomeSubtitleAi: String = "Real AI replies. Your name and email are never sent."
    open val coachStatBest: String = "Best right now"
    open val coachStatHabits: String = "Quitting"
    open val coachStatToday: String = "Done today"
    open val coachPickStart: String = "What do you need?"
    open val coachHistoryTitle: String = "Chats"
    open val coachHistoryEmpty: String = "Your past chats will show up here."
    open val coachNewChat: String = "New chat"
    open val coachUntitledChat: String = "New chat"
    open val coachDeleteChatTitle: String = "Delete this chat?"
    open val coachDeleteChatBody: String = "It will be removed from this phone. This cannot be undone."

    // Starter guide
    // ---- Intro, first-visit tips, Getting started (guide) ----
    open val guideSkip: String = "Skip"
    open val guideNext: String = "Next"
    open val guideExplore: String = "I'll look around first"
    open val introQuitTitle: String = "Quit what drains you"
    open val introQuitBody: String = "Add a habit you want to stop and a live counter starts. Its card begins dark as night and grows lighter the longer you stay clear, until it reaches the light and you are free of it. A slip restarts the counter, never your record."
    open val introBuildTitle: String = "Build what lifts you"
    open val introBuildBody: String = "Good habits fill up as you tap +: every day, or a few days a week. Events count down and remind you before they happen."
    open val introCoachTitle: String = "Help in the hard moment"
    open val introCoachBody: String = "Tap Craving? on a quit card, or open the coach from the bar. It never shames a slip. Sign in for the real AI coach; your name and email never reach the AI."
    open val introCoachBodySignedIn: String = "Tap Craving? on a quit card, or open the coach from the bar. It never shames a slip. You're signed in, so a real AI coach answers; your name and email never reach the AI."
    open val introRewardsTitle: String = "Every day clear earns something"
    open val introRewardsBody: String = "Stay clear of a quit habit and you collect Night Journey coins. Keep a good habit going and you earn Dawn Badges. The first comes after a single day, and each one after it is rarer. A slip never takes one away, and getting back up has a reward of its own. The rest are yours to find."
    open val rewardsTeaserMore: String = "More to find"
    open val helpOpenRewards: String = "Open your rewards"
    open val introSampleQuit: String = "Smoking"
    open val introSampleWater: String = "Drink water"
    open val introSampleWaterProgress: String = "5 of 8 cups today"
    open val introSampleGym: String = "Gym"
    open val introSampleGymProgress: String = "2 of 3 days this week"
    open val introSampleEvent: String = "Exam"
    open val introSampleEventWhen: String = "In 3 days, 14 hours"
    open val introSampleEventReminders: String = "Reminders: 1 day before · 2 hours before"
    open val introSampleCoach: String = "Cravings rise and pass in a few minutes. Want to breathe with me through this one?"
    open val introGuestTitle: String = "As a guest"
    open val introGuestBody: String = "Everything stays on this phone. A coach that works offline."
    open val introSignedTitle: String = "Signed in"
    open val introSignedBody: String = "Your habits are backed up. A real AI coach, a few messages a day."
    open val introLetsStart: String = "Let's start"
    open val introChooseTitle: String = "What do you want to change first?"
    open val introChooseBody: String = "Pick one. You can add the rest any time."
    open val introChooseQuit: String = "Quit something"
    open val introChooseQuitHint: String = "Smoking, scrolling, sugar…"
    open val introChooseBuild: String = "Build a habit"
    open val introChooseBuildHint: String = "Water, prayer, a walk…"
    open val introChooseEvent: String = "Count down to an event"
    open val introChooseEventHint: String = "A trip, an exam, a birthday"
    open val introChooseSay: String = "Just say it"
    open val introChooseSayHint: String = "Say what you want to quit, build or count down to, and AI adds it for you."
    open val introChooseSayGuestHint: String = "Say it in your own words and AI adds it for you. You'll need to sign in."
    open val introContinue: String = "Continue"
    open val tipGotIt: String = "Got it"
    open val tipScoresTitle: String = "Your scores"
    open val tipScoresBody: String = "The outer ring is Breaking free (staying clear), the inner one is Discipline (good habits), and Momentum in the middle is both together. Tap any of them to see how it's worked out."
    open val tipVoiceTitle: String = "Just say it"
    open val tipVoiceBody: String = "Tap here and tell NixUra what you want to quit, build or count down to. AI adds it once you check the list."
    open val tipVoiceGuestBody: String = "Tap here and say what you want to quit, build or count down to, and AI adds it. You'll need to sign in."
    open val tipQuitCardTitle: String = "Your quit card"
    open val tipQuitCardBody: String = "Tap it for your recovery timeline and money saved. Craving? opens the coach on this habit. Tap ⋯ or press and hold for I slipped, edit and delete."
    open val tipTimelineTitle: String = "Your recovery, step by step"
    open val tipTimelineBody: String = "Below is what changes in your body and mind as the days pass. Ticked steps are behind you; the glowing one is next."
    open val tipGoodCardTitle: String = "Your good-habit card"
    open val tipGoodCardBody: String = "Tap + each time you do it, and − if you tapped by mistake. The strip shows this week. Press and hold for reminders, edit and delete."
    open val tipCalendarTitle: String = "Fix any day"
    open val tipCalendarBody: String = "Tap a past day to correct its count. A stronger colour means more done that day."
    open val tipEventCardTitle: String = "Your countdown"
    open val tipEventCardBody: String = "It counts down live, and counts up once the date has passed. Tap it to add reminders; press and hold for more."
    open val tipCoachGuestTitle: String = "Your offline coach"
    open val tipCoachGuestBody: String = "It runs on your phone and knows each habit's timeline and tips. Sign in for the real AI coach, with 10 messages a day. Your name and email are never sent to it."
    open val tipCoachAiTitle: String = "Your AI coach"
    open val tipCoachAiBody: String = "A real AI answers, with 10 messages a day; the line under the title shows how many are left. It sees your habits' numbers, never your name or email."
    open val tipProfileTitle: String = "Your scores, explained"
    open val tipProfileBody: String = "Tap Breaking free or Discipline to see each habit's share in it."
    open val formTipQuit: String = "Type it any way, in English or Arabic: NixUra recognises the habit and brings its recovery timeline. Already stopped? Set when you last did it, and the counter starts from there."
    open val formTipGood: String = "Choose Every day with a target, or a few days a week. Log it with + on its card; you can fix any past day in its calendar."
    open val formTipEvent: String = "Add as many reminders as you like, from the presets or your own time. After the date, the card counts up."
    open val gsTitle: String = "Getting started"
    open fun gsCount(done: Int, total: Int): String = "$done of $total"
    open val gsHide: String = "Hide"
    open val gsQuit: String = "Start a quit counter"
    open val gsLogGood: String = "Log a good habit once"
    open val gsEvent: String = "Count down to an event"
    open val gsTimeline: String = "Open a card to see its timeline"
    open val gsSayIt: String = "Say what you want, and AI adds it"
    open val gsCoach: String = "Talk to your coach"
    open val gsWidget: String = "Put a counter on your home screen"

    // Long-press delete with undo
    open val deleteAction: String = "Delete"
    open fun deleteItemTitle(name: String): String = "Delete “$name”?"
    open val deleteBadHabitBody: String = "Its streak and every relapse you logged are removed. If you're signed in, it goes from your other devices too."
    open val deleteGoodHabitBody: String = "Every day you logged is removed. If you're signed in, it goes from your other devices too."
    open val deleteEventItemBody: String = "The countdown and its reminders are removed."
    open fun deletedItem(name: String): String = "“$name” deleted"

    // Money-saved tracker
    open val moneyTitle: String = "Money saved"
    open val moneyOptIn: String = "Track the money you save"
    open val moneyOptInBody: String = "Optional. Tell us what it cost you and watch the savings grow while you stay clear."
    open val moneyWhatExactly: String = "What exactly?"
    open val moneyWhatCigarettes: String = "Brand, e.g. Cleopatra (optional)"
    open val moneyWhatOther: String = "Which one, e.g. Pepsi (optional)"
    open val moneyBoughtAs: String = "Bought as"
    open val moneyCountBy: String = "Count per day in"
    open val moneyPerDay: String = "How many a day, on average?"
    open val moneyPacksPerDay: String = "Packs a day"
    open val moneyPerPack: String = "How many in one pack?"
    open val moneyPrice: String = "Price"
    open val moneyCurrency: String = "Currency"
    open val moneyRemove: String = "Stop tracking money"
    open val moneyInvalid: String = "Enter how many a day and the price, or turn the tracker off."
    open val moneySavedThisStreak: String = "Saved this streak"
    open val moneyDailyCost: String = "A normal day cost"
    open val moneyPerStreak: String = "Saved in each clean streak"
    open val moneyNow: String = "Now"
    open val moneyEdit: String = "Edit costs"
    open val moneyAddCta: String = "Add what it cost you to see the money you save."
    open fun moneyPricePer(unit: String): String = "Price per $unit"
    open fun moneyDailyCostLine(amount: String, perDay: String): String = "$amount a day ($perDay)"
    open fun moneyCardLine(amount: String, avoided: String): String = "$amount saved · $avoided"

    open fun costUnitName(unit: CostUnit, plural: Boolean): String = when (unit) {
        CostUnit.CIGARETTE -> if (plural) "cigarettes" else "cigarette"
        CostUnit.POD -> if (plural) "pods" else "pod"
        CostUnit.POUCH -> if (plural) "pouches" else "pouch"
        CostUnit.SESSION -> if (plural) "sessions" else "session"
        CostUnit.CUP -> if (plural) "cups" else "cup"
        CostUnit.CAN -> if (plural) "cans" else "can"
        CostUnit.BOTTLE -> if (plural) "bottles" else "bottle"
        CostUnit.DRINK -> if (plural) "drinks" else "drink"
        CostUnit.MEAL -> if (plural) "meals" else "meal"
    }

    /** "340 cigarettes not smoked", "21 cans not drunk". */
    open fun unitsAvoided(count: Long, unit: CostUnit): String {
        val verb = when (unit) {
            CostUnit.CIGARETTE -> "not smoked"
            CostUnit.CUP, CostUnit.CAN, CostUnit.BOTTLE, CostUnit.DRINK -> "not drunk"
            CostUnit.MEAL -> "not eaten"
            CostUnit.SESSION -> "skipped"
            CostUnit.POD, CostUnit.POUCH -> "not used"
        }
        return "$count ${costUnitName(unit, count != 1L)} $verb"
    }
    open val packWord: String = "pack"

    // Integrations (Google Calendar, Notion)
    open val integrationsTitle: String = "Calendars"
    open val systemMode: String = "Same as phone"
    open val integrationsRow: String = "Calendars"
    open val integrationsRowHint: String = "Import events from Google Calendar or Notion"
    open val integrationsIntro: String = "Linked events appear in Events with their countdown, and stay up to date. NixUra only reads them."
    open val integrationsNeedAccount: String = "Sign in to link a calendar. Guests use NixUra completely offline."
    open val googleCalendar: String = "Google Calendar"
    open val notion: String = "Notion"
    open val integrationConnect: String = "Connect"
    open val integrationReconnect: String = "Connect again"
    open val integrationDisconnect: String = "Disconnect"
    open val integrationSyncNow: String = "Sync now"
    open val integrationNotConnected: String = "Not connected"
    open fun integrationConnectedAs(label: String): String = if (label.isBlank()) "Connected" else "Connected · $label"
    open val integrationNeverSynced: String = "Not synced yet"
    open fun integrationSyncedAgo(ago: String): String = "Last synced $ago"
    open val integrationErrRevoked: String = "Access was removed or expired. Connect again to keep importing."
    open val integrationErrOffline: String = "You're offline. NixUra will try again later."
    open val integrationErrNotConfigured: String = "Pick what to import below."
    open val integrationErrFailed: String = "Couldn't sync this time. NixUra will try again later."
    open val googleNotAvailable: String = "Google Calendar isn't set up in this build yet."
    open val googleCancelled: String = "Google Calendar wasn't connected. Tap Connect to try again."
    open val googleDenied: String = "Google access wasn't granted."
    open val notionNotConnected: String = "Finish connecting Notion in your browser, then come back."
    open val googlePickCalendars: String = "What to import"
    open val googlePickHint: String = "Highlighted items are imported. Tap one to turn it on or off."
    open val googleFeedEvents: String = "Events"
    open val googleFeedBirthdays: String = "Birthdays"
    open val googleFeedTasks: String = "Tasks"
    open val googleFeedHolidays: String = "Holidays"
    open val notionPickDatabase: String = "Database to import"
    open val notionNoDatabases: String = "No databases shared yet. In Notion's connect page, share the database that holds your events."
    open val notionTitleProperty: String = "Event name from"
    open val notionDateProperty: String = "Event date from"
    open val notionNoDateProperty: String = "This database has no date property, so it can't be imported."
    open fun disconnectTitle(name: String): String = "Disconnect $name?"
    open val disconnectBody: String = "Events imported from it are removed from NixUra (on your other devices too). Nothing changes in the calendar itself."
    open fun importedFrom(name: String): String = "Imported from $name. Edit it there; your reminders here are kept."
    open val sourceGoogle: String = "Google"
    open val sourceNotion: String = "Notion"
    open val agoJustNow: String = "just now"
    open fun agoMinutes(n: Long): String = "$n min ago"
    open fun agoHours(n: Long): String = "$n h ago"
    open fun agoDays(n: Long): String = "$n d ago"

    // --- AI coach, progress cards and voice notes
    // The header already says "AI Coach"; the line under it says only what is new.
    open val coachModeAi: String = "Online"
    open fun coachModeAiLeft(left: Int): String = if (left == 1) "1 message left today" else "$left messages left today"
    open val coachModeGuest: String = "Offline · sign in for real AI replies"
    open val coachGuestAiTitle: String = "Get the AI coach"
    open val coachGuestAiBody: String = "Sign in for real AI replies and voice notes. The offline coach stays here for you either way."
    open val coachNoticeLimit: String = "You've used today's AI messages. The offline coach answers until tomorrow."
    open val coachNoticeResting: String = "The AI coach is resting right now, so the offline coach answered."
    open val coachNoticeOffline: String = "No internet, so the offline coach answered."
    open val voiceCardTitle: String = "Say it, I'll add it"
    open val voiceCardBody: String = "Tap and tell me the habits and events you want."
    open val voiceSignInTitle: String = "Voice notes need an account"
    open val voiceSignInBody: String = "Sign in to use the AI coach and add habits and events with your voice."
    open val voiceAllowMicTitle: String = "Allow the microphone"
    open val voiceAllowMicBody: String = "NixUra records only while this sheet is listening, and never keeps the recording."
    open val voiceAllowMic: String = "Allow microphone"
    open val voiceListening: String = "I'm listening…"
    open val voiceExample: String = "Try: “I want to stop smoking, drink 5 cups of water a day, and I have a meeting next Monday at 7 PM.”"
    open val voiceTapToStop: String = "Tap the button when you're done"
    open val voiceUnderstanding: String = "Understanding…"
    open val voiceUnderstandingHint: String = "Working out what to add. This takes a few seconds."
    open val voiceReviewTitle: String = "Here's what I understood"
    open val voiceSuggestTitle: String = "Add these for you?"
    open val voiceReviewHint: String = "Tap an item to leave it out, or the pencil to fix it. Nothing is added until you confirm."
    open val voiceEditItem: String = "Fix this item"
    open val voiceEditTitle: String = "Fix what I got wrong"
    open val voiceEditHint: String = "Change anything I misheard. Nothing is added until you confirm the list."
    open val voiceEditKind: String = "Type"
    open val voiceEditKeep: String = "Keep changes"
    open val voiceNeedsFix: String = "Needs a fix before it can be added"
    open val voiceProblemName: String = "Give it a name."
    open fun voiceProblemNameTooLong(max: Int): String = "Keep the name to $max characters or fewer."
    open val voiceProblemDailyTarget: String = "Pick 1 to 99 times a day."
    open val voiceProblemDaysAWeek: String = "Pick 1 to 7 days a week."
    open val voiceProblemBadDate: String = "That date doesn't exist. Pick another one."
    open val voiceProblemPast: String = "This moment has already passed. Pick a time in the future."
    open fun voiceAdd(count: Int): String = if (count == 1) "Add 1 item" else "Add $count items"
    open fun voiceDoneTitle(added: Int): String = if (added == 1) "1 item added" else "$added items added"
    open val voiceDoneBody: String = "Counters and countdowns have started."
    open fun voiceDoneFailed(failed: Int): String = if (failed == 1) "1 item couldn't be added." else "$failed items couldn't be added."
    open val voiceRecordAnother: String = "Record another"
    open val voiceTryAgain: String = "Try again"
    open val voiceFailTitle: String = "That didn't work"
    open val voiceFailMic: String = "The microphone couldn't be opened. Close other apps that use it and try again."
    open val voiceFailNothingHeard: String = "I couldn't hear anything. Hold the phone a little closer and try again."
    open val voiceFailNothingToAdd: String = "I heard you, but found no habit or event to add. Try saying what you want to stop, start or attend."
    open val voiceFailLimit: String = "You've used today's voice notes. They come back tomorrow."
    open val voiceFailResting: String = "The AI is resting right now. Try again in a little while."
    open val voiceFailOffline: String = "No internet connection. Voice notes need to be online."
    open val actionQuit: String = "Quit"
    open val actionQuitDetail: String = "The counter starts now"
    open val actionBuild: String = "Build"
    open fun actionTimesADay(count: Int): String = if (count == 1) "Every day" else "$count times a day"
    open fun actionDaysAWeek(count: Int): String = if (count == 1) "1 day a week" else "$count days a week"

    /** A voice note's reminder request, on its review card: "Reminders every 3 h, 9:00 AM to 9:00 PM". */
    open fun actionReminderEvery(hours: Int, from: String, until: String): String = "Reminders every $hours h, $from to $until"
    open fun actionReminderWindow(from: String, until: String): String = "Reminders $from to $until"
    /** Voice review card, set times: "4 reminders · 9:00 AM, 1:00 PM, 5:00 PM, 9:00 PM". */
    open fun actionReminderTimes(count: Int, times: String): String = (if (count == 1) "1 reminder" else "$count reminders") + " · $times"
    open fun actionReminderBefore(leads: String): String = "Reminder: $leads"
    open val actionEvent: String = "Event"
    open val visualQuitEyebrow: String = "Quitting"
    open val visualGoodEyebrow: String = "Building"
    open fun visualToGoal(days: Int): String = if (days == 1) "to 1 day" else "to $days days"
    open val visualClean: String = "clean and counting"
    open fun visualBest(time: String): String = "Best streak: $time"
    open fun visualRelapses(count: Int): String = if (count == 1) "1 relapse" else "$count relapses"
    open val visualToday: String = "today"
    open val visualThisWeek: String = "this week"
    open fun visualStreakDays(days: Int): String = if (days == 1) "1 day streak · last 7 days" else "$days day streak · last 7 days"
    open fun visualStreakWeeks(weeks: Int): String = if (weeks == 1) "1 week streak · last 7 days" else "$weeks week streak · last 7 days"
    open val visualOverviewTitle: String = "Your progress"
    open val visualWeek: String = "this week"
    open val visualLongestClean: String = "Longest clean streak"
    open val visualQuitting: String = "Habits you're quitting"
    open val visualDoneToday: String = "Good habits done today"

    // ---- Session 2 (Add/Edit form: theme animations, water goal section). Only Session 2 adds lines here. ----
    open val waterGoalTitle: String = "Daily water goal"
    open val waterGoalHint: String = "Set it in liters or cups. Switching never changes the goal."
    open val waterUnitLiters: String = "Liters"
    open val waterUnitCups: String = "Cups"
    open fun waterLiters(amount: String): String = "$amount L"
    /** [amount] may have a decimal ("6.7"); [wholeCups] picks the plural form. */
    open fun waterCups(amount: String, wholeCups: Int): String = if (amount == "1") "1 cup" else "$amount cups"
    open val waterCupSize: String = "Cup size"
    open val waterCupSizeHint: String = "Each tap on the card adds one cup."
    open fun waterMl(ml: Int): String = "$ml ml"
    open fun waterGoalSummary(cups: Int, servingMl: Int): String =
        if (cups == 1) "1 cup of $servingMl ml a day" else "$cups cups of $servingMl ml a day"
    open val waterCupSizeChanged: String = "Days you already logged will be counted with the new cup size."
    open val waterGoalPerDay: String = "Per day"
    open val waterGoalDecrease: String = "Lower the goal"
    open val waterGoalIncrease: String = "Raise the goal"

    // ---- end of Session 2 ----

    // ---- Session 3 (details, calendar, cards: theme colours, water progress). Only Session 3 adds lines here. ----
    /** Water progress: "1.2 / 2 L". Amounts arrive already formatted. */
    open val waterProgressLiters: (String, String) -> String = { drunk, goal -> "$drunk / $goal L" }
    /** Water progress: "5 / 8 cups". The Int is the goal rounded, to pick the plural. */
    open val waterProgressCups: (String, String, Int) -> String = { drunk, goal, n -> "$drunk / $goal ${if (n == 1) "cup" else "cups"}" }
    open val waterLeftLiters: (String) -> String = { "$it L to go" }
    open val waterLeftCups: (String, Int) -> String = { amount, n -> "$amount ${if (n == 1) "cup" else "cups"} to go" }
    /** Quick add of one serving when the goal is shown in cups. */
    open val waterAddCup: String = "+1 cup"
    /** Quick add of one serving when the goal is shown in litres: "+250 ml". */
    open val waterAddMl: (Int) -> String = { "+$it ml" }
    open val waterAddA11y: (Int) -> String = { "Add a cup of $it ml" }
    open val calendarLess: String = "Less"
    open val calendarMore: String = "More"
    open val calendarLegendA11y: String = "Colour shows how much of each day was done, from less to more"

    // ---- end of Session 3 ----

    // ---- UX A2: screens opened by the launcher shortcuts (Don't delete, Bugs, Help). ----
    // "Don't delete NixUra!": funny, light guilt (owner decision 5, confirmed again 2026-11-21); playful, never
    // shaming, and the uninstall button is never hidden or smaller than the others.
    open val keepTitle: String = "Don't delete NixUra!"
    open val keepHeadline: String = "Wait… are you breaking up with me? 🥺"
    open val keepIntro: String = "Was it something I said? Something I counted?"
    /** Longest streak running now: name of the habit and whole days. */
    open fun keepStreak(habit: String, days: Long): String =
        if (days < 1) "Your “$habit” counter just started and it's already asking where you're going."
        else "Your $days-day “$habit” streak just asked if it did something wrong."
    /** The water habit's daily goal in cups. */
    open fun keepWater(glasses: Int): String =
        "The water glasses are already crying. Literally. That's ${if (glasses == 1) "1 glass" else "$glasses glasses"} of tears. 💧"
    open fun keepTracking(habits: Int): String =
        if (habits == 1) "Your habit is pretending it's fine. It's not fine." else "Your $habits habits are huddled together, pretending they're fine."
    open val keepNoProgress: String = "Your future streaks are already sad about this."
    open val keepGuestNote: String =
        "Also, you're a guest, so your habits live only on this phone. If I go, they come with me. 💔"
    open val keepSignedInNote: String = "Your progress is safe in your account. It'll wait for you. Like I would."
    open val keepCanChange: String = "Tell me what went wrong. I can change. (I'm an app. I really can, with an update.)"
    open val keepBack: String = "Fine, I'll stay"
    open val keepFeedback: String = "Tell me what's wrong"
    open val keepUninstall: String = "Uninstall anyway"
    open val keepUninstallNote: String = "No hard feelings. Mostly."
    open val keepSettingsFailed: String = "Couldn't open the app's system page. You can uninstall NixUra from your phone's Settings → Apps."

    // "Bugs or issues?"
    open val bugTitle: String = "Report a problem"
    open val bugIntro: String = "Tell me what went wrong. Plain words are perfect."
    open val bugCategoryLabel: String = "What kind of problem? (optional)"
    open fun bugCategory(category: com.adhamelgendy.nixura.domain.support.BugCategory): String = when (category) {
        com.adhamelgendy.nixura.domain.support.BugCategory.CRASH -> "It closed or froze"
        com.adhamelgendy.nixura.domain.support.BugCategory.WRONG_DATA -> "Wrong numbers"
        com.adhamelgendy.nixura.domain.support.BugCategory.LOOKS_WRONG -> "Looks wrong"
        com.adhamelgendy.nixura.domain.support.BugCategory.NOTIFICATIONS -> "Reminders"
        com.adhamelgendy.nixura.domain.support.BugCategory.IDEA -> "An idea"
        com.adhamelgendy.nixura.domain.support.BugCategory.OTHER -> "Something else"
    }
    open val bugMessageLabel: String = "What happened?"
    open val bugMessagePlaceholder: String = "For example: the water card didn't fill after I tapped +1"
    open val bugStepsLabel: String = "How can I see it happen? (optional)"
    open val bugStepsPlaceholder: String = "1. Open…  2. Tap…  3. Then…"
    open val bugPrivacyNote: String =
        "Your app version, phone model and system version are added. Never your name, email or habits."
    open val bugSignedInNote: String = "It's sent by email, and a copy is saved with your account so I can follow up."
    open val bugGuestNote: String = "As a guest, your report goes by email only: NixUra stays offline."
    open val bugSend: String = "Send report"
    open val bugEmpty: String = "Write a few words about the problem first."
    open fun bugTooShort(min: Int): String = "A little more detail, please (at least $min letters)."
    open fun bugTooLong(max: Int): String = "That's a lot! Please keep it under $max characters."
    open val bugSentTitle: String = "Thank you! 💛"
    open val bugSentSaved: String = "Your report is saved."
    open val bugSentOffline: String = "You seem to be offline, so the saved copy didn't go. The email will."
    open val bugSentFailed: String = "The saved copy didn't go through, but the email will."
    open val bugSentEmailOpened: String = "Your email app is open with everything filled in. Just press Send there."
    open fun bugSentNoEmailApp(address: String): String = "No email app found on this phone. You can write to $address."
    open val bugDone: String = "Back to the app"

    // "Need help?"
    open val helpTitle: String = "How NixUra works"
    open val helpIntro: String = "Every part of the app in short topics. Search, or tap a topic."
    open val helpSettingsHint: String = "Every part of the app, explained. You can replay the intro there."
    open val helpSearchPlaceholder: String = "Search, e.g. slip, widget, water"
    open val helpNoResults: String = "Nothing found. Try another word."
    open val helpQuickAnswers: String = "Quick answers"
    open val helpSeeAgain: String = "See it again"
    open val helpReplayIntro: String = "Replay the intro"
    open val helpShowTipsAgain: String = "Show the screen tips again"
    open val helpTipsReset: String = "Done: each screen shows its tips again"
    open val helpShowChecklist: String = "Show the Getting started card"
    open val helpShowMe: String = "Show me in the app"
    open val helpOpenSettings: String = "Open Settings"
    open val helpOpenAccount: String = "Open Account"
    open val helpStageStart: String = "Start"
    open val helpTopics: List<HelpTopicText> = listOf(
        HelpTopicText(
            HelpTopicId.QUIT, "Quitting a habit", "The live counter, the card that lightens, cravings and slips.",
            "smoking stop relapse slip craving counter streak colour color money saved hide name milestone timeline",
            listOf(
                HelpSection("Adding one", "On the Quit tab, tap +. Type the habit any way you like, in English or Arabic: NixUra recognises it and brings its recovery timeline and tips. Already stopped? Say when you last did it, and the counter starts from then."),
                HelpSection("The live counter", "Days, hours, minutes and seconds since your last slip. Under it you see the next milestone (1, 3, 7, 14, 30, 60, 90, 180 and 365 days, then every year) and how long until you reach it."),
                HelpSection("Why the card gets lighter", "The card's colour comes from your current streak: dark at the start, lighter at 1, 3, 7, 14 and 30 days. Prefer your own colour? Edit the habit and pick one; it starts dark and ends light too."),
                HelpSection("In a hard moment", "Tap Craving? on the card. The coach opens on that habit, ready to help you through the next few minutes."),
                HelpSection("If you slip", "Tap ⋯ on the card, or press and hold it, and choose I slipped. The counter starts again, but your longest streak and your history stay. A short support sheet offers to talk it through or breathe for a minute."),
                HelpSection("The analysis screen", "Tap a card to see how your body and mind recover, what happens if you stop for a given time, your past streaks and, for things you buy, the money you've saved."),
                HelpSection("Keeping it private", "Turn on Hide name outside the app when you add or edit a habit: notifications and widgets then show the numbers without the name."),
            ),
        ),
        HelpTopicText(
            HelpTopicId.BUILD, "Building a habit", "Daily targets, days a week, logging and fixing a day.",
            "good habit water prayer workout gym target weekly days calendar reminder log streak",
            listOf(
                HelpSection("Every day or a few days a week", "A daily habit has a target, like 8 cups of water or 5 prayers. A weekly one asks for some days a week, like the gym 3 days a week, and its streak counts in weeks."),
                HelpSection("Logging", "Tap + on its card on Home or the Build tab; − takes one back. The card fills as you go and turns solid when you reach the target."),
                HelpSection("Fixing a day", "Open the habit and tap any past day in its calendar to correct it."),
                HelpSection("Water and prayer", "Water habits have a daily goal in litres or cups. A prayer habit counts the five daily prayers on its own golden card."),
                HelpSection("Reminders", "Press and hold a habit's card and choose Reminders to be nudged at the times you pick."),
            ),
        ),
        HelpTopicText(
            HelpTopicId.EVENTS, "Events and reminders", "Countdowns, several reminders, and events from your calendar.",
            "event countdown reminder google calendar notion date birthday exam",
            listOf(
                HelpSection("Counting down", "Add an event with a date and time. Its card counts down live, and counts up once the date has passed."),
                HelpSection("Reminders", "Each event can have several reminders: pick a preset or set your own time before it."),
                HelpSection("From your calendar", "In Settings, under Calendars, you can link Google Calendar or Notion. Imported events show a small badge; change their title and date in the calendar they came from."),
            ),
        ),
        HelpTopicText(
            HelpTopicId.HOME, "Home and your scores", "Breaking free, Discipline, Momentum and what Home shows.",
            "score rings momentum dashboard discipline breaking free profile progress",
            listOf(
                HelpSection("Breaking free", "How far you are toward 30 days clear, on average across your quit habits."),
                HelpSection("Discipline", "How much of your good-habit targets you reached over the last 7 days."),
                HelpSection("Momentum", "The average of the two, in the middle of the rings. Tap any ring on Home, or the scores in Profile, to see how each was worked out, habit by habit."),
                HelpSection("What else is on Home", "Today's good habits in one tap, your quit counters, the next event and a short thought from your coach."),
            ),
        ),
        HelpTopicText(
            HelpTopicId.SAY_IT, "Say it, and it's added", "Tell NixUra in your own words; AI adds the habits and events.",
            "voice microphone mic speak talk ai add record",
            listOf(
                HelpSection("How it works", "Tap the microphone card on Home and say what you want, for example: “I want to stop smoking, drink 8 cups of water a day, and I have an exam next Monday at 9.” AI understands it and lists what it will add."),
                HelpSection("You decide", "Nothing is added until you check the list. Untick anything you don't want, or tap the pencil to fix a detail. The coach can suggest things to add in a chat too, with the same list."),
                HelpSection("Who can use it", "It needs an account, because the AI runs online. You get 2 voice notes a day. Your name and email are never sent to the AI."),
            ),
        ),
        HelpTopicText(
            HelpTopicId.COACH, "Your coach", "Help with cravings, slips and plans, offline or with AI.",
            "coach ai chat craving offline private limit messages history",
            listOf(
                HelpSection("The offline coach", "As a guest, a coach that runs on your phone answers. It knows each habit's recovery timeline and tips, and works with no internet."),
                HelpSection("The AI coach", "Signed in, a real AI coach answers, with 10 messages a day. It sees your habits' numbers, never your name, email or account."),
                HelpSection("Today's focus", "Tap the focus strip at the top of a chat to choose which quit habit to talk about."),
                HelpSection("Your chats", "Chats are kept on this phone. Open the history to continue or delete one, or start a new chat."),
                HelpSection("If things feel too heavy", "If you write that you are in danger, the coach always answers with a support message, even offline."),
            ),
        ),
        HelpTopicText(
            HelpTopicId.REWARDS, "Rewards", "Night Journey coins and Dawn Badges, and how you earn them.",
            "rewards reward coin coins badge badges night journey dawn earn streak milestone comeback record collect",
            listOf(
                HelpSection("How you earn them", "Every quit habit earns Night Journey coins while you stay clear, and every good habit earns Dawn Badges while you keep it going. The first comes after one day, and each one after that takes longer. A habit you plan by the week counts in weeks."),
                HelpSection("When one arrives", "A new reward pops up on the corner of your progress card on Home. Tap it to open your rewards and watch it arrive. You can open them any time from Profile, under Rewards."),
                HelpSection("After a slip", "Nothing you earned is ever taken away; only the counter starts again. Getting back up earns something of its own, and so does going further than ever."),
                HelpSection("The rest is a surprise", "Each habit shows only its next reward. What the others look like, and what they are called, you find out by getting there."),
            ),
        ),
        HelpTopicText(
            HelpTopicId.NOTIFICATIONS, "Notifications and lock screen", "Reminders, milestones, the daily check-in and Today.",
            "notification reminder check-in lock screen today battery alarm permission",
            listOf(
                HelpSection("What NixUra sends", "Event reminders, good-habit reminders, milestone notes and one daily check-in at a time you choose in Settings."),
                HelpSection("Asked only when needed", "NixUra asks for notification permission when you turn on something that needs it, never when the app opens."),
                HelpSection("Today on the lock screen (Android)", "An optional, silent card with today's progress, the next reminder and the nearest event. It never shows a quit habit's name."),
                HelpSection("If reminders don't arrive", "Some phones stop apps to save battery. In your phone's battery settings, let NixUra run without restrictions."),
            ),
        ),
        HelpTopicText(
            HelpTopicId.WIDGETS, "Widgets and shortcuts", "Your counters on the home screen.",
            "widget home screen shortcut launcher icon",
            listOf(
                HelpSection("Widgets (Android)", "Three widgets: a quit counter, a quick log for a good habit with + and −, and an events countdown. Open a habit or an event and tap Add to Home screen, or add them from your launcher's widget list."),
                HelpSection("Shortcuts", "Press and hold the NixUra icon for quick ways to the coach, this help and reporting a problem."),
                HelpSection("On iPhone", "Widgets are not available on iPhone yet."),
            ),
        ),
        HelpTopicText(
            HelpTopicId.ACCOUNT, "Account, sync and privacy", "Guest or signed in, backups, usage stats and deleting data.",
            "account sign in guest sync backup privacy delete erase data analytics stats google facebook email",
            listOf(
                HelpSection("As a guest", "Everything stays on this phone and NixUra stays offline. Deleting the app deletes your data."),
                HelpSection("With an account", "Sign in with email, Google or Facebook. Your habits are backed up and come back on a new phone, and you get the AI coach and voice notes."),
                HelpSection("Usage stats", "NixUra counts which screens are opened and a few main actions, never names, notes or chats. You can turn this off under Privacy in Settings."),
                HelpSection("Deleting", "Erase all data in Settings removes your habits, events and chats. Delete account, under Account, removes the account itself."),
            ),
        ),
        HelpTopicText(
            HelpTopicId.LANGUAGE, "Language and look", "Arabic or English, digits, dark or light.",
            "language arabic english digits numbers dark light theme rtl",
            listOf(
                HelpSection("Language", "In Settings, under Appearance: System default, English or العربية. Arabic turns the whole app right to left."),
                HelpSection("Digits", "Choose 123 or ١٢٣ for how numbers are shown."),
                HelpSection("Dark or light", "NixUra is dark by default. Switch to light, or follow your phone, in Appearance."),
            ),
        ),
    )
    open val helpFaq: List<FaqItem> = listOf(
        FaqItem(
            "How do I add a habit?",
            "Use the Quit tab for habits you want to stop and the Build tab for good ones. Tap +, type a name (any " +
                "language, typos are fine) and save. A quit habit starts counting right away; you can also say when you last did it.",
        ),
        FaqItem(
            "I slipped. What now?",
            "It happens. Open the quit card's ⋯ menu (or long-press the card) and choose “I slipped”. The counter starts " +
                "again, your longest streak is kept, and the Coach can help you plan the next one.",
        ),
        FaqItem(
            "How do I log a good habit?",
            "Tap + on its card on Home or the Build tab, or on its home-screen widget. Tapped by mistake? Tap −, or open " +
                "the habit and tap any past day in the calendar to correct it.",
        ),
        FaqItem(
            "How do I put a habit on my home screen?",
            "On Android, open a habit or an event and tap “Add to Home screen”, or long-press an empty spot on your home " +
                "screen and pick NixUra under Widgets. There's a quit counter, a quick log for good habits and an events countdown.",
        ),
        FaqItem(
            "Why don't my reminders arrive?",
            "Check that notifications are on in NixUra's Settings and in your phone's settings. Some phones (OPPO, Xiaomi, " +
                "Huawei and others) stop apps to save battery: in the phone's Settings → Battery, let NixUra run without " +
                "restrictions and allow it to start by itself.",
        ),
        FaqItem(
            "What does the AI Coach know? Is it private?",
            "If you're signed in and agree, a real AI coach answers, with a few free messages a day. Otherwise a coach " +
                "that runs entirely on your phone answers. The AI never gets your name, email or account.",
        ),
        FaqItem(
            "Do I need an account? Is my data backed up?",
            "No account needed. As a guest, everything stays on this phone and NixUra stays offline, so deleting the app " +
                "deletes your data. With an account, your habits sync and come back when you sign in on a new phone.",
        ),
        FaqItem(
            "How do I change the language?",
            "Settings → Appearance → Language: System default, English or العربية. You can also choose 123 or ١٢٣ digits there.",
        ),
        FaqItem(
            "Why does my quit card change colour?",
            "It gets lighter as your streak grows, at 1, 3, 7, 14 and 30 days. You can pick your own colour when you edit the habit.",
        ),
        FaqItem(
            "How do I delete a habit, my data or my account?",
            "One habit: long-press its card and choose Delete (you get 5 seconds to undo). All your habits, events and " +
                "chats: Settings → Privacy and data → Erase all data (also from your account if you're signed in). " +
                "The account itself: Settings → Account → Delete account.",
        ),
    )
    open val helpStillStuck: String = "Still stuck?"
    open val helpStillStuckBody: String = "Tell me what's going on and I'll look into it."
    open val helpReport: String = "Report a problem"
    // ---- end of UX A2 ----

    // ---- UX B: notification permission in context, notification types. ----
    open val notificationAskTitle: String = "Allow notifications?"
    open val notificationAskEventReason: String = "So NixUra can remind you before this event. You can silence each type of notification later."
    open val notificationAskSettingsReason: String = "So event reminders, milestones and your daily check-in can reach you. You choose which types stay on."
    open val notificationAskAllow: String = "Allow"
    open val notNow: String = "Not now"
    open val notificationBlockedTitle: String = "Notifications are blocked"
    open val notificationBlockedBody: String = "Android won't ask again. To get reminders, turn on notifications for NixUra in system settings."
    open val notificationsBlockedNotice: String = "Notifications are blocked for NixUra, so nothing can reach you."
    open val eventChannelOff: String = "Event reminders are turned off in system settings."
    open val turnOnInSettings: String = "Turn on in settings"
    open val notificationTypes: String = "Notification types"
    open val notificationTypesHint: String = "Sound or silence for events, habits, coach and app, in system settings."
    // ---- end of UX B ----

    // ---- UX C: good-habit reminders (notification text, buttons, the reminders sheet). ----
    override fun prayerName(prayer: Prayer): String = when (prayer) {
        Prayer.FAJR -> "Fajr"
        Prayer.DHUHR -> "Dhuhr"
        Prayer.ASR -> "Asr"
        Prayer.MAGHRIB -> "Maghrib"
        Prayer.ISHA -> "Isha"
    }
    override fun reminderPrayerTitle(prayer: Prayer): String = when (prayer) {
        Prayer.FAJR -> "🌙 Fajr has started"
        Prayer.DHUHR -> "☀️ Dhuhr time"
        Prayer.ASR -> "🌤️ Asr time"
        Prayer.MAGHRIB -> "🌅 Maghrib time"
        Prayer.ISHA -> "🌌 Isha time"
    }
    override fun reminderPrayerBody(prayer: Prayer, marked: Int): String =
        if (marked <= 0) "Mark it here once you've prayed." else "$marked of 5 marked today. Mark ${prayerName(prayer)} here once you've prayed."
    override fun reminderWaterTitle(variant: Int): String = when (variant.mod(3)) {
        0 -> "💧 Time for a glass"
        1 -> "💧 Water break"
        else -> "💧 A glass of water?"
    }
    override fun reminderWaterBody(count: Int, target: Int): String = "$count of $target so far today. Tap +1 when you drink it."
    override fun reminderWaterLastBody(count: Int, target: Int): String = "One more glass and today's water is done."
    override fun reminderHabitTitle(theme: HabitTheme, name: String, variant: Int): String = when (theme) {
        HabitTheme.READING -> "📖 Your reading time"
        HabitTheme.WALK -> "🚶 A short walk?"
        HabitTheme.WORKOUT -> "💪 Time to move"
        HabitTheme.SLEEP -> "🌙 Time to wind down"
        HabitTheme.WATER -> "💧 $name"
        HabitTheme.PRAYER -> "🕌 $name"
        HabitTheme.DEFAULT -> if (variant.mod(2) == 0) "🌱 Time for $name" else "🌱 $name?"
    }
    override fun reminderDailyBody(name: String, count: Int, target: Int): String =
        if (target <= 1) "$name: once today is the goal." else "$name: $count of $target today."
    override fun reminderWeeklyBody(name: String, doneDays: Int, goalDays: Int): String =
        "$name: $doneDays of $goalDays days this week."
    override fun reminderActionGlass(servingMl: Int): String = "+1 glass · $servingMl ml"
    override fun reminderActionPrayed(prayer: Prayer): String = "Prayed ✓"
    override fun reminderActionDone(): String = "Done ✓"
    override fun reminderActionSnooze(minutes: Int): String =
        if (minutes % 60 == 0) "Snooze ${minutes / 60} h" else "Snooze $minutes min"
    override fun reminderLoggedWater(count: Int, target: Int): String = "$count of $target glasses today"
    override fun reminderWaterGoalDone(): String = "💧 Today's water is done. Nice."
    override fun reminderLoggedPrayer(prayer: Prayer, marked: Int): String = "${prayerName(prayer)} marked · $marked of 5 today"
    override fun reminderLoggedHabit(name: String, count: Int, target: Int): String =
        if (count >= target) "$name: done for today ✓" else "$name: $count of $target today"
    override fun reminderSnoozed(minutes: Int): String =
        if (minutes % 60 == 0) "OK, again in ${minutes / 60} h." else "OK, again in $minutes min."

    /** The row in a good habit's long-press sheet, e.g. "Reminders: On · every 2 h". */
    open fun reminderSheetRow(status: String): String = "Reminders: $status"
    open val reminderStatusOff: String = "Off"
    open val reminderStatusWaterSpread: String = "On · up to 6 a day"
    open val reminderStatusPrayer: String = "On · at prayer times"
    open fun reminderStatusEvery(hours: Int): String = "On · every $hours h"
    open val reminderStatusNeedsLocation: String = "Needs your location"
    open fun reminderStatusPausedUntil(date: String): String = "Paused until $date"
    open val reminderSwitch: String = "Remind me"
    open val reminderExplainPrayer: String = "About 10 minutes after each prayer time."
    open val reminderExplainWater: String = "Only when you're behind."
    open val reminderExplainDaily: String = "Stops for the day once it's done."
    open val reminderExplainWeekly: String = "On the days it's due, until it's done."
    open fun reminderTooFewFit(count: Int, from: String, until: String): String =
        if (count == 1) "Only 1 reminder fits between $from and $until." else "Only $count reminders fit between $from and $until."
    open val reminderEvery: String = "Every"
    open val reminderHoursSuffix: String = " h"
    open val reminderFrom: String = "From"
    open val reminderUntil: String = "Until"
    open val reminderModeInterval: String = "Every few hours"
    open val reminderModeTimes: String = "At set times"
    open val reminderExplainTimes: String = "At these times, until today's goal is done."
    open val reminderAddTime: String = "Add a time"
    open val reminderTimeTitle: String = "Reminder time"
    open fun reminderRemoveTime(time: String): String = "Remove $time"
    open fun reminderStatusTimes(count: Int): String = if (count == 1) "On · 1 set time" else "On · $count set times"
    open val reminderPauseToday: String = "Pause for today"
    open val reminderPauseWeek: String = "Pause for 1 week"
    open val reminderResume: String = "Resume reminders"
    open val reminderChannelOff: String = "Habit reminders are turned off in system settings."
    open val habitReminderNotificationsOff: String = "Notifications are blocked for NixUra, so reminders can't reach you."
    open val notificationAskHabitReason: String =
        "So NixUra can remind you of this habit at the right moment. You can turn it off here anytime."
    open val reminderFormLine: String = "Reminders on, change anytime"
    open val reminderFormHintPrayer: String = "About 10 minutes after each prayer time."
    open val reminderFormHintWater: String = "Every 2 hours, only when you're behind."
    open val reminderFormHintDaily: String = "Every 5 hours until it's done."
    open val reminderAllowNotifications: String = "Allow notifications"

    // Prayer times need the phone's location (PLAN.md decision 1).
    open val locationTitle: String = "Prayer times need your location"
    open val locationBody: String =
        "Your city-level location is read once and stays on this phone: never synced, never sent anywhere. Without it, prayer reminders stay off."
    open val locationUse: String = "Use my location"
    open val locationUpdate: String = "Update location"
    open val locationSaved: String = "Prayer times follow your saved location."
    open val locationBlocked: String = "Location is off for NixUra, so prayer times can't be worked out."
    open val locationFailed: String = "Couldn't get your location. Turn on location on your phone and try again."
    open val locationReading: String = "Finding your location…"

    // Settings → Notifications: pause every habit reminder on this phone.
    open val pauseRemindersTitle: String = "Pause habit reminders"
    open val pauseRemindersHint: String = "On this phone only. Events, milestones and your check-in still come."
    open val pauseForToday: String = "For today"
    open val pauseForWeek: String = "For 1 week"
    // ---- end of UX C ----

    // ---- Weekly reminders (Session 2) ----
    /** Full weekday names, Monday first (ISO order, like [weekdayShort]). */
    open val weekdayFull: List<String> = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    /** When the next due day of a weekly habit is: "tomorrow" or the weekday's name ([isoWeekday] 1 = Monday). */
    open fun weeklyNextDay(isoWeekday: Int, tomorrow: Boolean): String =
        if (tomorrow) "tomorrow" else weekdayFull[(isoWeekday - 1).coerceIn(0, 6)]

    /** A weekly habit's calm day off: [next] from [weeklyNextDay]. */
    open fun weeklyRestDay(next: String): String = "Rest day · next one $next"

    /** Done today, more to come this week. */
    open fun weeklyDoneNext(next: String): String = "Done today · next one $next"
    open val weeklyDoneForWeek: String = "Done for this week"

    /** The form's "Advanced" row for weekly habits. */
    open val weeklyPickDays: String = "Pick the days myself"
    open val weeklyPickDaysOnHint: String = "Reminders and rest days follow the days you pick."
    open val weeklyPickAtLeastOne: String = "Pick at least one day."
    /** The Build tab's Today summary when every habit is resting today (weekly rest days, goals already met). */
    open val weeklyNothingDueToday: String = "Nothing due today"
    // ---- end of weekly reminders ----

    // ---- UX D: lock screen, names hidden outside the app, the Today notification. ----
    // What a phone that hides sensitive content shows instead. Never a name.
    override fun lockScreenEvent(inText: String?): String = if (inText == null) "Event now" else "Event in $inText"
    override fun lockScreenMilestone(): String = "A milestone reached"
    override fun lockScreenCoach(): String = "A note from your coach"

    // A quit habit's "Hide name outside the app": the add / edit form and the card's long-press sheet.
    open val hideNameTitle: String = "Hide name outside the app"
    open val hideNameHint: String =
        "Notifications and widgets keep your days and streak, without the name. Inside NixUra nothing changes."
    open val hideNameLimits: String =
        "People may still see that you're quitting something, just not what. Notifications shown earlier stay in your phone's history. " +
            "The recent-apps preview is hidden too (Android 13 or newer). The name still syncs to your account, and goes to the online coach if you allowed it."
    open val hideNameConfirm: String = "Hide name"

    /** The row in a quit card's long-press sheet. */
    open fun hideNameSheetRow(on: Boolean): String = "$hideNameTitle: ${if (on) "On" else "Off"}"

    // The Today notification. It is readable on a locked screen: never an event's name or a quit habit's name.
    override fun todayTitle(done: Int, total: Int): String = "Today: $done of $total done"
    override fun todayTitleNoHabits(): String = "Today"
    override fun todayWater(count: Int, target: Int): String = "💧 $count of $target"
    override fun todayPrayers(count: Int, target: Int): String = "🕌 $count of $target"
    override fun todayHabit(name: String, count: Int, target: Int): String = "$name: $count of $target"
    override fun todayMore(count: Int): String = "+$count more"
    override fun todayNext(label: String, minutesOfDay: Int): String = "Next: $label ${formatClockMinutes(minutesOfDay, this)}"
    override fun todayEvent(daysAway: Long, minutesOfDay: Int?): String = when {
        daysAway <= 0L && minutesOfDay != null -> "Event today, ${formatClockMinutes(minutesOfDay, this)}"
        daysAway <= 0L -> "Event today"
        daysAway == 1L -> "Event tomorrow"
        else -> "Event in $daysAway days"
    }
    override fun todayStreak(days: Long): String = when (days) {
        0L -> "Quit streak: under a day"
        1L -> "Quit streak: 1 day"
        else -> "Quit streak: $days days"
    }
    override fun todayRingMore(): String = "more"
    override fun todayNextShort(minutesOfDay: Int): String = "Next ${formatClockMinutes(minutesOfDay, this)}"
    override fun todayHide(): String = "Hide today"
    override fun todayActionPrayed(prayer: Prayer): String = "${prayerName(prayer)} prayed ✓"

    // Today's controls: Settings, a good habit's long-press sheet, the offer after a second good habit.
    open val todaySettingTitle: String = "Today on the lock screen"
    open val todaySettingHint: String = "One silent notification with today's progress and what's next. Swipe it away and it returns tomorrow."
    open val todayHiddenUntilTomorrow: String = "Hidden for today. It returns tomorrow, or turn it off and on to show it now."
    open val todayChannelOff: String = "Turned off in system settings."
    open val todayStreakTitle: String = "Show quit streaks on Today"
    open val todayStreakHint: String = "Your longest current streak, never the habit's name."
    /** A good habit's sheet row: is this habit in the Today notification? */
    open fun todaySheetRow(on: Boolean): String = "Show in Today notification: ${if (on) "On" else "Off"}"
    open val todayOfferTitle: String = "Show today's progress on the lock screen?"
    open val todayOfferBody: String =
        "One silent notification with your good habits and what's next. Never a quit habit's or an event's name. " +
            "You can swipe it away, or turn it off in Settings."
    open val todayOfferConfirm: String = "Show it"
    open val notificationAskTodayReason: String = "So NixUra can show today's progress on your lock screen. It never makes a sound."
    // ---- end of UX D ----

    // ---- Streak rewards (docs/STREAK_REWARDS_DESIGN.md) ----
    open val journeyTitle: String = "Your rewards"
    open val journeyAll: String = "All habits"
    open val journeyCoins: String = "Coins"
    open val journeyBadges: String = "Badges"
    open val journeyMore: String = "Comebacks and records"
    open val journeyEmpty: String = "Add a quit or good habit, and its first reward comes after one day."
    open val journeyNoneYet: String = "Nothing earned yet. The first one comes after one day."
    open val journeyKeepIt: String = "Keep it"
    open val journeyPlayAgain: String = "Play again"
    open val journeyNightJourney: String = "Night Journey"
    open val journeyDawnBadges: String = "Dawn Badges"
    open val journeyRecordName: String = "Further Than Ever"
    open val journeyRecordQuote: String = "You fell, got up, and went further than you had ever gone. The old record was never your limit."
    open val journeyProfileRow: String = "Rewards"
    open val journeyEarnedOn: (String) -> String = { "Earned on $it" }
    open fun journeyNextMystery(left: String): String = "Next reward in $left"
    open val journeyLockedName: String = "???"
    open val journeyMysteryMark: String = "?"
    open fun journeyLockedHint(span: String): String = "Reach $span"
    open fun journeyLockedLabel(span: String): String = "Locked reward, reach $span"
    open fun journeyRecordSpan(from: String, to: String): String = "$from → $to"
    open fun journeyEarnedCount(earned: Int, total: Int): String = "$earned of $total earned"

    /** Which habit a reward was earned for, under the reward ("Earned for: Drink water"). */
    open fun journeyEarnedFor(habit: String): String = "Earned for: $habit"

    /** What a screen reader says for an earned reward in a habit's grid. */
    open fun journeyEarnedLabel(name: String, span: String, habit: String): String = "$name, $span, earned for $habit"

    /** How long a coin took, always counted in days ("365 days", owner choice), or weeks for a weekly habit. */
    open fun rewardSpan(units: Int, weekly: Boolean): String = if (weekly) weeksCount(units) else daysCount(units)

    open fun coinName(kind: HabitKind, tier: CoinTier): String = if (kind == HabitKind.QUIT) when (tier) {
        CoinTier.HILAL -> "Hilal"; CoinTier.GHURAR -> "Ghurar"; CoinTier.WEEK -> "Half Moon"; CoinTier.BADR -> "Badr"
        CoinTier.MONTH -> "Dawn"; CoinTier.TWO_MONTHS -> "Sunrise"; CoinTier.SEASON -> "Morning"
        CoinTier.HALF_YEAR -> "High Sun"; CoinTier.YEAR -> "Full Day"
    } else when (tier) {
        CoinTier.HILAL -> "Night"; CoinTier.GHURAR -> "Amethyst"; CoinTier.WEEK -> "Garnet"; CoinTier.BADR -> "Rose"
        CoinTier.MONTH -> "Ember"; CoinTier.TWO_MONTHS -> "Dawn"; CoinTier.SEASON -> "Pearl"
        CoinTier.HALF_YEAR -> "Opal"; CoinTier.YEAR -> "Sunrise"
    }

    open fun coinQuote(kind: HabitKind, tier: CoinTier): String = if (kind == HabitKind.QUIT) when (tier) {
        CoinTier.HILAL -> "You crossed your first night. The moon is only a thread tonight, but it is there, and so are you."
        CoinTier.GHURAR -> "Three nights, and the light is growing. The hardest nights are the first ones, and they are behind you."
        CoinTier.WEEK -> "A whole week. Half the moon is lit now; half the dark is already behind you."
        CoinTier.BADR -> "The badr, the brightest night of the month. Two weeks ago this felt impossible; tonight it lights the whole desert."
        CoinTier.MONTH -> "\"In the morning, the travellers are glad they travelled by night.\" A whole month: this is your morning."
        CoinTier.TWO_MONTHS -> "The sun is up. What was a fight every hour is now just a step on your road."
        CoinTier.SEASON -> "Ninety days. The shadows are short now; the desert you feared is the road home."
        CoinTier.HALF_YEAR -> "180 days under an open sky. The trail behind you is longer than you ever imagined."
        CoinTier.YEAR -> "365 days. You walked from the darkest night into full day, one step at a time."
    } else when (tier) {
        CoinTier.HILAL -> "The first light is the smallest. It is also the one that counts most."
        CoinTier.GHURAR -> "Three in a row. The night is starting to thin."
        CoinTier.WEEK -> "A whole week. This is how habits begin to hold."
        CoinTier.BADR -> "Two weeks: the sky is turning rose."
        CoinTier.MONTH -> "A month of showing up. The embers stay warm now."
        CoinTier.TWO_MONTHS -> "Two months. Dawn is not a moment any more, it is where you live."
        CoinTier.SEASON -> "Ninety, smooth and bright as a pearl."
        CoinTier.HALF_YEAR -> "180 days. The light has many colours now."
        CoinTier.YEAR -> "365 days. The sun is all the way up."
    }

    open fun comebackName(kind: HabitKind): String = if (kind == HabitKind.QUIT) "Suhayl" else "Rise"
    open fun comebackQuote(kind: HabitKind): String = if (kind == HabitKind.QUIT) {
        "When Suhayl rose, desert travellers knew the worst heat was over. You are back on the road, and every step you took before still counts."
    } else {
        "You stopped, and you started again. Starting again is the hardest part."
    }

    // ---- Notification copy pools (Session 1) ----
    // Rotating notification messages (domain/notification/copy). Each pool keeps its order: a template's place in the
    // list is what the no-repeat history stores, so add new ones at the end. Placeholders: {habit}, {count} (a whole
    // phrase such as "2 days" / "3 badges"), {daysLeft} (a phrase such as "3 days"), {badge}. Tone: warm, short, a bit
    // funny; never guilt, never preachy, never tied to one kind of habit; at most one emoji per line.
    override fun copyPool(type: NotificationCopyType): List<CopyTemplate> = when (type) {
        NotificationCopyType.DUE_REMINDER -> notifCopyDueReminder
        NotificationCopyType.CATCH_UP -> notifCopyCatchUp
        NotificationCopyType.BADGE_EARNED -> notifCopyBadgeEarned
        NotificationCopyType.BADGES_EARNED -> notifCopyBadgesEarned
        NotificationCopyType.KEEP_GOING -> notifCopyKeepGoing
        NotificationCopyType.PICKED_DAY_HEADS_UP -> notifCopyPickedDayHeadsUp
    }
    override fun daysPhrase(days: Int): String = if (days == 1) "1 day" else "$days days"
    override fun badgesPhrase(badges: Int): String = if (badges == 1) "1 badge" else "$badges badges"
    override val copyHabitFallback: String = "your habit"
    override val copyBadgeFallback: String = "a new badge"
    override val copyLineStart: String = ""

    /** A good habit is due today. */
    open val notifCopyDueReminder: List<CopyTemplate> = listOf(
        CopyTemplate("{habit} day! 👋", "Future you says thanks in advance."),
        CopyTemplate("Hey, it's {habit} o'clock", "A few minutes now, a good feeling later ✨"),
        CopyTemplate("Today's a {habit} day", "Small step, big smug feeling 😌"),
        CopyTemplate("{habit}, anyone? 🙋", "{count} to go this week. Today could be one."),
        CopyTemplate("Psst… {habit} time", "You and {habit}: today's best combo."),
        CopyTemplate("Your {habit} slot is open", "No pressure, just a friendly tap on the shoulder 👉"),
        CopyTemplate("{habit} is calling 📞", "Shall we pick up?"),
        CopyTemplate("Ready for {habit}?", "{count} to go this week, totally doable 💪"),
        CopyTemplate("A little {habit} today?", "Your week is shaping up nicely 🌱"),
        CopyTemplate("Quick one: {habit}", "Done today means one less thing for later."),
        CopyTemplate("{habit} today? 😎", "{daysLeft} left in the week, plenty of room."),
        CopyTemplate("It's a good day for {habit}", "Then you can brag about it a little 🏅"),
        CopyTemplate("Knock knock 🚪", "It's {habit}. Got a moment today?"),
        CopyTemplate("Today's plan: {habit} ✅", "The rest of the day is all yours."),
    )

    /** A weekly habit is behind, with days left to catch up. */
    open val notifCopyCatchUp: List<CopyTemplate> = listOf(
        CopyTemplate("Plot twist for {habit} 🎬", "{count} to go, {daysLeft} left. Still totally doable."),
        CopyTemplate("{habit} comeback time", "{count} to go this week. You've got this 💪"),
        CopyTemplate("The week isn't over yet ⏳", "{habit}: {count} to go, and {daysLeft} to do it."),
        CopyTemplate("Still in the game 🎯", "{daysLeft} left for {habit}. Plenty of time to catch up."),
        CopyTemplate("Catch-up mode: on 🚀", "{habit} today keeps the week on track."),
        CopyTemplate("Easy win available", "A bit of {habit} today and the week looks great ✨"),
        CopyTemplate("{habit}, round two? 🥊", "{count} to go. Doing one today makes it lighter."),
        CopyTemplate("Your week still has room", "{daysLeft} left, and {count} of {habit} to go."),
        CopyTemplate("Fresh start, same week 🌤️", "Today is a great day for {habit}."),
        CopyTemplate("{habit} saved you a seat 💺", "Hop in today, the week is still wide open."),
        CopyTemplate("Tiny nudge 👉", "{habit} today, and this week's goal is back in reach."),
        CopyTemplate("Totally doable 👍", "{count} to go for {habit}, {daysLeft} to do it."),
        CopyTemplate("Still time for {habit} 🕐", "Pick a day, any day. Today works great."),
        CopyTemplate("Let's catch up 🏃", "{habit} today, and future you will cheer."),
    )

    /** A weekly habit whose goal can no longer be met this week: encouraging, no numbers. Only {habit}. */
    open val notifCopyKeepGoing: List<CopyTemplate> = listOf(
        CopyTemplate("Every day counts 🌱", "A bit of {habit} today still moves you forward."),
        CopyTemplate("Some beats none", "{habit} today is a real win, whatever the week says."),
        CopyTemplate("{habit} today? 🙂", "Each time you show up makes the next one easier."),
        CopyTemplate("Keep the habit warm 🔥", "{habit} today keeps it alive."),
        CopyTemplate("Small step, big deal", "Doing {habit} today still counts. Every single time."),
        CopyTemplate("Today is yours ✨", "A little {habit} today beats a perfect plan tomorrow."),
        CopyTemplate("Momentum check 🚲", "{habit} today keeps the wheels turning."),
        CopyTemplate("No scoreboard today", "Just {habit}, just for today. That's enough 💛"),
        CopyTemplate("Show up for {habit} 👋", "Whatever the week looks like, today still matters."),
        CopyTemplate("Plant one more seed 🌿", "{habit} today, and watch it grow."),
        CopyTemplate("One more for the jar 🫙", "Every {habit} you do adds up."),
        CopyTemplate("You + {habit} today?", "Doing some is always better than none 💪"),
    )

    /** Picked days: the picked day before today went undone. A gentle heads-up. Only {habit}. */
    open val notifCopyPickedDayHeadsUp: List<CopyTemplate> = listOf(
        CopyTemplate("Quick heads-up 👋", "Yesterday's {habit} slipped by. Today keeps your week on plan."),
        CopyTemplate("Yesterday got away 🙂", "{habit} today keeps your week in shape."),
        CopyTemplate("Your plan still works 🗓️", "{habit} today covers yesterday. Easy fix."),
        CopyTemplate("Small detour, same road", "Do {habit} today and your week stays on track 🛤️"),
        CopyTemplate("{habit} rain check? ☔", "Yesterday passed, today is a great swap."),
        CopyTemplate("Swap day 🔄", "Move yesterday's {habit} to today. Done deal."),
        CopyTemplate("Your week, your rules 📋", "{habit} today keeps the plan you made."),
        CopyTemplate("Today works too 👍", "Yesterday's {habit} can happen today."),
        CopyTemplate("Back to the plan 🧭", "A bit of {habit} today and the week is tidy again."),
        CopyTemplate("Gentle nudge", "{habit} slid past yesterday. Today is a fresh slot ✨"),
        CopyTemplate("Plan still on 🧩", "{habit} today keeps your organized week together."),
        CopyTemplate("Yesterday's slot moved 📦", "{habit} fits nicely into today."),
    )

    /** One badge was earned. */
    open val notifCopyBadgeEarned: List<CopyTemplate> = listOf(
        CopyTemplate("Someone's been busy… 👀", "{badge} is waiting for you."),
        CopyTemplate("New badge unlocked 🏅", "{badge} is yours. Come take a look."),
        CopyTemplate("You're killing it 🔥", "Come see what you unlocked."),
        CopyTemplate("Ding! 🔔", "You just earned {badge}."),
        CopyTemplate("Look what you did ✨", "{badge}, earned fair and square."),
        CopyTemplate("A shiny new thing 💎", "{badge} just landed in your rewards."),
        CopyTemplate("Badge alert 🚨", "{badge} has your name on it."),
        CopyTemplate("Well, well, well 😏", "Someone just earned {badge}."),
        CopyTemplate("Achievement unlocked 🎮", "{badge}. Tap to admire it."),
        CopyTemplate("Your shelf just got fancier 🏆", "{badge} is on it now."),
        CopyTemplate("Proud moment 🥹", "{badge}, thanks to {habit}."),
        CopyTemplate("Surprise inside 🎁", "You earned something. Come see what."),
        CopyTemplate("{habit} paid off 🎉", "{badge} is officially yours."),
        CopyTemplate("High five ✋", "You've got {badge}. Nicely done."),
    )

    /** Several badges were earned at once. */
    open val notifCopyBadgesEarned: List<CopyTemplate> = listOf(
        CopyTemplate("Whoa, {count}! 🤩", "You've been on a roll. Come see them."),
        CopyTemplate("It's raining badges ☔", "{count} are waiting for you."),
        CopyTemplate("Someone's been very busy… 👀", "{count} just landed in your rewards."),
        CopyTemplate("Treasure chest opened 🧰", "Inside: {count}. Come take a look."),
        CopyTemplate("You're on fire 🔥", "{count} unlocked. Come see what you got."),
        CopyTemplate("Collection growing 📈", "{count} just joined your shelf."),
        CopyTemplate("Look at you go 🚀", "{count}, all yours."),
        CopyTemplate("Badge party 🎉", "{count} showed up. You're the host."),
        CopyTemplate("Plot twist: more rewards 🎬", "{count} unlocked at once."),
        CopyTemplate("Ding ding ding! 🔔", "{count} earned. Not bad at all."),
        CopyTemplate("Big day for {habit} 🌟", "{count} earned. Come take a look."),
        CopyTemplate("Surprises, plural 🎁", "You unlocked a bunch. Come see."),
        CopyTemplate("Your rewards leveled up 🏆", "{count} added. Tap to see them all."),
        CopyTemplate("High fives all round ✋", "{count} are officially yours."),
    )
    // ---- end of notification copy pools ----

    // ---- Reward notifications (Session 3) ----
    /** The reward animation's button that keeps every reward still waiting at once. */
    open val rewardSkipAll: String = "Skip all"

    /** A reward notification on a lock screen that hides sensitive content. Never a name. */
    open val rewardLockScreenTitle: String = "You earned a new reward"

    /** "You're already 7 days in", [span] is a whole phrase ("7 days", "2 weeks"). */
    open fun rewardSummaryHeadline(span: String): String = "You're already $span in"

    /** "3 badges unlocked!" */
    open fun rewardSummaryUnlocked(count: Int): String = "${badgesPhrase(count)} unlocked!"

    /** Under the summary: the time before the app knew counts too. */
    open val rewardSummaryNote: String = "Every day before you added it counts. The next ones get their own moment."

    /** What a screen reader says for the summary's small icons. */
    open fun rewardSummaryOthersLabel(names: String): String = "Also unlocked: $names"
    // ---- end of reward notifications ----
    // ---- Events tab polish (2026-12-12) ----
    /** Events list: label over the nearest upcoming event. */
    open val eventsNextUp: String = "Next up"
    open val eventsThisWeek: String = "This week"
    open val eventsThisMonth: String = "This month"
    open val eventsLater: String = "Later"
    /** The folded row that holds every past event. */
    open fun eventsPastFolded(count: Int): String = "Past events ($count)"
    /** Compact event row, end side: "18 days" over [eventToGo]. */
    open val eventToGo: String = "to go"
    /** Screen reader state of a fold row (Past events). */
    open val foldExpanded: String = "Expanded"
    open val foldCollapsed: String = "Collapsed"
    /** What a screen reader says for the bell chip. */
    open fun remindersCountLabel(count: Int): String = if (count == 1) "1 reminder" else "$count reminders"
    /** Next event only: "By then: 11 days clear of Smoking". [span] comes from [daysCount]. */
    open fun eventByThen(span: String, habitName: String): String = "By then: $span clear of $habitName"
    /** Live card preview on the event form while the name is empty. */
    open val eventPreviewPlaceholder: String = "Your event"
    open val eventNameNeeded: String = "Give it a name to save."
    /** Tag on a reminder added in the Edit form until Save. */
    open val reminderNotSavedYet: String = "Not saved yet"
    open val discardChangesTitle: String = "Discard your changes?"
    open val discardPartName: String = "name"
    open val discardPartDate: String = "date"
    open val discardPartCategory: String = "category"
    open val discardPartReminders: String = "reminders"
    /** "Your changes to the name and reminders won't be saved." [parts] are the discardPart* words. */
    open fun discardEventBody(parts: List<String>): String {
        val list = when (parts.size) {
            0 -> return "Your changes won't be saved."
            1 -> parts[0]
            else -> parts.dropLast(1).joinToString(", ") + " and " + parts.last()
        }
        return "Your changes to the $list won't be saved."
    }
    open val keepEditing: String = "Keep editing"
    open val discardChanges: String = "Discard"
    /** Events empty state, second action: opens Settings > Calendars. */
    open val eventsImportFromCalendar: String = "Import from a calendar"
    // ---- end of Events tab polish ----
}

/** One question and its answer on the Help screen. */
@Immutable
data class FaqItem(val question: String, val answer: String)

/** The topics of "How NixUra works", in the order shown. Ids are fixed (screen names in usage stats use them). */
enum class HelpTopicId { QUIT, BUILD, EVENTS, HOME, SAY_IT, COACH, REWARDS, NOTIFICATIONS, WIDGETS, ACCOUNT, LANGUAGE }

/** One help topic. [keywords] are extra words search should find it by (synonyms, the other language's names). */
data class HelpTopicText(val id: HelpTopicId, val title: String, val summary: String, val keywords: String, val sections: List<HelpSection>)

data class HelpSection(val heading: String, val body: String)

/** A choice in Settings → Language. [nativeName] is null for "System default", which is shown in the UI language. */
data class AppLanguage(val code: String, val nativeName: String?)

/** Settings → Language: follow the phone, English, Arabic (each written in its own language). */
val availableLanguages: List<AppLanguage> = listOf(
    // "Same as phone" comes last, like the Appearance row above it in Settings.
    AppLanguage("en", "English"),
    AppLanguage("ar", "العربية"),
    AppLanguage(com.adhamelgendy.nixura.domain.model.LANGUAGE_SYSTEM, null),
)

val EnglishStrings: Strings = Strings()

/** Text for a resolved language ("en" or "ar"; also accepts tags such as "ar-EG"). Unknown → English. */
fun stringsFor(code: String): Strings = when (com.adhamelgendy.nixura.domain.locale.AppLocales.primary(code)) {
    "ar" -> ArabicStrings
    else -> EnglishStrings
}

val LocalStrings = staticCompositionLocalOf { EnglishStrings }
