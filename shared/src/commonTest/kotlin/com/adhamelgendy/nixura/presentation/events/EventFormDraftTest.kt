package com.adhamelgendy.nixura.presentation.events

import com.adhamelgendy.nixura.domain.model.Event
import com.adhamelgendy.nixura.domain.model.EventCategory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EventFormDraftTest {
    private val saved = Event(1, "Dentist", EventCategory.HEALTH, 5_000_000L, listOf(3_600_000L), 0L)
    private val start = EventFormDraft.of(saved)

    @Test
    fun untouchedFormHasNoChanges() {
        assertTrue(start.changesFrom(start).isEmpty())
    }

    @Test
    fun spacesAroundTheNameDoNotCount() {
        assertTrue(start.copy(title = " Dentist ").changesFrom(start).isEmpty())
    }

    @Test
    fun everyFieldIsReportedInFormOrder() {
        val edited = EventFormDraft("Dentist check-up", EventCategory.WORK, 6_000_000L, setOf(3_600_000L, 0L))
        assertEquals(
            listOf(EventFormChange.NAME, EventFormChange.DATE, EventFormChange.CATEGORY, EventFormChange.REMINDERS),
            edited.changesFrom(start),
        )
    }

    @Test
    fun aReminderAddedThenRemovedIsNoChange() {
        val added = start.copy(reminderLeadMillis = start.reminderLeadMillis + 0L)
        assertEquals(listOf(EventFormChange.REMINDERS), added.changesFrom(start))
        assertEquals(setOf(0L), added.addedReminders(start))
        val removedAgain = added.copy(reminderLeadMillis = added.reminderLeadMillis - 0L)
        assertTrue(removedAgain.changesFrom(start).isEmpty())
    }

    @Test
    fun anEditedReminderIsTaggedAsNotSaved() {
        val edited = start.copy(reminderLeadMillis = setOf(7_200_000L))
        assertEquals(setOf(7_200_000L), edited.addedReminders(start))
    }
}
