package com.adhamelgendy.nixura.presentation.events

import com.adhamelgendy.nixura.domain.model.Event
import com.adhamelgendy.nixura.domain.model.EventCategory

/** What changed in the event form; drives "Save changes" and the "Discard your changes?" dialog. */
enum class EventFormChange { NAME, DATE, CATEGORY, REMINDERS }

/** The event form's state: everything, reminders included, is saved together on Save. */
data class EventFormDraft(
    val title: String,
    val category: EventCategory,
    val targetAtEpochMillis: Long,
    val reminderLeadMillis: Set<Long>,
) {
    /** The fields that differ from [start] (the saved event, or the blank new form), in the form's order. */
    fun changesFrom(start: EventFormDraft): List<EventFormChange> = buildList {
        if (title.trim() != start.title.trim()) add(EventFormChange.NAME)
        if (targetAtEpochMillis != start.targetAtEpochMillis) add(EventFormChange.DATE)
        if (category != start.category) add(EventFormChange.CATEGORY)
        if (reminderLeadMillis != start.reminderLeadMillis) add(EventFormChange.REMINDERS)
    }

    /** Reminders this draft has that [start] does not ("Not saved yet" in the Edit form). */
    fun addedReminders(start: EventFormDraft): Set<Long> = reminderLeadMillis - start.reminderLeadMillis

    companion object {
        fun of(event: Event) = EventFormDraft(event.title, event.category, event.targetAtEpochMillis, event.reminderLeadMillis.toSet())
    }
}
