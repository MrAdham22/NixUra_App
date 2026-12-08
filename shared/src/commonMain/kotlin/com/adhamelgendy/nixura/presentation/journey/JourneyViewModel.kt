package com.adhamelgendy.nixura.presentation.journey

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adhamelgendy.nixura.domain.notification.NotificationKind
import com.adhamelgendy.nixura.domain.notification.NotificationScheduler
import com.adhamelgendy.nixura.domain.reward.EarnedMoment
import com.adhamelgendy.nixura.domain.reward.HabitJourney
import com.adhamelgendy.nixura.domain.reward.MomentScreen
import com.adhamelgendy.nixura.domain.reward.ObserveJourneysUseCase
import com.adhamelgendy.nixura.domain.reward.RewardQueue
import com.adhamelgendy.nixura.domain.reward.SeenRewardsRepository
import com.adhamelgendy.nixura.domain.time.DayCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class JourneyUiState(
    val journeys: List<HabitJourney> = emptyList(),
    /** Every reward whose earned moment has not been shown yet, oldest first. */
    val moments: List<EarnedMoment> = emptyList(),
    /** [moments] as the screens the app plays, in order ([RewardQueue]): a backdated habit's summary, then singles. */
    val screens: List<MomentScreen> = emptyList(),
)

/**
 * The rewards and the moments still to play. One instance for the whole app (created by `AppRoot`, which shows the
 * moments over any screen: on opening the app, from a reward notification, or right when one is earned in the app).
 */
class JourneyViewModel(
    observeJourneys: ObserveJourneysUseCase,
    private val seen: SeenRewardsRepository,
    private val days: DayCalculator,
    /** Takes the reward notifications away once their moments were played; `null` in tests. */
    private val scheduler: NotificationScheduler? = null,
) : ViewModel() {
    private val seenKeys = MutableStateFlow<Set<String>?>(null)

    init {
        viewModelScope.launch {
            // First run after the update: what is already earned counts as seen (no flood of old moments).
            seenKeys.value = seen.seen() ?: observeJourneys().first()
                .flatMap { j -> j.rewards.map(j::keyOf) }.toSet()
                .also { seen.markSeen(it) }
        }
    }

    val uiState: StateFlow<JourneyUiState> = combine(observeJourneys(), seenKeys.filterNotNull()) { journeys, shown ->
        val moments = journeys.flatMap { j -> j.rewards.filter { j.keyOf(it) !in shown }.map { EarnedMoment(j, it) } }
            .sortedBy { it.reward.day }
        JourneyUiState(journeys, moments, RewardQueue.build(moments, days::dayIndexOf))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), JourneyUiState())

    /** "Keep it" (or back) on one screen: its rewards are seen. */
    fun keep(screen: MomentScreen) = markSeen(screen.keys)

    /** "Skip all": every reward still waiting is seen at once. */
    fun skipAll() = markSeen(uiState.value.screens.flatMap { it.keys })

    private fun markSeen(keys: List<String>) {
        if (keys.isEmpty()) return
        val next = seenKeys.value.orEmpty() + keys
        seenKeys.value = next
        val left = uiState.value.moments.any { it.key !in next }
        viewModelScope.launch {
            seen.markSeen(keys)
            // Played in the app: a reward notification still in the shade would only open an empty queue.
            if (!left) scheduler?.dismissShown(NotificationKind.REWARD)
        }
    }
}
