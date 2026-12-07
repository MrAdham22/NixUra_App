package com.adhamelgendy.nixura.domain.notification

/**
 * Whether the app is on screen right now. A reward earned while it is shows its animation in the app instead of a
 * notification (owner decision 2026-12-07). Android: `AndroidAppForeground` (MainActivity started); iOS: the
 * application state.
 */
fun interface AppForeground {
    fun isInForeground(): Boolean
}

/** For tests and platforms without a UI: never on screen. */
object NeverInForeground : AppForeground {
    override fun isInForeground(): Boolean = false
}
