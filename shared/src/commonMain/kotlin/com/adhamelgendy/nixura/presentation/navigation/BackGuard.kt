package com.adhamelgendy.nixura.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/**
 * While this screen is shown and [enabled] is true, the user's Back ([Navigator.userBack]: the screen's arrow and
 * Android's system back) runs [onBlocked] instead of leaving. Code that has already decided to leave (after Save,
 * Discard or Delete) calls [Navigator.back], which never asks.
 */
@Composable
fun BackGuard(navigator: Navigator, enabled: Boolean, onBlocked: () -> Unit) {
    val blocked by rememberUpdatedState(onBlocked)
    DisposableEffect(navigator, enabled) {
        val guard: () -> Unit = { blocked() }
        if (enabled) navigator.setBackGuard(guard)
        onDispose { navigator.clearBackGuard(guard) }
    }
}
