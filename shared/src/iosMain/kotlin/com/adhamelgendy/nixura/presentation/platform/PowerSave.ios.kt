package com.adhamelgendy.nixura.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import platform.Foundation.NSProcessInfo

// Unverified: iOS is not built on the Windows machine this was written on.
@Composable
actual fun rememberPowerSaveMode(): Boolean {
    var on by remember { mutableStateOf(NSProcessInfo.processInfo.lowPowerModeEnabled) }
    // Low Power Mode is switched in Control Center or Settings, which takes the app out of the front: read it on return.
    LifecycleResumeEffect(Unit) {
        on = NSProcessInfo.processInfo.lowPowerModeEnabled
        onPauseOrDispose { }
    }
    return on
}
