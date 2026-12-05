package com.adhamelgendy.nixura.review

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import com.adhamelgendy.nixura.domain.review.AppReviewGateway
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview

/**
 * Google Play In-App Review. The card only appears for an app installed from Google Play (a debug build from
 * Android Studio shows nothing; test with Play's internal testing track or internal app sharing), and Play limits how
 * often it shows. Play never says whether the user rated, so failures are silent.
 *
 * [activity] is set by MainActivity while it is alive: the card needs a visible activity.
 */
class AndroidAppReview(private val context: Context) : AppReviewGateway {
    var activity: ComponentActivity? = null

    override val storeAvailable: Boolean = true

    override suspend fun requestInAppReview() {
        val host = activity?.takeIf { it.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) } ?: return
        runCatching {
            val manager = ReviewManagerFactory.create(host)
            val info = manager.requestReview()
            manager.launchReview(host, info)
        }
    }

    /** The Play Store app's page for NixUra, or the web page when the Play Store app is missing. */
    override fun openStoreListing(): Boolean {
        val pkg = context.packageName
        return start(Uri.parse("market://details?id=$pkg"), playOnly = true) ||
            start(Uri.parse("https://play.google.com/store/apps/details?id=$pkg"), playOnly = false)
    }

    private fun start(uri: Uri, playOnly: Boolean): Boolean = try {
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (playOnly) intent.setPackage(PLAY_STORE_PACKAGE)
        (activity ?: context).startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    private companion object {
        const val PLAY_STORE_PACKAGE = "com.android.vending"
    }
}
