package com.adhamelgendy.nixura.domain.notification.copy

import com.adhamelgendy.nixura.data.local.dao.PreferenceDao
import com.adhamelgendy.nixura.data.local.entity.PreferenceEntity
import com.adhamelgendy.nixura.data.repository.NotificationCopyHistoryRepositoryImpl
import com.adhamelgendy.nixura.presentation.strings.EnglishStrings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotificationCopyPickerTest {

    private val type = NotificationCopyType.DUE_REMINDER
    private fun pool(size: Int) = List(size) { CopyTemplate("t$it", "b$it") }
    private val all = CopyPlaceholder.entries.toSet()

    @Test fun sameKeyAndHistoryGiveTheSamePick() {
        val p = pool(14)
        val recent = listOf(3, 7)
        val first = NotificationCopyPicker.pick(type, "habit:5:2026-12-07", p, recent, all)
        repeat(5) { assertEquals(first, NotificationCopyPicker.pick(type, "habit:5:2026-12-07", p, recent, all)) }
    }

    @Test fun neverOneOfTheLastShown() {
        val p = pool(14)
        val random = Random(42)
        repeat(500) { i ->
            val recent = List(8) { random.nextInt(14) }.distinct()
            val ref = assertNotNull(NotificationCopyPicker.pick(type, "key$i", p, recent, all))
            assertFalse(ref.index in recent.take(NotificationCopyPicker.NO_REPEAT), "picked a recent one: $ref from $recent")
            assertEquals(type, ref.type)
        }
    }

    @Test fun smallPoolsAreSafe() {
        assertNull(NotificationCopyPicker.pick(type, "k", emptyList(), listOf(0), all))
        assertEquals(0, NotificationCopyPicker.pick(type, "k", pool(1), listOf(0), all)?.index)
        // Three templates, four recent: never the very last one shown.
        repeat(50) { i ->
            val ref = NotificationCopyPicker.pick(type, "k$i", pool(3), listOf(2, 1, 0), all)
            assertTrue(ref!!.index != 2)
        }
        repeat(50) { i ->
            val ref = NotificationCopyPicker.pick(type, "k$i", pool(2), listOf(1, 0), all)
            assertEquals(0, ref!!.index)
        }
    }

    @Test fun spreadsAcrossThePool() {
        val p = pool(14)
        val hits = (0 until 300).mapNotNull { NotificationCopyPicker.pick(type, "habit:$it", p, emptyList(), all)?.index }.toSet()
        assertTrue(hits.size >= 13, "only ${hits.size} of 14 templates ever chosen")
    }

    @Test fun typesPickIndependently() {
        val p = pool(14)
        val differ = (0 until 50).count {
            NotificationCopyPicker.pick(NotificationCopyType.DUE_REMINDER, "k$it", p, emptyList(), all)?.index !=
                NotificationCopyPicker.pick(NotificationCopyType.CATCH_UP, "k$it", p, emptyList(), all)?.index
        }
        assertTrue(differ > 25)
    }

    @Test fun skipsTemplatesNeedingMissingValues() {
        val p = listOf(CopyTemplate("{habit}", "{count}"), CopyTemplate("{habit}", "plain"), CopyTemplate("{badge}", "x"))
        repeat(30) { i ->
            val ref = NotificationCopyPicker.pick(type, "k$i", p, emptyList(), setOf(CopyPlaceholder.HABIT))
            assertEquals(1, ref?.index)
        }
        assertNull(NotificationCopyPicker.pick(type, "k", p, emptyList(), emptySet()))
    }

    @Test fun ignoresHistoryFromALongerOldPool() {
        val ref = NotificationCopyPicker.pick(type, "k", pool(2), listOf(9, 12), all)
        assertTrue(ref!!.index in 0..1)
    }

    @Test fun pickEachKeepsOnePlanVaried() {
        val keys = List(6) { "habit:$it" }
        val picks = NotificationCopyPicker.pickEach(type, keys, pool(14), listOf(0, 1), all)
        assertEquals(6, picks.size)
        assertEquals(6, picks.values.map { it.index }.toSet().size)
        assertTrue(picks.values.none { it.index in listOf(0, 1) })
    }

    @Test fun composerFillsAndReturnsTheRef() {
        val composed = assertNotNull(
            NotificationCopyComposer.compose(
                EnglishStrings, NotificationCopyType.CATCH_UP, "habit:1:2026-12-07",
                CopyValues(habit = "Stretch", count = 2, daysLeft = 3), recent = emptyList(),
            ),
        )
        val template = EnglishStrings.copyPool(NotificationCopyType.CATCH_UP)[composed.ref.index]
        assertEquals(NotificationCopyFiller.fill(NotificationCopyType.CATCH_UP, template, CopyValues("Stretch", 2, 3), EnglishStrings).title, composed.title)
        assertFalse('{' in composed.title + composed.body)
    }

    @Test fun copyRefTextRoundTrip() {
        NotificationCopyType.entries.forEach { t ->
            val ref = CopyRef(t, 11)
            assertEquals(ref, CopyRef.decode(ref.encode()))
        }
        listOf(null, "", "DUE_REMINDER", "NOPE:1", "DUE_REMINDER:-1", "DUE_REMINDER:x", "A:1:2").forEach {
            assertNull(CopyRef.decode(it), "decoded $it")
        }
    }

    // ---- history repository ----

    private class Prefs : PreferenceDao {
        val rows = MutableStateFlow<Map<String, String>>(emptyMap())
        override fun observeAll(): Flow<List<PreferenceEntity>> = rows.map { m -> m.map { PreferenceEntity(it.key, it.value) } }
        override suspend fun getAll(): List<PreferenceEntity> = rows.value.map { PreferenceEntity(it.key, it.value) }
        override suspend fun upsertAll(items: List<PreferenceEntity>) { rows.value = rows.value + items.associate { it.key to it.value } }
        override suspend fun delete(key: String) { rows.value = rows.value - key }
    }

    @Test fun historyRoundTripNewestFirstAndCapped() = runTest {
        val prefs = Prefs()
        val repo = NotificationCopyHistoryRepositoryImpl(prefs)
        assertEquals(emptyMap(), repo.recent())
        (0 until 12).forEach { repo.recordShown(CopyRef(NotificationCopyType.DUE_REMINDER, it)) }
        repo.recordShown(CopyRef(NotificationCopyType.BADGE_EARNED, 4))
        repo.recordShown(CopyRef(NotificationCopyType.DUE_REMINDER, 6)) // shown again: moves to the front
        val recent = repo.recent()
        assertEquals(listOf(6, 11, 10, 9, 8, 7, 5, 4), recent[NotificationCopyType.DUE_REMINDER])
        assertEquals(listOf(4), recent[NotificationCopyType.BADGE_EARNED])
        assertNull(recent[NotificationCopyType.CATCH_UP])
        // A fresh repository on the same table reads the same thing back.
        assertEquals(recent, NotificationCopyHistoryRepositoryImpl(prefs).recent())
        assertTrue(prefs.rows.value.keys == setOf(NotificationCopyHistoryRepositoryImpl.KEY))
    }

    @Test fun damagedHistoryReadsAsEmptyParts() {
        assertEquals(emptyMap(), NotificationCopyHistoryRepositoryImpl.parse("garbage"))
        assertEquals(
            mapOf(NotificationCopyType.CATCH_UP to listOf(2, 5)),
            NotificationCopyHistoryRepositoryImpl.parse("CATCH_UP=2,x,5,-1;UNKNOWN=1;DUE_REMINDER="),
        )
    }
}
