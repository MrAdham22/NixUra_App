package com.adhamelgendy.nixura.data.sync

import com.adhamelgendy.nixura.data.local.dao.MaintenanceDao
import com.adhamelgendy.nixura.data.local.dao.PreferenceDao
import com.adhamelgendy.nixura.data.local.dao.SyncDao
import com.adhamelgendy.nixura.data.local.entity.EventEntity
import com.adhamelgendy.nixura.data.local.entity.GoodHabitEntity
import com.adhamelgendy.nixura.domain.calculator.WeekDays
import com.adhamelgendy.nixura.data.local.entity.GoodHabitLogEntity
import com.adhamelgendy.nixura.data.local.entity.HabitEntity
import com.adhamelgendy.nixura.data.local.entity.HabitEventEntity
import com.adhamelgendy.nixura.data.local.entity.PreferenceEntity
import com.adhamelgendy.nixura.data.mapper.costOrNull
import com.adhamelgendy.nixura.data.repository.PreferencesRepositoryImpl
import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.sync.SyncLocalStore
import com.adhamelgendy.nixura.domain.sync.SyncRecord
import com.adhamelgendy.nixura.domain.sync.SyncRules
import com.adhamelgendy.nixura.domain.sync.SyncType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable

@Serializable
internal data class HabitPayload(
    val name: String,
    val createdAt: Long,
    val archivedAt: Long? = null,
    val colorArgb: Long? = null,
    /** Money-saved tracker; absent in records from older app versions (= no tracker). */
    val cost: HabitCostPayload? = null,
    /** "Hide name outside the app" (v10), so a second phone does not show the name. Absent in older records = false. */
    val hideNameOutside: Boolean = false,
    /** Place on the Quit tab (v13). Absent in older records: keep this phone's place. */
    val sortOrder: Int? = null,
)

/** A guest's habit joining the same habit in the account: hidden on either stays hidden. */
internal fun hiddenAfterMerge(local: Boolean, remote: Boolean): Boolean = local || remote

@Serializable
internal data class HabitCostPayload(
    val item: String,
    val unit: String,
    val unitsPerDay: Double,
    val priceMinor: Long,
    val unitsPerPack: Int,
    val currency: String,
    val perDayInPacks: Boolean = false,
)

private fun HabitEntity.costPayload(): HabitCostPayload? = costOrNull()?.let {
    HabitCostPayload(it.item, it.unit.name, it.unitsPerDay, it.pricePerPackMinor, it.unitsPerPack, it.currency, it.perDayInPacks)
}

private fun HabitEntity.withCostPayload(p: HabitCostPayload?): HabitEntity = copy(
    costItem = p?.item, costUnit = p?.unit, costUnitsPerDay = p?.unitsPerDay, costPriceMinor = p?.priceMinor,
    costUnitsPerPack = p?.unitsPerPack, costCurrency = p?.currency, costPerDayInPacks = p?.perDayInPacks,
)

@Serializable
internal data class HabitEventPayload(val habitId: String, val type: String, val occurredAt: Long)

@Serializable
internal data class GoodHabitPayload(
    val name: String,
    val dailyTarget: Int,
    val colorArgb: Long? = null,
    val createdAt: Long,
    val archivedAt: Long? = null,
    /** Absent in records from builds before weekly habits: those are daily. */
    val weeklyTarget: Int? = null,
    /** Absent in records from builds before themes: the app detects it from the name. */
    val theme: String? = null,
    val waterGoalMl: Int? = null,
    val waterServingMl: Int? = null,
    val waterUnit: String? = null,
    /** Reminder choices (v9). Absent in records from older builds: "not chosen". */
    val reminderEnabled: Boolean? = null,
    val reminderTime: Int? = null,
    val reminderWindowStart: Int? = null,
    val reminderWindowEnd: Int? = null,
    val reminderPausedUntil: Long? = null,
    /** Picked weekdays of a weekly habit (v11). Absent in records from older builds: automatic days. */
    val weeklyDays: Int? = null,
    /** Minutes between repeating reminders (v12). Absent in records from older builds: the default. */
    val reminderInterval: Int? = null,
    /** Place on the Build tab (v13). Absent in older records: keep this phone's place. */
    val sortOrder: Int? = null,
    /** Set reminder times, "540,780" (v14). Absent in older records: every interval. */
    val reminderTimes: String? = null,
)

