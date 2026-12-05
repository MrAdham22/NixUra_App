package com.adhamelgendy.nixura.presentation.startup

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Turns true once, when the first real screen is on screen after a start: Home with its lists read (or its start card),
 * the sign-in gate, the intro, or the screen a widget or notification opened. Android reports it to the system
 * (`Activity.reportFullyDrawn`), so start-up can be measured to the content, not only to the first (empty) frame.
 */
class FirstContentSignal {
    private val _shown = MutableStateFlow(false)
    val shown: StateFlow<Boolean> = _shown.asStateFlow()

    fun contentShown() {
        _shown.value = true
    }
}
