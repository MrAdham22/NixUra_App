package com.adhamelgendy.nixura.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * While this screen is shown and [enabled] is true, Back (the screen's arrow, Android's system back and predictive
 * back, all of which call [Navigator.back]) runs [onBlocked] instead of leaving. Leave with [Navigator.backPastGuard].
 */
@Composable
fun BackGuard(navigator: Navigator, enabled: Boolean, onBlocked: () -> Unit) {
    val route = remember(navigator) { navigator.current }
    val isEnabled by rememberUpdatedState(enabled)
    val blocked by rememberUpdatedState(onBlocked)
    DisposableEffect(navigator, route) {
        navigator.guardBack(route) { if (isEnabled) { blocked(); true } else false }
        onDispose { navigator.releaseBack(route) }
    }
}
