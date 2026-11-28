package com.adhamelgendy.nixura.presentation.relapse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adhamelgendy.nixura.domain.analytics.NoUsageStats
import com.adhamelgendy.nixura.domain.analytics.UsageAction
import com.adhamelgendy.nixura.domain.analytics.UsageStats
import com.adhamelgendy.nixura.domain.locale.ContentLanguage
import com.adhamelgendy.nixura.domain.relapse.ComfortHistoryRepository
import com.adhamelgendy.nixura.domain.relapse.ComfortLine
import com.adhamelgendy.nixura.domain.relapse.SlipComfort
import com.adhamelgendy.nixura.domain.relapse.SlipFacts
import com.adhamelgendy.nixura.domain.relapse.SlipFeeling
import com.adhamelgendy.nixura.domain.usecase.RecordSlipUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Where the support sheet is. One sheet for the whole app, like the voice note sheet. */
sealed interface SlipStage {
    data object Idle : SlipStage

    /** Right after the slip: a comfort line, the user's own numbers, the feeling chips and the next steps. */
    data class Comfort(
        val habitId: Long,
        val habitName: String,
        val facts: SlipFacts,
        val personal: String,
        val line: ComfortLine,
        val feeling: SlipFeeling? = null,
    ) : SlipStage

    /** One minute of slow breathing, then back to a calm ending. */
    data class Breathing(val from: Comfort) : SlipStage

    data class Settled(val from: Comfort) : SlipStage

    /** The slip could not be recorded; nothing changed. */
    data class Failed(val habitId: Long) : SlipStage
}

/**
 * The moment after "I slipped": records the slip, then shows comfort that fits the numbers and the feeling the
 * user picks, without repeating lines seen lately ([SlipComfort], [ComfortHistoryRepository]).
 */
class SlipSupportViewModel(
    private val recordSlip: RecordSlipUseCase,
    private val history: ComfortHistoryRepository,
    private val language: ContentLanguage,
    private val usageStats: UsageStats = NoUsageStats,
    private val random: Random = Random.Default,
) : ViewModel() {
    private val _stage = MutableStateFlow<SlipStage>(SlipStage.Idle)
    val stage: StateFlow<SlipStage> = _stage.asStateFlow()

    /** The user confirmed the slip. */
    fun onSlipConfirmed(habitId: Long) {
        viewModelScope.launch {
            recordSlip(habitId)
                .onSuccess { slip ->
                    usageStats.logAction(UsageAction.RelapseLogged)
                    val arabic = language.isArabic
                    _stage.value = SlipStage.Comfort(
                        habitId = slip.habitId,
                        habitName = slip.habitName,
                        facts = slip.facts,
                        personal = SlipComfort.personalLine(slip.facts, arabic),
                        line = pick(slip.facts, null),
                    )
                }
                .onFailure { _stage.value = SlipStage.Failed(habitId) }
        }
    }

    /** A feeling chip: picking one brings words for that feeling; tapping it again goes back to the general ones. */
    fun onFeeling(feeling: SlipFeeling) {
        val current = _stage.value as? SlipStage.Comfort ?: return
        val next = feeling.takeIf { it != current.feeling }
        viewModelScope.launch {
            val line = pick(current.facts, next)
            _stage.update { (it as? SlipStage.Comfort)?.copy(feeling = next, line = line) ?: it }
        }
    }

    fun onBreathe() = _stage.update { (it as? SlipStage.Comfort)?.let(SlipStage::Breathing) ?: it }

    fun onBreathingDone() = _stage.update { (it as? SlipStage.Breathing)?.let { b -> SlipStage.Settled(b.from) } ?: it }

    fun onClose() {
        _stage.value = SlipStage.Idle
    }

    private suspend fun pick(facts: SlipFacts, feeling: SlipFeeling?): ComfortLine {
        val line = SlipComfort.pick(facts, feeling, history.recent(), language.isArabic, random)
        history.remember(line.id)
        return line
    }
}
