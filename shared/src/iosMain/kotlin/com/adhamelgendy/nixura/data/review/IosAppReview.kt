package com.adhamelgendy.nixura.data.review

import com.adhamelgendy.nixura.domain.review.AppReviewGateway
import platform.Foundation.NSURL
import platform.StoreKit.SKStoreReviewController
import platform.UIKit.UIApplication
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIWindowScene

// UNVERIFIED: written on Windows; compile on a Mac (:shared:compileKotlinIosSimulatorArm64).

/**
 * StoreKit's rating card. iOS shows it at most 3 times a year per app and never in TestFlight's real form (in a debug
 * build it always shows, but submitting does nothing). The App Store listing link needs the app's numeric App Store
 * id, which exists only after the app is created in App Store Connect: until [APP_STORE_ID] is set, Settings hides
 * "Rate NixUra" on iOS.
 */
class IosAppReview : AppReviewGateway {

    override val storeAvailable: Boolean get() = APP_STORE_ID != null

    override suspend fun requestInAppReview() {
        val scene = UIApplication.sharedApplication.connectedScenes
            .filterIsInstance<UIWindowScene>()
            .firstOrNull { it.activationState == UISceneActivationStateForegroundActive }
            ?: return
        SKStoreReviewController.requestReviewInScene(scene)
    }

    override fun openStoreListing(): Boolean {
        val id = APP_STORE_ID ?: return false
        val url = NSURL.URLWithString("itms-apps://apps.apple.com/app/id$id?action=write-review") ?: return false
        UIApplication.sharedApplication.openURL(url, emptyMap<Any?, Any>(), null)
        return true
    }

    private companion object {
        /** Set to the numeric id from App Store Connect (App Information → Apple ID) once the app exists there. */
        val APP_STORE_ID: String? = null
    }
}
