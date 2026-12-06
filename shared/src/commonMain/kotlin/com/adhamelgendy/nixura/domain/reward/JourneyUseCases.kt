package com.adhamelgendy.nixura.domain.reward

import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.recognition.HabitTopic
import com.adhamelgendy.nixura.domain.recognition.HabitTopicDetector
import com.adhamelgendy.nixura.domain.time.DayCalculator
import com.adhamelgendy.nixura.domain.usecase.ObserveActiveHabitTrackingUseCase
import com.adhamelgendy.nixura.domain.usecase.ObserveGoodHabitsUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow

/** Remembers, on this phone only, which rewards already had their earned moment. */
interface SeenRewardsRepository {
    /** `null` until the first save: then everything already earned is taken as seen (no flood of old moments). */
    suspend fun seen(): Set<String>?

    suspend fun markSeen(keys: Collection<String>)
}

/** Every habit's journey, kept current: quit streaks grow by the minute, so it re-checks once a minute. */
class ObserveJourneysUseCase(
    private val observeQuit: ObserveActiveHabitTrackingUseCase,
    private val observeGood: ObserveGoodHabitsUseCase,
    private val clock: Clock,
    private val days: DayCalculator,
    private val topics: HabitTopicDetector? = null,
) {
    private val topicCache = HashMap<String, HabitTopic>()

    operator fun invoke(): Flow<List<HabitJourney>> = combine(observeQuit(), observeGood(), minuteTicks()) { quit, good, _ ->
        val now = clock.nowEpochMillis()
        val today = days.dayIndexOf(now)
        quit.map {
            val history = HabitHistories.quit(it.events, now, days::dayIndexOf)
            HabitJourney(
                it.habit.id, HabitKind.QUIT, it.habit.name, false,
                RewardRules.rewardsOf(history), history.currentUnits,
                colorArgb = it.habit.colorArgb,
                topic = topics?.let { t -> topicCache.getOrPut(it.habit.name) { t.quitTopic(it.habit.name) } },
            )
        } +
            good.map { item ->
                val weekly = item.habit.weeklyTarget
                val history = if (weekly == null) {
                    HabitHistories.goodDaily(item, today)
                } else {
                    HabitHistories.goodWeekly(item, weekly, today, days.dayIndexOf(item.habit.createdAtEpochMillis))
                }
                HabitJourney(
                    item.habit.id, HabitKind.GOOD, item.habit.name, weekly != null,
                    RewardRules.rewardsOf(history), history.currentUnits, theme = item.habit.theme,
                )
            }
    }

    private fun minuteTicks() = flow {
        while (true) {
            emit(Unit)
            delay(60_000)
        }
    }
}
