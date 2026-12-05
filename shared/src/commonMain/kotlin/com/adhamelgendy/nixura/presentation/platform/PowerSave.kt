package com.adhamelgendy.nixura.presentation.platform

import androidx.compose.runtime.Composable

/**
 * Whether the phone's battery saver (Android) or Low Power Mode (iOS) is on. Read again when the app comes back to the
 * front, and on Android also when the setting changes while the app is open. Ambient motion (the night sky's
 * meteors, twinkles and tilt) stops while it is on.
 */
@Composable
expect fun rememberPowerSaveMode(): Boolean
