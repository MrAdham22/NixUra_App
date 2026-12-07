package com.adhamelgendy.nixura.di

import com.adhamelgendy.nixura.data.local.NixUraDatabase
import com.adhamelgendy.nixura.data.local.getDatabaseBuilder
import com.adhamelgendy.nixura.data.local.getRoomDatabase
import com.adhamelgendy.nixura.domain.notification.AlwaysGrantedPermissionGateway
import com.adhamelgendy.nixura.domain.notification.AlwaysAvailableReminderCapabilities
import com.adhamelgendy.nixura.domain.notification.NoOpNotificationScheduler
import com.adhamelgendy.nixura.domain.notification.NotificationPermissionGateway
import com.adhamelgendy.nixura.domain.notification.NotificationScheduler
import com.adhamelgendy.nixura.domain.notification.ReminderCapabilities
import com.adhamelgendy.nixura.data.auth.ApiConfig
import com.adhamelgendy.nixura.data.auth.DeviceInfoProvider
import com.adhamelgendy.nixura.data.auth.IosDeviceInfo
import com.adhamelgendy.nixura.data.integration.IosDeviceRegion
import com.adhamelgendy.nixura.domain.integration.DeviceRegion
import com.adhamelgendy.nixura.data.auth.KeychainSecureStore
import com.adhamelgendy.nixura.data.auth.SecureStore
import com.adhamelgendy.nixura.data.auth.iosApiConfig
import com.adhamelgendy.nixura.data.auth.FirebaseConfig
import com.adhamelgendy.nixura.data.auth.iosFirebaseConfig
import com.adhamelgendy.nixura.domain.analytics.NoUsageStats
import com.adhamelgendy.nixura.domain.analytics.UsageStats
import com.adhamelgendy.nixura.domain.auth.SocialProvider
import com.adhamelgendy.nixura.domain.auth.SocialSignIn
import com.adhamelgendy.nixura.domain.auth.SocialToken
import com.adhamelgendy.nixura.domain.integration.GoogleAuthResult
import com.adhamelgendy.nixura.domain.integration.GoogleAuthorizer
import com.adhamelgendy.nixura.domain.sync.BackgroundSyncScheduler
import com.adhamelgendy.nixura.domain.sync.NoOpBackgroundSyncScheduler
import org.koin.dsl.module

/**
 * iOS: local notifications are not implemented yet (no-op scheduler). Everything else works.
 * See docs/DEVELOPMENT_STATUS.md for the iOS follow-up.
 */
fun platformModule() = module {
    single<NixUraDatabase> {
        getRoomDatabase(getDatabaseBuilder())
    }
    single<NotificationScheduler> { NoOpNotificationScheduler }
    // Reward notifications (Session 3): nothing is posted while the app is on screen (unverified on iOS).
    single<com.adhamelgendy.nixura.domain.notification.AppForeground> { com.adhamelgendy.nixura.data.platform.IosAppForeground }
    single<NotificationPermissionGateway> { AlwaysGrantedPermissionGateway }
    single<ReminderCapabilities> { AlwaysAvailableReminderCapabilities }
    // iOS has no ongoing notification, so "Today" is not offered there (lock-screen widgets will be its equivalent).
    single<com.adhamelgendy.nixura.domain.notification.TodayPresenter> { com.adhamelgendy.nixura.domain.notification.NoOpTodayPresenter }
    // Prayer-time location (phase C): CLLocationManager is not wired yet, and neither is the iOS notification
    // scheduler, so the reminders sheet says prayer reminders are not available here. Unverified: needs a Mac.
    single<com.adhamelgendy.nixura.domain.reminder.DeviceLocationGateway> { com.adhamelgendy.nixura.domain.reminder.UnavailableDeviceLocation }

    // Accounts
    single<SecureStore> { KeychainSecureStore() }
    single<DeviceInfoProvider> { IosDeviceInfo() }
    single<DeviceRegion> { IosDeviceRegion() }
    single<ApiConfig> { iosApiConfig() }
    single<FirebaseConfig> { iosFirebaseConfig() }
    // Google / Facebook sign-in on iOS need their iOS SDKs (Swift packages + URL schemes): not built yet, so only
    // email + password is offered here.
    single<SocialSignIn> { NotAvailableSocialSignIn }
    // Usage stats need the Firebase iOS SDK (Swift package): not added yet, so iOS collects nothing.
    single<UsageStats> { NoUsageStats }
    // Voice notes need an AVAudioRecorder implementation and the NSMicrophoneUsageDescription key: not built yet, so
    // iOS hides the microphone. The AI chat itself works here (it is shared code).
    single<com.adhamelgendy.nixura.domain.coach.ai.VoiceRecorder> { com.adhamelgendy.nixura.domain.coach.ai.UnsupportedVoiceRecorder }

    // iOS syncs while the app is open; background sync (BGTaskScheduler) is not implemented yet.
    single<BackgroundSyncScheduler> { NoOpBackgroundSyncScheduler }

    // Google Calendar on iOS needs Google's iOS sign-in (an iOS OAuth client + URL scheme): not built yet, so the
    // Integrations screen says it is not available here. Notion works (it is done by the server).
    single<GoogleAuthorizer> { NotAvailableGoogleAuthorizer }

    // Language: the app switches by itself; "System default" follows iOS (including Settings → NixUra → Language,
    // offered because Info.plist lists en and ar in CFBundleLocalizations). Nothing to tell the OS.
    single<com.adhamelgendy.nixura.presentation.locale.AppLocaleGateway> { com.adhamelgendy.nixura.presentation.locale.NoOpAppLocaleGateway }

    // Home-screen quick-action screens (bug report email, Settings page). Unverified: needs a Mac.
    single<com.adhamelgendy.nixura.domain.support.SupportEnvironmentProvider> { com.adhamelgendy.nixura.data.support.IosSupportEnvironment() }
    single<com.adhamelgendy.nixura.domain.support.SupportActions> { com.adhamelgendy.nixura.data.support.IosSupportActions() }

    // StoreKit's rating card; the "Rate NixUra" row stays hidden until the App Store id is set. Unverified: needs a Mac.
    single<com.adhamelgendy.nixura.domain.review.AppReviewGateway> { com.adhamelgendy.nixura.data.review.IosAppReview() }
}

private object NotAvailableSocialSignIn : SocialSignIn {
    override fun isAvailable(provider: SocialProvider): Boolean = false
    override suspend fun token(provider: SocialProvider): SocialToken = SocialToken.NotAvailable
}

private object NotAvailableGoogleAuthorizer : GoogleAuthorizer {
    override suspend fun authorize(interactive: Boolean): GoogleAuthResult = GoogleAuthResult.NotAvailable
    override suspend fun revoke() = Unit
    override suspend fun forget(accessToken: String) = Unit
}
