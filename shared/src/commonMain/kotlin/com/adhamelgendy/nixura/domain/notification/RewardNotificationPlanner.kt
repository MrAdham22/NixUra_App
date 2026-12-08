package com.adhamelgendy.nixura.domain.notification

import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.notification.copy.CopyPlaceholder
import com.adhamelgendy.nixura.domain.notification.copy.CopyValues
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopy
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyComposer
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyProvider
import com.adhamelgendy.nixura.domain.notification.copy.NotificationCopyType
import com.adhamelgendy.nixura.domain.privacy.OutsideAppPrivacy
import com.adhamelgendy.nixura.domain.reward.HabitHistories
import com.adhamelgendy.nixura.domain.reward.HabitJourney
import com.adhamelgendy.nixura.domain.reward.HabitKind
import com.adhamelgendy.nixura.domain.reward.Reward
import com.adhamelgendy.nixura.domain.reward.RewardKeys
import com.adhamelgendy.nixura.domain.reward.RewardQueue
import com.adhamelgendy.nixura.domain.reward.RewardRules
import com.adhamelgendy.nixura.domain.time.DayCalculator

/** The words a reward notification needs besides the copy pools. Implemented from the app's `Strings`. */
interface RewardNotificationText {
    /** The reward's display name ("Hilal", "Further Than Ever"), in the user's language. */
    fun rewardName(kind: HabitKind, reward: Reward): String

    /** What a lock screen that hides sensitive content shows. Never a name. */
    val rewardLockScreenTitle: String
}

/** The wording for a resolved language ("en" / "ar"). */
fun interface RewardNotificationTextProvider {
    fun forLanguage(language: String): RewardNotificationText
}

/**
 * Plans the badge notifications (owner decision 2026-12-07: they replace the quit streak-milestone notifications).
 * Pure: the same data, history and sets give the same notifications, so re-planning often never changes or repeats one.
 *
 * Two sources:
 * - [planAhead]: quit-habit rewards happen at known moments (the start plus whole days, if no slip comes first), so
 *   they are planned ahead like the milestones were: the next [AHEAD_PER_HABIT] of each habit, worked out by running
 *   the habit's history forward ([HabitHistories.quit] at a later "now"). Coins, comebacks and records alike.
 * - [dueNow]: good-habit rewards come from a log (a widget "+" or a notification button while no screen is open), so
 *   `NotificationSyncService.syncOnce` posts them at once.
 *
 * Never twice: a reward already seen in the app ([seen]) or already notified ([notified]) is left out, and so is a
 * reward earned before its habit was added (a backdated start: the app shows a summary instead, [RewardQueue]).
 *
 * Grouping: rewards whose moments fall within [GROUP_WINDOW_MILLIS] of the first one make one notification
 * ([NotificationCopyType.BADGES_EARNED] with `{count}`); a lone reward gets [NotificationCopyType.BADGE_EARNED] with
 * `{badge}`. `{habit}` is only filled when every reward is one habit's, and for a quit habit only with
 * [OutsideAppPrivacy.nameOutside] (then [PlannedNotification.namedHabitId] says whose name it shows). On delivery,
 * everything due at that moment is folded into one more time ([merge], from `NotificationSyncService.syncOnce`).
 */
