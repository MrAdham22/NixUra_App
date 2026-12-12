package com.adhamelgendy.nixura.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "good_habits", indices = [Index(value = ["sync_id"], unique = true)])
data class GoodHabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "daily_target") val dailyTarget: Int,
    @ColumnInfo(name = "color_argb") val colorArgb: Long? = null,
    @ColumnInfo(name = "created_at") val createdAtEpochMillis: Long,
    @ColumnInfo(name = "archived_at") val archivedAtEpochMillis: Long? = null,
    @ColumnInfo(name = "sync_id", defaultValue = "") val syncId: String = newSyncId(),
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAtEpochMillis: Long = createdAtEpochMillis,
    @ColumnInfo(name = "deleted_at") val deletedAtEpochMillis: Long? = null,
    @ColumnInfo(name = "dirty", defaultValue = "1") val dirty: Boolean = true,
    /** `null` = daily habit; 1..7 = done on this many days a week (Saturday to Friday). */
    @ColumnInfo(name = "weekly_target") val weeklyTarget: Int? = null,
    /** [com.adhamelgendy.nixura.domain.theme.HabitTheme.storageKey]; null until detected (rows from before v8). */
    @ColumnInfo(name = "theme") val theme: String? = null,
    /** Water habits only: the daily goal in ml, the cup size in ml and the unit it is shown in. */
    @ColumnInfo(name = "water_goal_ml") val waterGoalMl: Int? = null,
    @ColumnInfo(name = "water_serving_ml") val waterServingMl: Int? = null,
    @ColumnInfo(name = "water_unit") val waterUnit: String? = null,
    /** Reminder choices (v9, phase C). All null = not chosen: the defaults for the habit's type apply. */
    @ColumnInfo(name = "reminder_enabled") val reminderEnabled: Boolean? = null,
    @ColumnInfo(name = "reminder_time") val reminderTime: Int? = null,
    @ColumnInfo(name = "reminder_window_start") val reminderWindowStart: Int? = null,
    @ColumnInfo(name = "reminder_window_end") val reminderWindowEnd: Int? = null,
    @ColumnInfo(name = "reminder_paused_until") val reminderPausedUntil: Long? = null,
    /** Weekly habits' picked weekdays (v11; bit 0 = Saturday). Null = automatic days. */
    @ColumnInfo(name = "weekly_days") val weeklyDays: Int? = null,
    /** Minutes between a habit's repeating reminders (v12). Null = the default for its type. */
    @ColumnInfo(name = "reminder_interval") val reminderInterval: Int? = null,
    /** Place on the Build tab and Home, set by long-press dragging (v13). Lower first; ties fall back to creation order. */
    @ColumnInfo(name = "sort_order", defaultValue = "0") val sortOrder: Int = 0,
    /** Set reminder times of day (v14), minutes after midnight, comma-separated ("540,780"). Null = every interval. */
    @ColumnInfo(name = "reminder_times") val reminderTimes: String? = null,
)

/** [syncId] is `<good habit sync id>:<day>`, so two devices logging the same day update one row instead of adding two. */
@Entity(
    tableName = "good_habit_logs",
    indices = [Index(value = ["good_habit_id", "day_index"], unique = true), Index(value = ["sync_id"], unique = true)],
)
data class GoodHabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "good_habit_id") val goodHabitId: Long,
    @ColumnInfo(name = "day_index") val dayIndex: Long,
    val count: Int,
    @ColumnInfo(name = "sync_id", defaultValue = "") val syncId: String,
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAtEpochMillis: Long,
    @ColumnInfo(name = "deleted_at") val deletedAtEpochMillis: Long? = null,
    @ColumnInfo(name = "dirty", defaultValue = "1") val dirty: Boolean = true,
)

/**
 * [source] is LOCAL for events made in the app, or GOOGLE / NOTION for imported ones; imported events are matched by
 * (`source`, [externalId]) so a re-import updates the same row instead of adding a copy.
 */
@Entity(
    tableName = "events",
    indices = [Index(value = ["sync_id"], unique = true), Index(value = ["source", "external_id"], unique = true)],
)
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    @ColumnInfo(name = "target_at") val targetAtEpochMillis: Long,
    /** Comma-separated lead times in millis, e.g. "0,3600000,86400000". Empty = no reminders. */
    val reminders: String,
    @ColumnInfo(name = "created_at") val createdAtEpochMillis: Long,
    @ColumnInfo(name = "sync_id", defaultValue = "") val syncId: String = newSyncId(),
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAtEpochMillis: Long = createdAtEpochMillis,
    @ColumnInfo(name = "deleted_at") val deletedAtEpochMillis: Long? = null,
    @ColumnInfo(name = "dirty", defaultValue = "1") val dirty: Boolean = true,
    // Imported events (v5)
    @ColumnInfo(name = "source", defaultValue = "LOCAL") val source: String = "LOCAL",
    @ColumnInfo(name = "external_id") val externalId: String? = null,
    @ColumnInfo(name = "external_updated_at") val externalUpdatedAtEpochMillis: Long? = null,
    @ColumnInfo(name = "all_day", defaultValue = "0") val allDay: Boolean = false,
)

/** One coach chat. [title] is the user's first message, empty until they send one. Stays on this phone; not synced. */
@Entity(tableName = "coach_conversations")
data class CoachConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "created_at") val createdAtEpochMillis: Long,
    @ColumnInfo(name = "updated_at") val updatedAtEpochMillis: Long,
)

@Entity(tableName = "coach_messages", indices = [Index(value = ["conversation_id"])])
data class CoachMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "conversation_id", defaultValue = "0") val conversationId: Long,
    val role: String,
    val text: String,
    @ColumnInfo(name = "created_at") val createdAtEpochMillis: Long,
    /** Progress cards shown under an AI reply: comma-separated keys such as "quit:12,good:3,overview". Null = none. */
    val visuals: String? = null,
)

@Entity(tableName = "preferences")
data class PreferenceEntity(
    @PrimaryKey @ColumnInfo(name = "pref_key") val key: String,
    @ColumnInfo(name = "pref_value") val value: String,
)
