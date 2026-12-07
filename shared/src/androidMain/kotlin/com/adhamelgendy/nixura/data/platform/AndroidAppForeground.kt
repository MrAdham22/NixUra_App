package com.adhamelgendy.nixura.data.platform

import com.adhamelgendy.nixura.domain.notification.AppForeground
import java.util.concurrent.atomic.AtomicInteger

/**
 * The app is in the foreground while one of its activities is started (visible). `MainActivity` reports its
 * `onStart` / `onStop`. A receiver woken in a process with no activity (an alarm, a widget tap after the app was
 * closed) reads "not in the foreground", which is what it is.
 */
object AndroidAppForeground : AppForeground {
    private val started = AtomicInteger(0)

    fun onActivityStarted() {
        started.incrementAndGet()
    }

    fun onActivityStopped() {
        started.updateAndGet { (it - 1).coerceAtLeast(0) }
    }

    override fun isInForeground(): Boolean = started.get() > 0
}
