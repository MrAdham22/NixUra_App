package com.adhamelgendy.nixura.presentation.journey

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adhamelgendy.nixura.domain.reward.HabitJourney
import com.adhamelgendy.nixura.domain.reward.ObserveJourneysUseCase
import com.adhamelgendy.nixura.domain.reward.Reward
import com.adhamelgendy.nixura.domain.reward.SeenRewardsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A reward whose earned moment has not been shown yet. */
data class EarnedMoment(val journey: HabitJourney, val reward: Reward)

data class JourneyUiState(
    val journeys: List<HabitJourney> = emptyList(),
    /** Oldest first: the earned moment shows them one at a time. */
    val moments: List<EarnedMoment> = emptyList(),
) {
    val coinCount: Int get() = journeys.sumOf { it.coins.size }
    val figureCount: Int get() = journeys.sumOf { it.sky.finished.size }

    /** The coin closest to being earned, across every habit. */
    val nextCoin: Pair<HabitJourney, Int>? get() =
        journeys.mapNotNull { j -> j.nextCoin?.let { j to it.second } }.minByOrNull { it.second }

    /** The sky drawn on Home: the habit with the most stars lit in the figure it is drawing. */
    val featured: HabitJourney? get() = journeys.maxByOrNull { it.sky.lit }
}

class JourneyViewModel(
    observeJourneys: ObserveJourneysUseCase,
    private val seen: SeenRewardsRepository,
) : ViewModel() {
    private val seenKeys = MutableStateFlow<Set<String>?>(null)

    init {
        viewModelScope.launch {
            // First run after the update: what is already earned counts as seen.
            seenKeys.value = seen.seen() ?: observeJourneys().first()
                .flatMap { j -> j.rewards.map(j::keyOf) }.toSet()
                .also { seen.markSeen(it) }
        }
    }

    val uiState: StateFlow<JourneyUiState> = combine(observeJourneys(), seenKeys.filterNotNull()) { journeys, shown ->
        val moments = journeys.flatMap { j -> j.rewards.filter { j.keyOf(it) !in shown }.map { EarnedMoment(j, it) } }
        JourneyUiState(journeys, moments.sortedBy { it.reward.day })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), JourneyUiState())

    fun keep(moment: EarnedMoment) {
        val key = moment.journey.keyOf(moment.reward)
        seenKeys.value = seenKeys.value.orEmpty() + key
        viewModelScope.launch { seen.markSeen(listOf(key)) }
    }
}
