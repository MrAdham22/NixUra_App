package com.adhamelgendy.nixura.presentation.habits

import kotlin.time.Duration

/**
 * What the Quit tab's summary card shows: what only the whole list knows (all clear time added up and the habit that
 * has been clear the longest) plus the money saved, summed in minor units so it matches the cards to the cent.
 */
data class QuitListSummary(
    val totalClear: Duration,
    val longest: HabitCardUiModel?,
    /** Money saved by all trackers, or null when none is set or they use different currencies. */
    val savedMinor: Long?,
    val currency: String?,
) {
    companion object {
        fun of(habits: List<HabitCardUiModel>): QuitListSummary {
            val savings = habits.mapNotNull { it.moneySaved }
            val currency = savings.map { it.currency }.distinct().singleOrNull()
            return QuitListSummary(
                totalClear = habits.fold(Duration.ZERO) { sum, h -> sum + h.activeElapsed },
                longest = habits.maxByOrNull { it.activeElapsed },
                savedMinor = currency?.let { savings.sumOf { s -> s.savedMinor } },
                currency = currency,
            )
        }
    }
}

/**
 * The quit habit the user may be adding a second time: the same name (case and spaces ignored) or, only when the
 * typed name was recognised with confidence ([typedCategoryId] is null otherwise), a habit of the same category.
 * The form only warns about it; saving is never blocked.
 */
fun duplicateQuitHabit(
    typed: String,
    habits: List<HabitCardUiModel>,
    typedCategoryId: String?,
    categoryIdOf: (String) -> String?,
): HabitCardUiModel? {
    val name = typed.trim()
    if (name.isEmpty()) return null
    habits.firstOrNull { it.name.trim().equals(name, ignoreCase = true) }?.let { return it }
    if (typedCategoryId == null) return null
    return habits.firstOrNull { categoryIdOf(it.name) == typedCategoryId }
}
