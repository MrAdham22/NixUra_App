package com.adhamelgendy.nixura.domain.notification.copy

/**
 * Shared notification wording: pools of short, rotating messages with placeholders, used by the weekly good-habit
 * reminders and the badge notifications. This file holds the types; [NotificationCopyFiller] fills the placeholders,
 * [NotificationCopyPicker] chooses a template without repeating recent ones, and [NotificationCopyComposer] does
 * both in one call (the entry point planners use).
 *
 * Pure Kotlin, shared with iOS. The words themselves live in the app's `Strings` / `ArabicStrings` (presentation),
 * reached through [NotificationCopy], like `domain/reminder/HabitReminderCopy`.
 */
enum class NotificationCopyType {
    /** A good habit is due today (weekly habit, a day the goal can still be reached). */
    DUE_REMINDER,

    /** A weekly habit is behind, with days left to catch up. Never guilt: "still doable", not "you missed". */
    CATCH_UP,

    /** One badge was earned. */
    BADGE_EARNED,

    /** Several badges were earned at once. */
    BADGES_EARNED,

    /** A weekly habit whose goal can no longer be met this week: still worth doing today. Encouraging, no numbers. */
    KEEP_GOING,

    /** A weekly habit with picked days: the picked day before today went undone. A gentle heads-up, never guilt. */
    PICKED_DAY_HEADS_UP,
}

/**
 * The placeholders a template may use. Each is written `{name}` in the template text.
 *
 * - [HABIT] `{habit}`: the habit's name, cleaned and shortened by the filler (see [NotificationCopyFiller.cleanName]).
 *   For a quit habit it must be the name `OutsideAppPrivacy.nameOutside` gave (or `null` when hidden).
 * - [COUNT] `{count}`: a ready-made phrase, number and noun together, never a bare number. For [NotificationCopyType.DUE_REMINDER]
 *   and [NotificationCopyType.CATCH_UP] it is the days still to do this week ("2 days" / "يومان"); for
 *   [NotificationCopyType.BADGES_EARNED] it is the number of badges ("3 badges" / "3 شارات").
 * - [DAYS_LEFT] `{daysLeft}`: a ready-made phrase for the days left in the week ("3 days" / "3 أيام").
 * - [BADGE] `{badge}`: the badge's display name, already in the user's language.
 */
enum class CopyPlaceholder(val token: String) {
    HABIT("habit"),
    COUNT("count"),
    DAYS_LEFT("daysLeft"),
    BADGE("badge"),
    ;

    companion object {
        fun fromToken(token: String): CopyPlaceholder? = entries.firstOrNull { it.token == token }
    }
}

/** One message: [title] (one short line) and [body] (one short line), both possibly holding `{placeholders}`. */
data class CopyTemplate(val title: String, val body: String) {
    /** Every placeholder this template uses. Unknown `{words}` are not listed (the filler removes them). */
    val placeholders: Set<CopyPlaceholder> by lazy {
        TOKEN.findAll(title + "\n" + body).mapNotNull { CopyPlaceholder.fromToken(it.groupValues[1]) }.toSet()
    }

    internal companion object {
        val TOKEN = Regex("""\{([A-Za-z]+)\}""")
    }
}

/**
 * Which template a notification used: carried on `PlannedNotification.copy` so the delivery can be recorded in
 * [NotificationCopyHistoryRepository], which is what keeps the next pick from repeating it.
 *
 * [encode] / [decode] give a compact text form ("DUE_REMINDER:3") for platform storage such as the Android alarm's JSON.
 */
data class CopyRef(val type: NotificationCopyType, val index: Int) {
    fun encode(): String = "${type.name}:$index"

    companion object {
        /** `null` for anything that is not a value [encode] wrote (an older or damaged plan is simply not recorded). */
        fun decode(raw: String?): CopyRef? {
            val parts = raw?.split(':') ?: return null
            if (parts.size != 2) return null
            val type = NotificationCopyType.entries.firstOrNull { it.name == parts[0] } ?: return null
            val index = parts[1].toIntOrNull()?.takeIf { it >= 0 } ?: return null
            return CopyRef(type, index)
        }
    }
}

/**
 * The real values for one notification. A `null` value means "not known here": the picker then only chooses
 * templates that do not need it (see [supplied]).
 *
 * @param habit the habit's name as typed (any text, the filler cleans it). Blank becomes the language's neutral word.
 * @param count see [CopyPlaceholder.COUNT].
 * @param daysLeft see [CopyPlaceholder.DAYS_LEFT].
 * @param badge the badge's name in the user's language. Blank becomes the language's neutral word.
 */
data class CopyValues(
    val habit: String? = null,
    val count: Int? = null,
    val daysLeft: Int? = null,
    val badge: String? = null,
) {
    /**
     * The placeholders these values can fill: every non-null value. A blank (but non-null) habit or badge counts,
     * because the filler has a neutral fallback word for it.
     */
    val supplied: Set<CopyPlaceholder>
        get() = buildSet {
            if (habit != null) add(CopyPlaceholder.HABIT)
            if (count != null) add(CopyPlaceholder.COUNT)
            if (daysLeft != null) add(CopyPlaceholder.DAYS_LEFT)
            if (badge != null) add(CopyPlaceholder.BADGE)
        }
}

/**
 * The words of the notification pools in one language. Implemented by the app's `Strings` / `ArabicStrings`, so the
 * text sits with the rest of the UI text and the Arabic coverage test checks it.
 *
 * **Numbers and Arabic grammar.** `{count}` and `{daysLeft}` are never bare numbers: the language turns the number
 * into a whole phrase ([daysPhrase], [badgesPhrase]), so Arabic gets its six plural forms through `ArabicPlurals`
 * ("يوم واحد", "يومان", "3 أيام", "11 يومًا"). Templates must use such a phrase only where it stands on its own
 * (after a colon, or as the subject / predicate), never after a preposition, because the Arabic dual changes after
 * one ("يومان" becomes "يومين"). Digits are written as plain `0-9`, like the other reminder texts; the user's digit
 * setting is applied by the platform where the text is drawn, as for the rest of the notifications.
 */
interface NotificationCopy {
    /** Every template of [type], in a fixed order (the order is what [CopyRef.index] points at: only add at the end). */
    fun copyPool(type: NotificationCopyType): List<CopyTemplate>

    /** "N days" as a phrase, e.g. "1 day", "2 days" / "يوم واحد", "يومان", "3 أيام". */
    fun daysPhrase(days: Int): String

    /** "N badges" as a phrase, e.g. "2 badges" / "شارتان". */
    fun badgesPhrase(badges: Int): String

    /** Shown for `{habit}` when the name is blank ("your habit"). */
    val copyHabitFallback: String

    /** Shown for `{badge}` when the name is blank ("a new badge"). */
    val copyBadgeFallback: String

    /**
     * Put at the start of each filled line: empty in English; the right-to-left mark in Arabic, so a line that opens
     * with a Latin habit name ("Reading") still lays out right to left.
     */
    val copyLineStart: String
}

/** Picks the copy for a resolved language ("en" / "ar"). Bound in DI to the app's strings. */
fun interface NotificationCopyProvider {
    fun forLanguage(language: String): NotificationCopy
}
