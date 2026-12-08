package com.adhamelgendy.nixura.data.platform

import com.adhamelgendy.nixura.domain.notification.AppForeground
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationState

/**
 * The app is in the foreground while UIKit says it is active. Unverified: iOS is not built on this machine, and the
 * iOS notification scheduler is still a no-op, so today only the in-app reward moments use it.
 */
object IosAppForeground : AppForeground {
    override fun isInForeground(): Boolean =
        UIApplication.sharedApplication.applicationState == UIApplicationState.UIApplicationStateActive
}
