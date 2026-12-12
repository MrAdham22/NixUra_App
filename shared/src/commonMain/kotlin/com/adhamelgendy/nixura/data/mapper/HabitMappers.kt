package com.adhamelgendy.nixura.data.mapper

import com.adhamelgendy.nixura.data.local.entity.CoachMessageEntity
import com.adhamelgendy.nixura.data.local.entity.EventEntity
import com.adhamelgendy.nixura.data.local.entity.GoodHabitEntity
import com.adhamelgendy.nixura.data.local.entity.GoodHabitLogEntity
import com.adhamelgendy.nixura.data.local.entity.HabitEntity
import com.adhamelgendy.nixura.data.local.entity.HabitEventEntity
import com.adhamelgendy.nixura.domain.model.CoachMessage
import com.adhamelgendy.nixura.domain.model.CoachRole
import com.adhamelgendy.nixura.domain.model.Event
import com.adhamelgendy.nixura.domain.model.EventCategory
import com.adhamelgendy.nixura.domain.model.EventSource
import com.adhamelgendy.nixura.domain.model.GoodHabit
import com.adhamelgendy.nixura.domain.model.GoodHabitLog
import com.adhamelgendy.nixura.domain.reminder.HabitReminderRules
import com.adhamelgendy.nixura.domain.theme.HabitTheme
import com.adhamelgendy.nixura.domain.theme.WaterGoal
import com.adhamelgendy.nixura.domain.theme.WaterUnit
import com.adhamelgendy.nixura.domain.model.Habit
import com.adhamelgendy.nixura.domain.model.HabitEvent
import com.adhamelgendy.nixura.domain.model.HabitEventType
import com.adhamelgendy.nixura.domain.money.CostUnit
import com.adhamelgendy.nixura.domain.money.HabitCost

fun HabitEntity.toDomain(): Habit = Habit(
    id = id,
    name = name,
    createdAtEpochMillis = createdAtEpochMillis,
    archivedAtEpochMillis = archivedAtEpochMillis,
    colorArgb = colorArgb,
    cost = costOrNull(),
    hideNameOutside = hideNameOutside,
)

/** A half-written or unreadable tracker (unknown unit, zero amounts) counts as no tracker, never as a crash. */
fun HabitEntity.costOrNull(): HabitCost? {
    val unit = CostUnit.entries.firstOrNull { it.name == costUnit } ?: return null
    return runCatching {
        HabitCost(
            item = costItem.orEmpty(),
            unit = unit,
            unitsPerDay = costUnitsPerDay ?: return null,
            pricePerPackMinor = costPriceMinor ?: return null,
            unitsPerPack = costUnitsPerPack ?: 1,
            currency = costCurrency ?: return null,
            perDayInPacks = costPerDayInPacks ?: false,
        )
    }.getOrNull()
}

/** Writes [cost] into the entity's tracker columns (`null` clears them). */
fun HabitEntity.withCost(cost: HabitCost?): HabitEntity = copy(
    costItem = cost?.item,
    costUnit = cost?.unit?.name,
    costUnitsPerDay = cost?.unitsPerDay,
    costPriceMinor = cost?.pricePerPackMinor,
    costUnitsPerPack = cost?.unitsPerPack,
    costCurrency = cost?.currency,
    costPerDayInPacks = cost?.perDayInPacks,
)

fun HabitEventEntity.toDomain(): HabitEvent = HabitEvent(
    id = id,
    habitId = habitId,
    type = HabitEventType.valueOf(eventType),
    occurredAtEpochMillis = occurredAtEpochMillis,
)

fun HabitEventType.toStorageValue(): String = name

/** [theme] is the stored one, or the one detected for a row that has none yet. */
fun GoodHabitEntity.toDomain(theme: HabitTheme): GoodHabit = GoodHabit(
    id = id,
    name = name,
    dailyTarget = dailyTarget,
    colorArgb = colorArgb,
    createdAtEpochMillis = createdAtEpochMillis,
    archivedAtEpochMillis = archivedAtEpochMillis,
    weeklyTarget = weeklyTarget,
    theme = theme,
    water = if (theme == HabitTheme.WATER && weeklyTarget == null) storedWaterGoal() ?: WaterGoal.defaultFor(dailyTarget) else null,
    reminder = com.adhamelgendy.nixura.domain.reminder.HabitReminderSettings(
        enabled = reminderEnabled,
        timeMinutes = reminderTime,
        windowStartMinutes = reminderWindowStart,
        windowEndMinutes = reminderWindowEnd,
        pausedUntilEpochMillis = reminderPausedUntil,
        intervalMinutes = reminderInterval,
        timesMinutes = ReminderTimesCodec.decode(reminderTimes),
    ),
    weeklyDays = if (weeklyTarget != null) com.adhamelgendy.nixura.domain.calculator.WeekDays.sanitize(weeklyDays) else null,
)

/** The stored goal, or null when there is none or it is out of range (e.g. a hand-edited synced record). */
private fun GoodHabitEntity.storedWaterGoal(): WaterGoal? {
    val goal = waterGoalMl ?: return null
    return runCatching {
        WaterGoal(goal, waterServingMl ?: WaterGoal.DEFAULT_SERVING_ML, WaterUnit.fromStorageKey(waterUnit) ?: WaterUnit.CUPS)
    }.getOrNull()
}

fun GoodHabitEntity.storedTheme(): HabitTheme? = HabitTheme.fromStorageKey(theme)

fun GoodHabitLogEntity.toDomain(): GoodHabitLog = GoodHabitLog(goodHabitId, dayIndex, count, updatedAtEpochMillis)

fun EventEntity.toDomain(): Event = Event(
    id = id,
    title = title,
    category = EventCategory.entries.firstOrNull { it.name == category } ?: EventCategory.OTHER,
    targetAtEpochMillis = targetAtEpochMillis,
    reminderLeadMillis = decodeReminders(reminders),
    createdAtEpochMillis = createdAtEpochMillis,
    source = EventSource.entries.firstOrNull { it.name == source } ?: EventSource.LOCAL,
    allDay = allDay,
)

fun CoachMessageEntity.toDomain(): CoachMessage = CoachMessage(
    id = id,
    role = if (role == CoachRole.USER.name) CoachRole.USER else CoachRole.COACH,
    text = text,
    createdAtEpochMillis = createdAtEpochMillis,
    visuals = visuals?.split(',')?.filter { it.isNotBlank() }.orEmpty(),
)

fun encodeReminders(leads: List<Long>): String = leads.distinct().sortedDescending().joinToString(",")

fun decodeReminders(raw: String): List<Long> =
    raw.split(',').mapNotNull { it.trim().toLongOrNull() }.filter { it >= 0 }

/** Set reminder times as stored in Room and synced: "540,780". Empty or unreadable = no set times. */
internal object ReminderTimesCodec {
    fun encode(times: List<Int>): String? = HabitReminderRules.cleanTimes(times).takeIf { it.isNotEmpty() }?.joinToString(",")

    fun decode(stored: String?): List<Int> =
        HabitReminderRules.cleanTimes(stored.orEmpty().split(',').mapNotNull { it.trim().toIntOrNull() })
}
