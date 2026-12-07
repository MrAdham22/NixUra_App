package com.adhamelgendy.nixura.domain.notification.copy

/** A template with its placeholders filled: what the notification shows. */
data class FilledCopy(val title: String, val body: String)

/**
 * Fills a [CopyTemplate]'s `{placeholders}` with real values. Pure, no state.
 *
 * Guarantees:
 * - One pass over the template: text put in (a habit name such as "{count} club") is never read as a placeholder.
 * - No raw placeholder reaches the user: an unknown `{word}`, or one whose value is `null`, is removed and the
 *   spaces around it are tidied. (The picker already avoids templates that need a value the caller does not have,
 *   so this is only a safety net.)
 * - Any typed habit name is safe: see [cleanName].
 */
object NotificationCopyFiller {

    /** Longest habit or badge name shown, in characters (code points), the ellipsis included. */
    const val MAX_NAME_LENGTH = 28

    private const val ELLIPSIS = "…"
    private const val ZWJ = '‍'
    private val SPACES = Regex("""[ \t]{2,}""")
    private val SPACE_BEFORE_PUNCTUATION = Regex(""" +([,.!?;:،؟])""")

    fun fill(type: NotificationCopyType, template: CopyTemplate, values: CopyValues, copy: NotificationCopy): FilledCopy {
        val replacements: (CopyPlaceholder) -> String? = { placeholder ->
            when (placeholder) {
                CopyPlaceholder.HABIT -> values.habit?.let { cleanName(it, copy.copyHabitFallback) }
                CopyPlaceholder.BADGE -> values.badge?.let { cleanName(it, copy.copyBadgeFallback) }
                CopyPlaceholder.DAYS_LEFT -> values.daysLeft?.let(copy::daysPhrase)
                CopyPlaceholder.COUNT -> values.count?.let { n ->
                    if (type == NotificationCopyType.BADGES_EARNED || type == NotificationCopyType.BADGE_EARNED) {
                        copy.badgesPhrase(n)
                    } else {
                        copy.daysPhrase(n)
                    }
                }
            }
        }
        // A fallback word ("your habit") that opens a line gets a capital ("Your habit is calling"). A typed name is
        // never re-cased: "iPhone detox" stays as typed.
        val fallbackTokens = buildSet {
            if (values.habit != null && values.habit.isBlankName()) add("{${CopyPlaceholder.HABIT.token}}")
            if (values.badge != null && values.badge.isBlankName()) add("{${CopyPlaceholder.BADGE.token}}")
        }
        fun line(text: String): String {
            val filled = fillLine(text, replacements)
            val capitalise = fallbackTokens.any { text.trimStart().startsWith(it) }
            return copy.copyLineStart + if (capitalise) filled.replaceFirstChar { it.uppercaseChar() } else filled
        }
        return FilledCopy(title = line(template.title), body = line(template.body))
    }

    private fun String.isBlankName(): Boolean = cleanName(this, fallback = "").isEmpty()

    private fun fillLine(line: String, replacements: (CopyPlaceholder) -> String?): String {
        var removedOne = false
        val filled = CopyTemplate.TOKEN.replace(line) { match ->
            CopyPlaceholder.fromToken(match.groupValues[1])?.let(replacements) ?: "".also { removedOne = true }
        }
        return if (removedOne) {
            filled.replace(SPACES, " ").replace(SPACE_BEFORE_PUNCTUATION, "$1").trim()
        } else {
            filled.trim()
        }
    }

    /**
     * A typed name made safe for one notification line:
     * - line breaks, tabs and other control characters become spaces; runs of spaces become one; ends are trimmed;
     * - bidi embedding / override / isolate controls are dropped, so a name cannot flip the direction of the rest of
     *   the line (Arabic and Hebrew letters themselves are kept as they are);
     * - longer than [MAX_NAME_LENGTH] characters: cut, with "…" at the end, never in the middle of an emoji's
     *   surrogate pair or right after a zero-width joiner;
     * - nothing left: [fallback].
     *
     * `{`, `}`, `$`, quotes and emoji are kept as typed: they are plain text here, never read as a placeholder.
     */
    fun cleanName(raw: String, fallback: String): String {
        val cleaned = buildString {
            for (c in raw) {
                when {
                    c in BIDI_CONTROLS -> Unit
                    c.isISOControl() || c == ' ' || c == ' ' || c.isWhitespace() -> append(' ')
                    else -> append(c)
                }
            }
        }.replace(Regex(" {2,}"), " ").trim()
        if (cleaned.isEmpty()) return fallback
        return shorten(cleaned)
    }

    private fun shorten(text: String): String {
        if (codePoints(text) <= MAX_NAME_LENGTH) return text
        // Keep MAX_NAME_LENGTH - 1 code points, then the ellipsis.
        var end = 0
        var kept = 0
        while (end < text.length && kept < MAX_NAME_LENGTH - 1) {
            end += if (text[end].isHighSurrogate() && end + 1 < text.length && text[end + 1].isLowSurrogate()) 2 else 1
            kept++
        }
        var cut = text.substring(0, end)
        // Do not end on a joiner (half of a combined emoji) or a dangling space.
        while (cut.isNotEmpty() && (cut.last() == ZWJ || cut.last() == ' ' || cut.last().isHighSurrogate())) {
            cut = cut.dropLast(1)
        }
        return cut + ELLIPSIS
    }

    private fun codePoints(text: String): Int {
        var count = 0
        var i = 0
        while (i < text.length) {
            i += if (text[i].isHighSurrogate() && i + 1 < text.length && text[i + 1].isLowSurrogate()) 2 else 1
            count++
        }
        return count
    }

    /** LRE, RLE, PDF, LRO, RLO and LRI, RLI, FSI, PDI. */
    private val BIDI_CONTROLS = setOf(
        '‪', '‫', '‬', '‭', '‮', '⁦', '⁧', '⁨', '⁩',
    )
}