class RewardNotificationPlanner(
    private val days: DayCalculator,
    private val copies: NotificationCopyProvider,
    private val texts: RewardNotificationTextProvider,
) {
    private data class Candidate(val kind: HabitKind, val habitId: Long, val shownName: String?, val reward: Reward, val at: Long) {
        val key: String get() = RewardKeys.of(kind, habitId, reward)
    }

    /**
     * Every reward moment of each quit habit, past and planned (keyed by habit id). The milestone notifications use it
     * to stay quiet where a reward notification already speaks (one notification per moment, never both).
     */
    fun momentsByHabit(nowMillis: Long, badHabits: List<HabitTracking>): Map<Long, Set<Long>> =
        badHabits.associate { item -> item.habit.id to projected(item, nowMillis).mapNotNull { it.atMillis }.toSet() }

    /** The quit-habit reward notifications to arm (and the ones up to [NotificationArming.LATE_GRACE_MILLIS] late). */
    fun planAhead(
        nowMillis: Long,
        language: String,
        badHabits: List<HabitTracking>,
        seen: Set<String>?,
        notified: Set<String>,
        recent: Map<NotificationCopyType, List<Int>>,
    ): List<PlannedNotification> {
        // Before the first run of the rewards screen nothing counts as seen yet: plan only what is still to come.
        val lateLimit = if (seen == null) nowMillis else nowMillis - NotificationArming.LATE_GRACE_MILLIS
        val candidates = badHabits.flatMap { item ->
            val added = item.habit.createdAtEpochMillis
            val open = projected(item, nowMillis).mapNotNull { reward ->
                val at = reward.atMillis ?: return@mapNotNull null
                Candidate(HabitKind.QUIT, item.habit.id, OutsideAppPrivacy.nameOutside(item.habit), reward, at)
            }.filter { c ->
                c.at > lateLimit && c.at > added + RewardQueue.ADDED_GRACE_MILLIS &&
                    c.key !in seen.orEmpty() && c.key !in notified
            }.sortedBy { it.at }
            open.filter { it.at <= nowMillis } + open.filter { it.at > nowMillis }.take(AHEAD_PER_HABIT)
        }.sortedWith(compareBy({ it.at }, { it.key }))
        val picked = mutableMapOf<NotificationCopyType, MutableList<Int>>()
        return clusters(candidates).map { group -> notificationFor(group, group.last().at, language, recent, picked) }
    }

    /**
     * The good-habit rewards earned since the last check and not notified or seen yet, as one notification to post
     * now; `null` when there is none. Only today's and yesterday's rewards (a log can complete yesterday), so an old
     * reward that was never opened is not announced weeks later. `null` before the first run of the rewards screen
     * ([seen] `null`): that run takes everything already earned as seen (no flood after the update).
     */
    fun dueNow(
        nowMillis: Long,
        language: String,
        journeys: List<HabitJourney>,
        seen: Set<String>?,
        notified: Set<String>,
        recent: Map<NotificationCopyType, List<Int>>,
    ): PlannedNotification? {
        if (seen == null) return null
        val today = days.dayIndexOf(nowMillis)
        val due = journeys.filter { it.kind == HabitKind.GOOD }.flatMap { j ->
            j.rewards.filter { r ->
                val key = j.keyOf(r)
                key !in seen && key !in notified && r.day >= today - 1 && !RewardQueue.isRetroactive(j, r, days::dayIndexOf)
            }.map { Candidate(HabitKind.GOOD, j.habitId, j.name, it, nowMillis) }
        }
        if (due.isEmpty()) return null
        return notificationFor(due, nowMillis, language, recent, mutableMapOf())
    }

    /**
     * Folds reward notifications that came due together (one alarm delivery, late alarms the OS batched, a clock
     * change) into one, so the user never gets several at once. One item is returned as it is; several become
     * [NotificationCopyType.BADGES_EARNED] with the total count and no name (they may be different habits).
     */
    fun merge(due: List<PlannedNotification>, language: String, recent: Map<NotificationCopyType, List<Int>>): PlannedNotification? {
        if (due.size <= 1) return due.firstOrNull()
        val keys = due.flatMap { rewardKeysOf(it.key) }.distinct()
        val copy = copies.forLanguage(language)
        val text = texts.forLanguage(language)
        val key = keyOf(keys)
        val type = NotificationCopyType.BADGES_EARNED
        val composed = NotificationCopyComposer.compose(copy, type, key, CopyValues(count = keys.size), recent[type].orEmpty())
        return PlannedNotification(
            key = key,
            triggerAtEpochMillis = due.maxOf { it.triggerAtEpochMillis },
            title = composed?.title ?: text.rewardLockScreenTitle,
            body = composed?.body.orEmpty(),
            kind = NotificationKind.REWARD,
            targetId = due.map { it.targetId }.distinct().singleOrNull(),
            publicTitle = text.rewardLockScreenTitle,
            copy = composed?.ref,
        )
    }

    /** A quit habit's rewards as they will be if no slip comes before [HORIZON_DAYS] from now. */
    private fun projected(item: HabitTracking, nowMillis: Long): List<Reward> {
        if (item.tracking.activePeriodStartEpochMillis == null) return emptyList()
        val later = nowMillis + HORIZON_DAYS * DAY_MILLIS
        return RewardRules.rewardsOf(HabitHistories.quit(item.events, later, days::dayIndexOf))
    }

    /** Splits time-ordered candidates into groups: each group spans at most [GROUP_WINDOW_MILLIS] from its first one. */
    private fun clusters(sorted: List<Candidate>): List<List<Candidate>> = buildList {
        var group = mutableListOf<Candidate>()
        for (c in sorted) {
            if (group.isNotEmpty() && c.at - group.first().at > GROUP_WINDOW_MILLIS) {
                add(group)
                group = mutableListOf()
            }
            group += c
        }
        if (group.isNotEmpty()) add(group)
    }

    private fun notificationFor(
        group: List<Candidate>,
        at: Long,
        language: String,
        recent: Map<NotificationCopyType, List<Int>>,
        picked: MutableMap<NotificationCopyType, MutableList<Int>>,
    ): PlannedNotification {
        val copy = copies.forLanguage(language)
        val text = texts.forLanguage(language)
        val key = keyOf(group.map { it.key })
        val habits = group.map { it.kind to it.habitId }.distinct()
        val one = habits.singleOrNull()
        // A quit habit's name only as OutsideAppPrivacy gave it (null when hidden: then no template asks for it).
        val habitName = if (one != null) group.first().shownName else null
        val type = if (group.size == 1) NotificationCopyType.BADGE_EARNED else NotificationCopyType.BADGES_EARNED
        val values = if (group.size == 1) {
            CopyValues(habit = habitName, badge = text.rewardName(group[0].kind, group[0].reward))
        } else {
            CopyValues(habit = habitName, count = group.size)
        }
        val taken = picked.getOrPut(type) { mutableListOf() }
        val composed = NotificationCopyComposer.compose(copy, type, key, values, recent[type].orEmpty(), alsoAvoid = taken)
        composed?.let { taken += it.ref.index }
        return PlannedNotification(
            key = key,
            triggerAtEpochMillis = at,
            title = composed?.title ?: text.rewardLockScreenTitle,
            body = composed?.body.orEmpty(),
            kind = NotificationKind.REWARD,
            targetId = one?.second,
            publicTitle = text.rewardLockScreenTitle,
            namedHabitId = one?.second?.takeIf { one.first == HabitKind.QUIT && habitName != null && composed.usesHabit(copy) },
            copy = composed?.ref,
        )
    }

    /** True when the template chosen fills `{habit}`: only then does the text carry the name. */
    private fun com.adhamelgendy.nixura.domain.notification.copy.ComposedCopy?.usesHabit(copy: NotificationCopy): Boolean =
        this != null && CopyPlaceholder.HABIT in copy.copyPool(ref.type)[ref.index].placeholders

    companion object {
        /** Rewards this close together make one notification. Wide enough for one log or one slip-free hour. */
        const val GROUP_WINDOW_MILLIS = 5 * 60_000L

        /** Planned rewards per quit habit, beyond any already due. Re-planning moves the window along. */
        const val AHEAD_PER_HABIT = 2

        /** How far a quit habit is run forward: past the last coin (365 days). */
        const val HORIZON_DAYS = 400L

        private const val DAY_MILLIS = 86_400_000L
        private const val SEPARATOR = "|"

        /** The notification key of a group of rewards ("reward:q1:coin:WEEK|q2:coin:HILAL"). */
        fun keyOf(rewardKeys: List<String>): String = NotificationKind.REWARD_PREFIX + rewardKeys.joinToString(SEPARATOR)

        /** The reward keys a reward notification stands for (empty for any other key). */
        fun rewardKeysOf(notificationKey: String): List<String> =
            if (!notificationKey.startsWith(NotificationKind.REWARD_PREFIX)) {
                emptyList()
            } else {
                notificationKey.removePrefix(NotificationKind.REWARD_PREFIX).split(SEPARATOR).filter { it.isNotBlank() }
            }

        /**
         * Whether a reward notification that is due should show: never while the app is on screen (the app plays the
         * moment itself), never before the first run of the rewards screen, and not when every reward in it was
         * already seen in the app (a late alarm after the user opened the app).
         */
        fun shouldPost(rewardKeys: List<String>, seen: Set<String>?, inForeground: Boolean): Boolean =
            !inForeground && seen != null && rewardKeys.any { it !in seen }
    }
}
