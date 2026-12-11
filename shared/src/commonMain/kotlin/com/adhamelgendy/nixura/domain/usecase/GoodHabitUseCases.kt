package com.adhamelgendy.nixura.domain.usecase

import com.adhamelgendy.nixura.domain.reminder.HabitReminderSettings
import com.adhamelgendy.nixura.domain.theme.HabitTheme
import com.adhamelgendy.nixura.domain.theme.HabitThemeDetector
import com.adhamelgendy.nixura.domain.theme.WaterGoal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import com.adhamelgendy.nixura.domain.calculator.WeekDays
import com.adhamelgendy.nixura.domain.calculator.WeeklyGoalCalculator
import com.adhamelgendy.nixura.domain.model.GoodHabit
import com.adhamelgendy.nixura.domain.model.GoodHabitWithLogs
import com.adhamelgendy.nixura.domain.repository.GoodHabitRepository
import com.adhamelgendy.nixura.domain.validation.HabitNameValidator
import kotlinx.coroutines.flow.Flow

const val MAX_DAILY_TARGET = 99
const val MAX_DAILY_COUNT = 999

/** The most a single day can be logged: a weekly habit's day counts once. */
val GoodHabit.maxCountPerDay: Int get() = if (isWeekly) 1 else MAX_DAILY_COUNT

class ObserveGoodHabitsUseCase(private val repository: GoodHabitRepository) {
    operator fun invoke(): Flow<List<GoodHabitWithLogs>> = repository.observeGoodHabits()
}

/** [weeklyTarget] `null` = daily habit with [dailyTarget] times a day; otherwise 1..7 days a week. */
private fun checkTargets(dailyTarget: Int, weeklyTarget: Int?): Int {
    if (weeklyTarget != null) {
        require(weeklyTarget in 1..WeeklyGoalCalculator.MAX_DAYS_PER_WEEK) {
            "Weekly target must be between 1 and ${WeeklyGoalCalculator.MAX_DAYS_PER_WEEK} days"
        }
        return 1
    }
    require(dailyTarget in 1..MAX_DAILY_TARGET) { "Daily target must be between 1 and $MAX_DAILY_TARGET" }
    return dailyTarget
}

/** A weekly habit's target and picked days, kept in agreement. */
private data class WeeklyDaysChoice(val target: Int?, val mask: Int?)

/**
 * Picked weekdays ("Advanced") decide the weekly target: it is the number of days picked, so the two never disagree.
 * A daily habit stores no days. Picking needs at least one day (the form does not allow saving with none).
 */
private fun pickedDaysOf(weeklyTarget: Int?, weeklyDays: Int?): WeeklyDaysChoice {
    if (weeklyTarget == null || weeklyDays == null) return WeeklyDaysChoice(weeklyTarget, null)
    val mask = requireNotNull(WeekDays.sanitize(weeklyDays)) { "Pick at least one day" }
    return WeeklyDaysChoice(WeekDays.count(mask), mask)
}

/**
 * What a saved good habit stores besides its name: its theme (detected once, here) and, for a daily water habit, its
 * goal in ml. A water habit's daily target is always the number of cups its goal needs, so cards, widgets, scores and
 * the calendar keep counting cups.
 */
private data class GoodHabitShape(val dailyTarget: Int, val theme: HabitTheme, val water: WaterGoal?)

private suspend fun shapeOf(
    themes: HabitThemeDetector,
    name: String,
    dailyTarget: Int,
    weeklyTarget: Int?,
    water: WaterGoal?,
): GoodHabitShape {
    // The first detection builds the catalog index: keep it off the caller's (main) thread.
    val theme = withContext(Dispatchers.Default) { themes.themeFor(name) }
    val target = checkTargets(dailyTarget, weeklyTarget)
    if (theme != HabitTheme.WATER || weeklyTarget != null) return GoodHabitShape(target, theme, null)
    val goal = water ?: WaterGoal.defaultFor(target)
    return GoodHabitShape(goal.servingsPerDay.coerceAtMost(MAX_DAILY_TARGET), theme, goal)
}

/**
 * [water] is the goal chosen on the form; null = N cups of 250 ml from [dailyTarget]. Ignored unless it is water.
 * [remindersOn] is the form's "Reminders on, change anytime" switch (every new habit): `false` stores the
 * user's "off"; `null` / `true` keep the default (on). [reminder] stores reminder choices made elsewhere (a voice
 * note's "every 3 hours during the day"); it is ignored when [remindersOn] is `false`.
 */
class CreateGoodHabitUseCase(private val repository: GoodHabitRepository, private val themes: HabitThemeDetector) {
    suspend operator fun invoke(
        name: String,
        dailyTarget: Int,
        colorArgb: Long?,
        weeklyTarget: Int? = null,
        water: WaterGoal? = null,
        remindersOn: Boolean? = null,
        weeklyDays: Int? = null,
        reminder: HabitReminderSettings? = null,
    ): Result<Long> =
        HabitNameValidator.validate(name).mapCatching { valid ->
            val shape = shapeOf(themes, valid, dailyTarget, weeklyTarget, water)
            val days = pickedDaysOf(weeklyTarget, weeklyDays)
            val id = repository.create(valid, shape.dailyTarget, colorArgb, days.target, shape.theme, shape.water, days.mask)
            when {
                remindersOn == false -> repository.setReminder(id, HabitReminderSettings(enabled = false))
                reminder != null -> repository.setReminder(id, reminder)
            }
            id
        }
}

/** Renaming re-detects the theme, so "Walk" renamed to "Drink water" turns into a water habit. */
class UpdateGoodHabitUseCase(private val repository: GoodHabitRepository, private val themes: HabitThemeDetector) {
    suspend operator fun invoke(
        id: Long,
        name: String,
        dailyTarget: Int,
        colorArgb: Long?,
        weeklyTarget: Int? = null,
        water: WaterGoal? = null,
        weeklyDays: Int? = null,
    ): Result<Unit> =
        HabitNameValidator.validate(name).mapCatching { valid ->
            require(id > 0) { "Invalid habit id" }
            val shape = shapeOf(themes, valid, dailyTarget, weeklyTarget, water)
            val days = pickedDaysOf(weeklyTarget, weeklyDays)
            repository.update(id, valid, shape.dailyTarget, colorArgb, days.target, shape.theme, shape.water, days.mask)
        }
}

class SetGoodHabitCountUseCase(private val repository: GoodHabitRepository) {
    /** [maxPerDay] is [GoodHabit.maxCountPerDay]: 1 for a weekly habit. */
    suspend operator fun invoke(id: Long, dayIndex: Long, count: Int, maxPerDay: Int = MAX_DAILY_COUNT): Result<Unit> = runCatching {
        require(id > 0) { "Invalid habit id" }
        repository.setCount(id, dayIndex, count.coerceIn(0, maxPerDay.coerceIn(1, MAX_DAILY_COUNT)))
    }
}