@Serializable
internal data class GoodHabitLogPayload(val goodHabitId: String, val dayIndex: Long, val count: Int)

@Serializable
internal data class EventPayload(
    val title: String,
    val category: String,
    val targetAt: Long,
    val reminders: String,
    val createdAt: Long,
    /** Imported events: where from and their id there (absent from older app versions = a local event). */
    val source: String = "LOCAL",
    val externalId: String? = null,
    val externalUpdatedAt: Long? = null,
    val allDay: Boolean = false,
)

@Serializable
internal data class SettingsPayload(
    val darkTheme: Boolean,
    val languageCode: String,
    val notificationsEnabled: Boolean,
    val dailyCheckInMinutes: Int,
)

internal class RoomSyncLocalStore(
    private val dao: SyncDao,
    private val maintenance: MaintenanceDao,
    private val preferences: PreferenceDao,
    private val clock: Clock,
) : SyncLocalStore {

    override fun observePendingCount(): Flow<Int> =
        combine(dao.observeDirtyCount(), preferences.observeAll()) { rows, prefs ->
            rows + if (prefs.any { it.key == PreferencesRepositoryImpl.KEY_SETTINGS_DIRTY && it.value == "1" }) 1 else 0
        }

    override suspend fun pendingCount(): Int = observePendingCount().first()

    override suspend fun pendingRecords(limit: Int): List<SyncRecord> {
        val out = ArrayList<SyncRecord>()
        val room = { limit - out.size }
        dao.dirtyHabits(limit).forEach {
            out += record(SyncType.Habit, it.syncId, it.updatedAtEpochMillis, it.deletedAtEpochMillis, HabitPayload.serializer(), HabitPayload(it.name, it.createdAtEpochMillis, it.archivedAtEpochMillis, it.colorArgb, it.costPayload(), it.hideNameOutside, it.sortOrder))
        }
        if (room() > 0) dao.dirtyGoodHabits(room()).forEach {
            out += record(SyncType.GoodHabit, it.syncId, it.updatedAtEpochMillis, it.deletedAtEpochMillis, GoodHabitPayload.serializer(), GoodHabitPayload(it.name, it.dailyTarget, it.colorArgb, it.createdAtEpochMillis, it.archivedAtEpochMillis, it.weeklyTarget, it.theme, it.waterGoalMl, it.waterServingMl, it.waterUnit, it.reminderEnabled, it.reminderTime, it.reminderWindowStart, it.reminderWindowEnd, it.reminderPausedUntil, it.weeklyDays, it.reminderInterval, it.sortOrder, it.reminderTimes))
        }
        if (room() > 0) dao.dirtyHabitEvents(room()).forEach {
            val parent = dao.habitById(it.habitId)
            if (parent == null) {
                dao.cleanHabitEvent(it.syncId, it.updatedAtEpochMillis)
            } else {
                out += record(SyncType.HabitEvent, it.syncId, it.updatedAtEpochMillis, it.deletedAtEpochMillis, HabitEventPayload.serializer(), HabitEventPayload(parent.syncId, it.eventType, it.occurredAtEpochMillis))
            }
        }
        if (room() > 0) dao.dirtyGoodHabitLogs(room()).forEach {
            val parent = dao.goodHabitById(it.goodHabitId)
            if (parent == null) {
                dao.cleanGoodHabitLog(it.syncId, it.updatedAtEpochMillis) // an old row left behind by a removed habit
            } else {
                out += record(SyncType.GoodHabitLog, it.syncId, it.updatedAtEpochMillis, it.deletedAtEpochMillis, GoodHabitLogPayload.serializer(), GoodHabitLogPayload(parent.syncId, it.dayIndex, it.count))
            }
        }
        if (room() > 0) dao.dirtyEvents(room()).forEach {
            out += record(SyncType.Event, it.syncId, it.updatedAtEpochMillis, it.deletedAtEpochMillis, EventPayload.serializer(), EventPayload(it.title, it.category, it.targetAtEpochMillis, it.reminders, it.createdAtEpochMillis, it.source, it.externalId, it.externalUpdatedAtEpochMillis, it.allDay))
        }
        if (room() > 0) settingsRecord()?.let { out += it }
        return out
    }

    override suspend fun markUploaded(records: List<SyncRecord>) {
        dao.inTransaction {
            for (r in records) {
                when (r.type) {
                    SyncType.Habit -> dao.cleanHabit(r.id, r.updatedAt)
                    SyncType.GoodHabit -> dao.cleanGoodHabit(r.id, r.updatedAt)
                    SyncType.HabitEvent -> dao.cleanHabitEvent(r.id, r.updatedAt)
                    SyncType.GoodHabitLog -> dao.cleanGoodHabitLog(r.id, r.updatedAt)
                    SyncType.Event -> dao.cleanEvent(r.id, r.updatedAt)
                    SyncType.Settings -> if (prefs()[PreferencesRepositoryImpl.KEY_SETTINGS_UPDATED]?.toLongOrNull() == r.updatedAt) {
                        preferences.delete(PreferencesRepositoryImpl.KEY_SETTINGS_DIRTY)
                    }
                }
            }
        }
    }

    override suspend fun applyRemote(records: List<SyncRecord>, cursor: String, adoptGuestData: Boolean) {
        dao.inTransaction {
            val mergedHabits = ArrayList<Long>()
            // Parents first: a child may have arrived before an edit of its parent.
            for (r in records.sortedBy { it.type.ordinal }) {
                when (r.type) {
                    SyncType.Habit -> applyHabit(r, adoptGuestData, mergedHabits)
                    SyncType.GoodHabit -> applyGoodHabit(r, adoptGuestData)
                    SyncType.HabitEvent -> applyHabitEvent(r)
                    SyncType.GoodHabitLog -> applyGoodHabitLog(r)
                    SyncType.Event -> applyEvent(r, adoptGuestData)
                    SyncType.Settings -> applySettings(r)
                }
            }
            mergedHabits.forEach { dao.keepEarliestTrackingStart(it, clock.nowEpochMillis()) }
            if (cursor != cursor()) preferences.upsertAll(listOf(PreferenceEntity(KEY_CURSOR, cursor)))
        }
    }

    override suspend fun cursor(): String = prefs()[KEY_CURSOR] ?: "0"

    override suspend fun lastSyncedAt(): Long? = prefs()[KEY_LAST_SYNCED]?.toLongOrNull()

    override suspend fun setLastSyncedAt(atEpochMillis: Long) {
        preferences.upsertAll(listOf(PreferenceEntity(KEY_LAST_SYNCED, atEpochMillis.toString())))
    }

    override suspend fun clearAccountData() {
        maintenance.clearAll()
        forgetSyncPosition()
        preferences.delete(PreferencesRepositoryImpl.KEY_SETTINGS_DIRTY)
        preferences.delete(PreferencesRepositoryImpl.KEY_NAME)
        preferences.delete(PreferencesRepositoryImpl.KEY_EMAIL)
        preferences.delete(PreferencesRepositoryImpl.KEY_AGE)
        preferences.delete(PreferencesRepositoryImpl.KEY_GENDER)
    }

    override suspend fun detachFromAccount() {
        maintenance.markAllDirty()
        forgetSyncPosition()
        preferences.delete(PreferencesRepositoryImpl.KEY_EMAIL)
    }

    private suspend fun forgetSyncPosition() {
        preferences.delete(KEY_CURSOR)
        preferences.delete(KEY_LAST_SYNCED)
    }

    private suspend fun prefs(): Map<String, String> = preferences.getAll().associate { it.key to it.value }

    private fun <T> record(type: SyncType, id: String, updatedAt: Long, deletedAt: Long?, serializer: KSerializer<T>, payload: T) =
        SyncRecord(type, id, updatedAt, deletedAt != null, SyncJson.encodeToString(serializer, payload))

    /** Null for a payload this version cannot read; the item is skipped rather than failing the whole sync. */
    private fun <T> decode(serializer: KSerializer<T>, r: SyncRecord): T? =
        runCatching { SyncJson.decodeFromString(serializer, r.payload) }.getOrNull()

    private fun wins(localDirty: Boolean, localUpdatedAt: Long, r: SyncRecord) = SyncRules.remoteWins(localDirty, localUpdatedAt, r.updatedAt)

    private fun deletedAt(r: SyncRecord): Long? = if (r.deleted) r.updatedAt else null

    private suspend fun applyHabit(r: SyncRecord, adopt: Boolean, merged: MutableList<Long>) {
        if (r.deleted) {
            dao.habitBySyncId(r.id)?.let { e -> if (wins(e.dirty, e.updatedAtEpochMillis, r)) e.copy(updatedAtEpochMillis = r.updatedAt, deletedAtEpochMillis = r.updatedAt, dirty = false).takeIf { it != e }?.let { dao.updateHabit(it) } }
            return
        }
        val p = decode(HabitPayload.serializer(), r) ?: return
        var existing = dao.habitBySyncId(r.id)
        var mergedHidden: Boolean? = null // set when a guest's habit joins the account's
        if (existing == null && adopt && !r.deleted && p.archivedAt == null) {
            existing = dao.guestHabitNamed(normalize(p.name))?.also {
                dao.rekeyHabit(it.id, r.id)
                merged += it.id
                mergedHidden = hiddenAfterMerge(local = it.hideNameOutside, remote = p.hideNameOutside)
            }?.copy(syncId = r.id)
        }
        if (existing == null) {
            if (!r.deleted) dao.insertHabit(HabitEntity(name = p.name, createdAtEpochMillis = p.createdAt, archivedAtEpochMillis = p.archivedAt, colorArgb = p.colorArgb, hideNameOutside = p.hideNameOutside, sortOrder = p.sortOrder ?: 0, syncId = r.id, updatedAtEpochMillis = r.updatedAt, dirty = false).withCostPayload(p.cost))
            return
        }
        if (!SyncRules.remoteWins(existing.dirty, existing.updatedAtEpochMillis, r.updatedAt)) {
            if (mergedHidden == true && !existing.hideNameOutside) dao.updateHabit(existing.copy(hideNameOutside = true, dirty = true))
            return
        }
        val hidden = mergedHidden ?: p.hideNameOutside
        val upload = hidden != p.hideNameOutside // hidden only on this phone: the account has to learn it
        val updatedAt = if (upload) maxOf(clock.nowEpochMillis(), r.updatedAt + 1) else r.updatedAt
        val updated = existing.copy(name = p.name, createdAtEpochMillis = p.createdAt, archivedAtEpochMillis = p.archivedAt, colorArgb = p.colorArgb, hideNameOutside = hidden, sortOrder = p.sortOrder ?: existing.sortOrder, updatedAtEpochMillis = updatedAt, deletedAtEpochMillis = deletedAt(r), dirty = upload).withCostPayload(p.cost)
        if (updated != existing) dao.updateHabit(updated)
    }

    private suspend fun applyGoodHabit(r: SyncRecord, adopt: Boolean) {
        if (r.deleted) {
            dao.goodHabitBySyncId(r.id)?.let { e -> if (wins(e.dirty, e.updatedAtEpochMillis, r)) e.copy(updatedAtEpochMillis = r.updatedAt, deletedAtEpochMillis = r.updatedAt, dirty = false).takeIf { it != e }?.let { dao.updateGoodHabit(it) } }
            return
        }
        val p = decode(GoodHabitPayload.serializer(), r) ?: return
        var existing = dao.goodHabitBySyncId(r.id)
        if (existing == null && adopt && !r.deleted && p.archivedAt == null) {
            existing = dao.guestGoodHabitNamed(normalize(p.name))?.also {
                dao.rekeyGoodHabit(it.id, r.id)
                dao.rekeyGoodHabitLogs(it.id, r.id)
            }?.copy(syncId = r.id)
        }
        if (existing == null) {
            if (!r.deleted) dao.insertGoodHabit(GoodHabitEntity(name = p.name, dailyTarget = p.dailyTarget, weeklyTarget = p.weeklyTarget?.coerceIn(1, 7), colorArgb = p.colorArgb, theme = p.theme, waterGoalMl = p.waterGoalMl, waterServingMl = p.waterServingMl, waterUnit = p.waterUnit, reminderEnabled = p.reminderEnabled, reminderTime = p.reminderTime, reminderWindowStart = p.reminderWindowStart, reminderWindowEnd = p.reminderWindowEnd, reminderPausedUntil = p.reminderPausedUntil, reminderInterval = p.reminderInterval, reminderTimes = p.reminderTimes, weeklyDays = WeekDays.sanitize(p.weeklyDays), createdAtEpochMillis = p.createdAt, archivedAtEpochMillis = p.archivedAt, sortOrder = p.sortOrder ?: 0, syncId = r.id, updatedAtEpochMillis = r.updatedAt, dirty = false))
            return
        }
        if (!SyncRules.remoteWins(existing.dirty, existing.updatedAtEpochMillis, r.updatedAt)) return
        val updated = existing.copy(name = p.name, dailyTarget = p.dailyTarget, weeklyTarget = p.weeklyTarget?.coerceIn(1, 7), colorArgb = p.colorArgb, theme = p.theme, waterGoalMl = p.waterGoalMl, waterServingMl = p.waterServingMl, waterUnit = p.waterUnit, reminderEnabled = p.reminderEnabled, reminderTime = p.reminderTime, reminderWindowStart = p.reminderWindowStart, reminderWindowEnd = p.reminderWindowEnd, reminderPausedUntil = p.reminderPausedUntil, reminderInterval = p.reminderInterval, reminderTimes = p.reminderTimes, weeklyDays = WeekDays.sanitize(p.weeklyDays), createdAtEpochMillis = p.createdAt, archivedAtEpochMillis = p.archivedAt, sortOrder = p.sortOrder ?: existing.sortOrder, updatedAtEpochMillis = r.updatedAt, deletedAtEpochMillis = deletedAt(r), dirty = false)
        if (updated != existing) dao.updateGoodHabit(updated)
    }

    private suspend fun applyHabitEvent(r: SyncRecord) {
        if (r.deleted) {
            dao.habitEventBySyncId(r.id)?.let { e -> if (wins(e.dirty, e.updatedAtEpochMillis, r)) e.copy(updatedAtEpochMillis = r.updatedAt, deletedAtEpochMillis = r.updatedAt, dirty = false).takeIf { it != e }?.let { dao.updateHabitEvent(it) } }
            return
        }
        val p = decode(HabitEventPayload.serializer(), r) ?: return
        val existing = dao.habitEventBySyncId(r.id)
        if (existing == null) {
            val parent = dao.habitBySyncId(p.habitId) ?: return
            if (!r.deleted) dao.insertHabitEvent(HabitEventEntity(habitId = parent.id, eventType = p.type, occurredAtEpochMillis = p.occurredAt, syncId = r.id, updatedAtEpochMillis = r.updatedAt, dirty = false))
            return
        }
        if (!SyncRules.remoteWins(existing.dirty, existing.updatedAtEpochMillis, r.updatedAt)) return
        val updated = existing.copy(eventType = p.type, occurredAtEpochMillis = p.occurredAt, updatedAtEpochMillis = r.updatedAt, deletedAtEpochMillis = deletedAt(r), dirty = false)
        if (updated != existing) dao.updateHabitEvent(updated)
    }

    private suspend fun applyGoodHabitLog(r: SyncRecord) {
        if (r.deleted) {
            dao.goodHabitLogBySyncId(r.id)?.let { e -> if (wins(e.dirty, e.updatedAtEpochMillis, r)) e.copy(updatedAtEpochMillis = r.updatedAt, deletedAtEpochMillis = r.updatedAt, dirty = false).takeIf { it != e }?.let { dao.upsertGoodHabitLog(it) } }
            return
        }
        val p = decode(GoodHabitLogPayload.serializer(), r) ?: return
        val existing = dao.goodHabitLogBySyncId(r.id)
        if (existing != null && !SyncRules.remoteWins(existing.dirty, existing.updatedAtEpochMillis, r.updatedAt)) return
        if (existing == null && r.deleted) return
        val parent = existing?.goodHabitId ?: dao.goodHabitBySyncId(p.goodHabitId)?.id ?: return
        val updated = GoodHabitLogEntity(
            id = existing?.id ?: 0,
            goodHabitId = parent,
            dayIndex = p.dayIndex,
            count = p.count,
            syncId = r.id,
            updatedAtEpochMillis = r.updatedAt,
            deletedAtEpochMillis = deletedAt(r),
            dirty = false,
        )
        if (updated != existing) dao.upsertGoodHabitLog(updated)
    }

    private suspend fun applyEvent(r: SyncRecord, adopt: Boolean) {
        if (r.deleted) {
            dao.eventBySyncId(r.id)?.let { e -> if (wins(e.dirty, e.updatedAtEpochMillis, r)) e.copy(updatedAtEpochMillis = r.updatedAt, deletedAtEpochMillis = r.updatedAt, dirty = false).takeIf { it != e }?.let { dao.updateEvent(it) } }
            return
        }
        val p = decode(EventPayload.serializer(), r) ?: return
        var existing = dao.eventBySyncId(r.id)
        if (existing == null && adopt && !r.deleted) {
            existing = dao.guestEventMatching(normalize(p.title), p.targetAt)?.also { dao.rekeyEvent(it.id, r.id) }?.copy(syncId = r.id)
        }
        // The same calendar event imported on this device too: one row, keyed by the account's id.
        if (existing == null && p.externalId != null) {
            existing = dao.eventByExternal(p.source, p.externalId)?.also { dao.rekeyEvent(it.id, r.id) }?.copy(syncId = r.id)
        }
        if (existing == null) {
            if (!r.deleted) dao.insertEvent(EventEntity(title = p.title, category = p.category, targetAtEpochMillis = p.targetAt, reminders = p.reminders, createdAtEpochMillis = p.createdAt, syncId = r.id, updatedAtEpochMillis = r.updatedAt, dirty = false, source = p.source, externalId = p.externalId, externalUpdatedAtEpochMillis = p.externalUpdatedAt, allDay = p.allDay))
            return
        }
        if (!SyncRules.remoteWins(existing.dirty, existing.updatedAtEpochMillis, r.updatedAt)) return
        val updated = existing.copy(title = p.title, category = p.category, targetAtEpochMillis = p.targetAt, reminders = p.reminders, createdAtEpochMillis = p.createdAt, updatedAtEpochMillis = r.updatedAt, deletedAtEpochMillis = deletedAt(r), dirty = false, source = p.source, externalId = p.externalId, externalUpdatedAtEpochMillis = p.externalUpdatedAt, allDay = p.allDay)
        if (updated != existing) dao.updateEvent(updated)
    }

    private suspend fun applySettings(r: SyncRecord) {
        val p = decode(SettingsPayload.serializer(), r) ?: return
        val now = prefs()
        val dirty = now[PreferencesRepositoryImpl.KEY_SETTINGS_DIRTY] == "1"
        val updatedAt = now[PreferencesRepositoryImpl.KEY_SETTINGS_UPDATED]?.toLongOrNull() ?: 0L
        if (!SyncRules.remoteWins(dirty, updatedAt, r.updatedAt)) return
        preferences.upsertAll(
            listOf(
                PreferenceEntity(PreferencesRepositoryImpl.KEY_DARK, if (p.darkTheme) "1" else "0"),
                PreferenceEntity(PreferencesRepositoryImpl.KEY_LANGUAGE, p.languageCode),
                PreferenceEntity(PreferencesRepositoryImpl.KEY_NOTIFICATIONS, if (p.notificationsEnabled) "1" else "0"),
                PreferenceEntity(PreferencesRepositoryImpl.KEY_CHECKIN, p.dailyCheckInMinutes.toString()),
                PreferenceEntity(PreferencesRepositoryImpl.KEY_SETTINGS_UPDATED, r.updatedAt.toString()),
            ),
        )
        preferences.delete(PreferencesRepositoryImpl.KEY_SETTINGS_DIRTY)
    }

    private suspend fun settingsRecord(): SyncRecord? {
        val now = prefs()
        if (now[PreferencesRepositoryImpl.KEY_SETTINGS_DIRTY] != "1") return null
        val payload = SettingsPayload(
            darkTheme = now[PreferencesRepositoryImpl.KEY_DARK] == "1",
            languageCode = now[PreferencesRepositoryImpl.KEY_LANGUAGE] ?: com.adhamelgendy.nixura.domain.model.LANGUAGE_SYSTEM,
            notificationsEnabled = now[PreferencesRepositoryImpl.KEY_NOTIFICATIONS] == "1",
            dailyCheckInMinutes = now[PreferencesRepositoryImpl.KEY_CHECKIN]?.toIntOrNull() ?: 0,
        )
        return record(SyncType.Settings, SETTINGS_ID, now[PreferencesRepositoryImpl.KEY_SETTINGS_UPDATED]?.toLongOrNull() ?: 0L, null, SettingsPayload.serializer(), payload)
    }

    private fun normalize(text: String) = text.trim().lowercase()

    private companion object {
        const val SETTINGS_ID = "settings"
        const val KEY_CURSOR = "sync.cursor"
        const val KEY_LAST_SYNCED = "sync.last_synced_at"
    }
}
