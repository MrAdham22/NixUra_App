package com.adhamelgendy.nixura.domain.usecase

import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.model.HabitEventType
import com.adhamelgendy.nixura.domain.relapse.SlipFacts
import com.adhamelgendy.nixura.domain.repository.HabitTrackingRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds

/** A recorded slip and the numbers read just before it, for the support sheet. */
data class RecordedSlip(val habitId: Long, val habitName: String, val facts: SlipFacts)

/**
 * Records a relapse the user confirmed, after reading the streak it ends (once recorded, the counter is back at 0).
 * The comfort that follows is built from these numbers.
 */
class RecordSlipUseCase(
    private val tracking: HabitTrackingRepository,
    private val recordRelapse: RecordRelapseUseCase,
    private val clock: Clock,
) {
    suspend operator fun invoke(habitId: Long): Result<RecordedSlip> = runCatching {
        val now = clock.nowEpochMillis()
        val item = tracking.observeActiveHabitTracking().first().firstOrNull { it.habit.id == habitId }
            ?: error("Habit not found")
        val relapses = item.events.filter { it.type == HabitEventType.RELAPSE }
        val weekAgo = now - 7.days.inWholeMilliseconds
        val facts = SlipFacts(
            endedStreak = item.tracking.activeElapsedMillis.milliseconds,
            best = maxOf(item.tracking.longestStreakMillis, item.tracking.activeElapsedMillis).milliseconds,
            earlierRelapses = relapses.size,
            lastSevenDays = relapses.count { it.occurredAtEpochMillis >= weekAgo } + 1,
        )
        recordRelapse(habitId, now).getOrThrow()
        RecordedSlip(habitId, item.habit.name, facts)
    }
}
