package com.adhamelgendy.nixura.domain.notification.copy

/**
 * Chooses which template of a pool a notification uses: random-looking, but **stable** for the same notification and
 * the same history, and never one of the last [NO_REPEAT] templates **shown** for that type.
 *
 * Why seeded and not random: planners re-plan very often (every log, the minute tick, app start). A random pick would
 * change the text of an already-armed notification on every re-plan. Seeding with the notification's key keeps it
 * the same; it only changes when the history changes (another message of that type was shown), which is exactly
 * when it must move to stay fresh.
 *
 * Pure and deterministic on every platform (its own hash, not `String.hashCode`).
 */
object NotificationCopyPicker {

    /** How many of the latest shown templates of one type are avoided. */
    const val NO_REPEAT = 4

    /**
     * @param type the message type (its pool is [pool]).
     * @param seedKey the notification's stable key (`PlannedNotification.key`).
     * @param pool the type's templates, from [NotificationCopy.copyPool].
     * @param recent indices shown for this type, **newest first** (from [NotificationCopyHistoryRepository.recent]).
     *   Indices outside the pool (an older app version had a longer pool) are ignored.
     * @param supplied the placeholders the caller can fill ([CopyValues.supplied]): templates needing others are skipped.
     * @param alsoAvoid indices to avoid on top of [recent], e.g. what other notifications of the same plan already
     *   took ([pickEach] does this).
     * @return the chosen template, or `null` when no template of the pool can be filled with [supplied].
     *
     * A pool too small to avoid everything is handled: the least important entries are let go one by one (this
     * plan's own picks first, then the oldest shown) until something is left, so the pick still never equals the
     * very last one shown when the pool has at least two usable templates.
     */
    fun pick(
        type: NotificationCopyType,
        seedKey: String,
        pool: List<CopyTemplate>,
        recent: List<Int>,
        supplied: Set<CopyPlaceholder>,
        alsoAvoid: Collection<Int> = emptyList(),
    ): CopyRef? {
        val usable = pool.indices.filter { supplied.containsAll(pool[it].placeholders) }
        if (usable.isEmpty()) return null
        // Most important to avoid first: the newest shown, then the older ones, then this plan's own picks.
        val avoidOrder = (recent.take(NO_REPEAT) + alsoAvoid).distinct().filter { it in usable }
        var keep = avoidOrder.size
        var fresh = usable - avoidOrder.toSet()
        while (fresh.isEmpty() && keep > 0) {
            keep--
            fresh = usable - avoidOrder.take(keep).toSet()
        }
        val seed = hash("${type.name}|$seedKey")
        return CopyRef(type, fresh[(seed % fresh.size.toULong()).toInt()])
    }

    /**
     * Picks for several notifications of one type in one plan, so they also differ from each other (in [seedKeys]
     * order). Keys with no usable template are left out of the result.
     */
    fun pickEach(
        type: NotificationCopyType,
        seedKeys: List<String>,
        pool: List<CopyTemplate>,
        recent: List<Int>,
        supplied: Set<CopyPlaceholder>,
    ): Map<String, CopyRef> {
        val taken = mutableListOf<Int>()
        val result = LinkedHashMap<String, CopyRef>()
        for (key in seedKeys) {
            val ref = pick(type, key, pool, recent, supplied, alsoAvoid = taken) ?: continue
            taken += ref.index
            result[key] = ref
        }
        return result
    }

    /** FNV-1a, 64-bit, over the UTF-16 code units: the same number on Android and iOS. */
    private fun hash(text: String): ULong {
        var h = 0xcbf29ce484222325uL
        for (c in text) {
            h = h xor c.code.toULong()
            h *= 0x100000001b3uL
        }
        // Mix the high bits down, so small pools do not depend on the low bits alone.
        h = h xor (h shr 33)
        h *= 0xff51afd7ed558ccduL
        h = h xor (h shr 33)
        return h
    }
}

/** The result of [NotificationCopyComposer.compose]: the text to show and the template it came from. */
data class ComposedCopy(val title: String, val body: String, val ref: CopyRef)

/**
 * The one call planners need: pick a template (no repeats), fill it, and return the text with its [CopyRef]
 * (to put on `PlannedNotification.copy`, so the delivery gets recorded).
 *
 * ```
 * val copy = copyProvider.forLanguage(language)
 * val composed = NotificationCopyComposer.compose(
 *     copy, NotificationCopyType.DUE_REMINDER, seedKey = key,
 *     values = CopyValues(habit = name, count = toDo, daysLeft = daysLeftInWeek),
 *     recent = recent[NotificationCopyType.DUE_REMINDER].orEmpty(),
 * ) ?: return fallback
 * PlannedNotification(key, at, composed.title, composed.body, copy = composed.ref)
 * ```
 */
object NotificationCopyComposer {

    /** `null` only when no template of the pool can be filled with [values] (the caller keeps its own text then). */
    fun compose(
        copy: NotificationCopy,
        type: NotificationCopyType,
        seedKey: String,
        values: CopyValues,
        recent: List<Int>,
        alsoAvoid: Collection<Int> = emptyList(),
    ): ComposedCopy? {
        val pool = copy.copyPool(type)
        val ref = NotificationCopyPicker.pick(type, seedKey, pool, recent, values.supplied, alsoAvoid) ?: return null
        val filled = NotificationCopyFiller.fill(type, pool[ref.index], values, copy)
        return ComposedCopy(filled.title, filled.body, ref)
    }
}
