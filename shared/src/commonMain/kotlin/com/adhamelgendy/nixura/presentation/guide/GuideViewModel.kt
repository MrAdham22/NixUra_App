package com.adhamelgendy.nixura.presentation.guide

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adhamelgendy.nixura.domain.guide.GettingStartedStep
import com.adhamelgendy.nixura.domain.guide.GuideProgress
import com.adhamelgendy.nixura.domain.guide.GuideRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

/** What the user has learned so far: seen tips, ticked "Getting started" rows. `null` until read from storage. */
class GuideViewModel(private val repository: GuideRepository) : ViewModel() {

    val progress: StateFlow<GuideProgress?> = repository.observe()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun onTipSeen(id: String) {
        viewModelScope.launch { repository.markTipSeen(id) }
    }

    /** "Show me" in Help, or "Show screen tips again": these tips play again next time their screen opens. */
    fun onShowTipsAgain(ids: Collection<String>) {
        viewModelScope.launch { repository.forgetTips(ids) }
    }

    fun onStepDone(step: GettingStartedStep) {
        if (progress.value?.doneSteps?.contains(step) == true) return
        viewModelScope.launch { repository.markStepDone(step) }
    }

    fun onHideChecklist(hidden: Boolean = true) {
        viewModelScope.launch { repository.setChecklistHidden(hidden) }
    }
}

/** Ticks a "Getting started" row once, when the screen that teaches it opens. */
@Composable
fun MarkGettingStarted(step: GettingStartedStep) {
    val vm: GuideViewModel = koinViewModel()
    LaunchedEffect(step) { vm.onStepDone(step) }
}
