package com.adhamelgendy.nixura.presentation.screen

import com.adhamelgendy.nixura.presentation.components.LocalAnimationsRunning
import com.adhamelgendy.nixura.presentation.components.sky.LocalNightSky
import com.adhamelgendy.nixura.presentation.components.sky.NightSkyHost
import com.adhamelgendy.nixura.presentation.components.sky.SkyCopy
import com.adhamelgendy.nixura.presentation.components.sky.FrostSource
import com.adhamelgendy.nixura.presentation.components.sky.LocalGlassNavBar
import com.adhamelgendy.nixura.presentation.components.sky.frostSource
import com.adhamelgendy.nixura.presentation.navigation.skyStrength
import androidx.compose.runtime.derivedStateOf
import kotlin.math.abs
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.stopScroll
import com.adhamelgendy.nixura.presentation.components.LocalFloatingBarInset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import com.adhamelgendy.nixura.presentation.navigation.screenNameOf
import com.adhamelgendy.nixura.domain.analytics.UsageStats
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.ColorFilter
import nixura.shared.generated.resources.nixura_logo
import nixura.shared.generated.resources.nixura_logo_light
import nixura.shared.generated.resources.nixura_icon
import nixura.shared.generated.resources.Res
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.saveable.rememberSaveable
import com.adhamelgendy.nixura.presentation.auth.AccountSheet
import com.adhamelgendy.nixura.presentation.auth.AuthGate
import com.adhamelgendy.nixura.presentation.components.pressable
import com.adhamelgendy.nixura.presentation.guide.FirstStep
import com.adhamelgendy.nixura.presentation.guide.GuideTargets
import com.adhamelgendy.nixura.presentation.guide.GuideViewModel
import com.adhamelgendy.nixura.presentation.guide.IntroFlow
import com.adhamelgendy.nixura.presentation.guide.LocalGuideTargets
import com.adhamelgendy.nixura.presentation.guide.TipHost
import com.adhamelgendy.nixura.presentation.guide.tipsPending
import com.adhamelgendy.nixura.presentation.navigation.NavEntry
import com.adhamelgendy.nixura.presentation.navigation.navTransition
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.flow.drop
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.adhamelgendy.nixura.data.auth.SessionManagerImpl
import com.adhamelgendy.nixura.domain.auth.AccountProfileSync
import com.adhamelgendy.nixura.domain.auth.SessionState
import com.adhamelgendy.nixura.presentation.auth.AccountScreen
import com.adhamelgendy.nixura.presentation.auth.AuthHost
import com.adhamelgendy.nixura.presentation.auth.ChangePasswordScreen
import com.adhamelgendy.nixura.presentation.auth.DeleteAccountScreen
import com.adhamelgendy.nixura.presentation.auth.LegalScreen
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.adhamelgendy.nixura.presentation.locale.AppLocale
import com.adhamelgendy.nixura.domain.locale.ContentLanguage
import com.adhamelgendy.nixura.presentation.locale.AppLocaleGateway
import com.adhamelgendy.nixura.domain.locale.AppLocales
import com.adhamelgendy.nixura.presentation.locale.LocalAppLocale
import com.adhamelgendy.nixura.presentation.locale.rememberArabicFontFamily
import com.adhamelgendy.nixura.presentation.platform.systemLanguageTag
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import com.adhamelgendy.nixura.presentation.deletion.UndoDeleteBar
import com.adhamelgendy.nixura.domain.integration.SyncIntegrationsUseCase
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.notification.NotificationSyncService
import com.adhamelgendy.nixura.domain.sync.SyncCoordinator
import com.adhamelgendy.nixura.presentation.components.Avatar
import com.adhamelgendy.nixura.presentation.components.DropletNavBar
import com.adhamelgendy.nixura.presentation.components.DropletNavItem
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.navigation.MainTabs
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.platform.SystemBarsEffect
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.profile.ProfileViewModel
import com.adhamelgendy.nixura.presentation.settings.SettingsViewModel
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.strings.stringsFor
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.theme.NixUraPalette
import com.adhamelgendy.nixura.presentation.theme.NixUraTheme
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AppRoot() {
    val settingsVm: SettingsViewModel = koinViewModel()
    val state by settingsVm.uiState.collectAsStateWithLifecycle()
    val navigator = koinInject<Navigator>()
    // Usage stats: one screen_view per screen change (fixed names, never ids). Dropped by Firebase while stats are off.
    val usageStats = koinInject<UsageStats>()
    LaunchedEffect(navigator) {
        snapshotFlow { screenNameOf(navigator.current) }.distinctUntilChanged().collect { usageStats.logScreen(it) }
    }
    val sync = koinInject<NotificationSyncService>()
    val firstContent = koinInject<com.adhamelgendy.nixura.presentation.startup.FirstContentSignal>()
    LaunchedEffect(Unit) {
        firstContent.shown.first { it } // re-planning every reminder waits until the first screen is up
        sync.run()
    }

    // Cloud sync: acts only while signed in. Guests stay completely offline.
    val cloudSync = koinInject<SyncCoordinator>()
    val syncScope = rememberCoroutineScope()
    LaunchedEffect(Unit) { cloudSync.run() }
    val calendarImport = koinInject<SyncIntegrationsUseCase>()
    LifecycleResumeEffect(Unit) {
        val job = syncScope.launch {
            runCatching { calendarImport(skipIfSyncedWithinMillis = SyncIntegrationsUseCase.FOREGROUND_SYNC_EVERY_MILLIS) }
            cloudSync.onAppForeground()
            // Linked calendars keep importing while the app is open (stops when it goes to the background).
            while (true) {
                delay(SyncIntegrationsUseCase.FOREGROUND_SYNC_EVERY_MILLIS)
                runCatching { calendarImport(skipIfSyncedWithinMillis = SyncIntegrationsUseCase.FOREGROUND_SYNC_EVERY_MILLIS) }
            }
        }
        onPauseOrDispose { job.cancel() }
    }

    // Accounts: optional sign-in. The app stays fully usable offline without an account ("Continue without an account").
    val sessionManager = koinInject<SessionManagerImpl>()
    val profileSync = koinInject<AccountProfileSync>()
    val session by sessionManager.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var authPromptSeen by remember { mutableStateOf<Boolean?>(null) }
    var wasSignedIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        sessionManager.restore()
        authPromptSeen = sessionManager.authPromptSeen()
    }
    LaunchedEffect(session) {
        when (session) {
            is SessionState.SignedIn -> {
                wasSignedIn = true
                authPromptSeen = false // a later sign-out shows the Landing screen again
                while (navigator.current is Route.Auth) navigator.back() // leave the sign-in screens
                profileSync.sync()
            }
            SessionState.SignedOut -> if (wasSignedIn) {
                wasSignedIn = false
                navigator.selectTab(Route.Home) // signed out / account deleted: do not stay on an account screen
            }
            SessionState.Loading -> Unit
        }
    }

    // The landing and sign-in screens are always the dark brand look, whatever the app's theme setting is.
    val inGate = state.loaded && session is SessionState.SignedOut && authPromptSeen == false
    val chosenDark = if (state.settings.followSystemTheme) isSystemInDarkTheme() else state.settings.darkTheme
    val darkTheme = chosenDark || inGate || navigator.current is Route.Auth
    // Language: the saved choice ("system", "en", "ar") → the language shown. Strings, layout direction (RTL for
    // Arabic), digits and the Arabic font all switch at once, without restarting. The OS is told too (Android 13+
    // per-app language), and a language picked in the phone's settings is taken back into the app.
    val localeGateway = koinInject<AppLocaleGateway>()
    var systemTag by remember { mutableStateOf(systemLanguageTag()) }
    val loadedNow by rememberUpdatedState(state.loaded)
    LifecycleResumeEffect(Unit) {
        systemTag = systemLanguageTag()
        if (loadedNow) localeGateway.externalChoice()?.let(settingsVm::onLanguage)
        onPauseOrDispose { }
    }
    LaunchedEffect(state.loaded, state.settings.languageCode) {
        if (state.loaded) localeGateway.apply(state.settings.languageCode)
    }
    val language = AppLocales.resolve(state.settings.languageCode, systemTag)
    // Coach replies, notifications and the habit catalog (domain text) follow the same language.
    val contentLanguage = koinInject<ContentLanguage>()
    remember(state.settings.languageCode, systemTag) { contentLanguage.update(state.settings.languageCode) }
    val arabicFont = rememberArabicFontFamily()
    val appLocale = remember(language, state.settings.digitStyle, arabicFont) {
        AppLocale(language = language, digitStyle = state.settings.digitStyle, arabicFont = arabicFont)
    }
    CompositionLocalProvider(
        LocalAppLocale provides appLocale,
        LocalLayoutDirection provides if (appLocale.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
    NixUraTheme(darkTheme = darkTheme) {
        SystemBarsEffect(darkTheme)
        // Looping animations stop while the app is in the background (battery), and resume where they were.
        com.adhamelgendy.nixura.presentation.components.AnimationsWhileVisible {
        CompositionLocalProvider(LocalStrings provides stringsFor(language)) {
            // The intro runs once per device, over the whole window, bars included. After it, each screen shows its
            // first-visit tips; their targets are only tracked while some tip is still waiting to be seen.
            val inMainApp = state.loaded && session !is SessionState.Loading && authPromptSeen != null && !inGate
            val guideActive = inMainApp && !state.settings.guideCompleted
            val guideTargets = remember { GuideTargets() }
            val guideVm: GuideViewModel = koinViewModel()
            val guideProgress by guideVm.progress.collectAsStateWithLifecycle()
            val voiceVm: com.adhamelgendy.nixura.presentation.voice.VoiceNoteViewModel = koinViewModel()
            val voiceStage by voiceVm.stage.collectAsStateWithLifecycle()
            val seenTips = guideProgress?.seenTips
            // Rewards not seen yet play over every screen: on opening the app ("since last visit"), from a reward
            // notification, or the moment one is earned in the app (then no notification is posted).
            val journeyVm: com.adhamelgendy.nixura.presentation.journey.JourneyViewModel = koinViewModel()
            val journey by journeyVm.uiState.collectAsStateWithLifecycle()
            val playRewards = inMainApp && !guideActive
            val rewardsPlaying = playRewards && journey.screens.isNotEmpty()
            // Tips wait while a reward plays, so they never sit under it.
            val tracking = inMainApp && !guideActive && seenTips != null && tipsPending(seenTips) && !rewardsPlaying
            // The night sky behind the whole window, status bar included (dark theme, unless switched off in Settings).
            NightSkyHost(enabled = state.settings.nightSkyEnabled, glassNavBar = state.settings.glassNavBar) {
                Box(
                    Modifier
                        .fillMaxSize()
                        // Status bar, cutout and sides here; NOT gesture insets (those caused wide side/bottom gaps). The bottom
                        // (navigation bar, keyboard) is applied by each screen, so the tab pages can scroll behind the
                        // floating nav bar down to the edge of the screen.
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                ) {
                    // Start-up is "fully drawn" when a real screen shows; Home says so itself once its lists are read.
                    if (inGate || guideActive || (inMainApp && navigator.current != Route.Home)) {
                        LaunchedEffect(Unit) { firstContent.contentShown() }
                    }
                    when {
                        !state.loaded -> Unit
                        session is SessionState.Loading || authPromptSeen == null -> Unit
                        inGate -> Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) { AuthGate(
                            navigator,
                            onEnterAsGuest = {
                                navigator.selectTab(Route.Home) // the guest link can be tapped from inside the sign-in screens
                                scope.launch { sessionManager.markAuthPromptSeen(); authPromptSeen = true }
                            },
                        ) }
                        else -> CompositionLocalProvider(LocalGuideTargets provides guideTargets.takeIf { tracking }) {
                            MainContent(navigator)
                        }
                    }
                }
                if (inMainApp && !guideActive) com.adhamelgendy.nixura.presentation.today.TodayOffer()
                // Tips wait while the voice sheet is open, so they never cover it.
                if (tracking && seenTips != null && voiceStage == com.adhamelgendy.nixura.presentation.voice.VoiceStage.Idle) {
                    TipHost(
                        route = navigator.current,
                        targets = guideTargets,
                        seen = seenTips,
                        signedIn = session is SessionState.SignedIn,
                        onSeen = guideVm::onTipSeen,
                        onSignIn = { navigator.push(Route.Auth.Login) },
                    )
                }
                if (playRewards) com.adhamelgendy.nixura.presentation.journey.RewardMomentsHost(journeyVm, journey.screens)
                if (guideActive) {
                    val profileVm: ProfileViewModel = koinViewModel()
                    val profile by profileVm.uiState.collectAsStateWithLifecycle()
                    IntroFlow(
                        currentName = profile.name,
                        signedIn = session is SessionState.SignedIn,
                        voiceAvailable = voiceVm.supported,
                        onFinish = { name, step ->
                            if (name.isNotBlank()) profileVm.onSave(name, profile.email, profile.age?.toString().orEmpty(), profile.gender) {}
                            settingsVm.onGuideFinished()
                            navigator.selectTab(Route.Home)
                            when (step) {
                                FirstStep.Quit -> navigator.push(Route.BadHabitForm())
                                FirstStep.Build -> navigator.push(Route.GoodHabitForm())
                                FirstStep.Event -> navigator.push(Route.EventForm())
                                FirstStep.SayIt -> voiceVm.open()
                                FirstStep.LookAround -> Unit
                            }
                        },
                    )
                }
            }
        }
        }
    }
    }
}

@Composable
private fun MainContent(navigator: Navigator) {
    // The voice note sheet: opened by the Home voice card, and by the coach chat to review the items it suggests.
    com.adhamelgendy.nixura.presentation.voice.VoiceNoteHost(navigator)
    // The support sheet right after a slip, from any screen that records one.
    com.adhamelgendy.nixura.presentation.relapse.SlipSupportHost(navigator)
    val route = navigator.current
    val reducedMotion = rememberReducedMotion()
    // All pager tabs share one state (Route.Home stands for "the tab host"), so swiping/tapping between them never
    // animates the whole screen; only entering/leaving the host (detail screens, Profile, Settings, the Coach) does.
    val host: Route = if (MainTabs.isPagerTab(route)) Route.Home else route
    val sky = LocalNightSky.current
    androidx.compose.runtime.SideEffect { sky?.show(host.skyStrength()) }
    LaunchedEffect(host, sky) { sky?.settleScroll() }
    AnimatedContent(
        targetState = NavEntry(host, navigator.stack.size),
        contentKey = { it.route },
        transitionSpec = { navTransition(reducedMotion) },
        label = "route",
    ) { entry ->
        // Over the sky the screens are see-through; while one slides over another, each carries a still copy of the
        // sky so the two never show through each other (as the solid background did).
        Box(Modifier.fillMaxSize().then(if (sky == null) Modifier.background(Nix.colors.background) else Modifier)) {
            if (sky != null && transition.isRunning) SkyCopy(Modifier.matchParentSize())
            if (entry.route == Route.Home) {
                TabsHost(navigator, initialTab = if (MainTabs.isPagerTab(navigator.current)) navigator.current else Route.Home)
            } else {
                // The coach is full-screen: no top bar, no bottom nav (it has its own compact header with a back button).
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) {
                    RouteContent(entry.route, navigator)
                }
            }
        }
    }
}

/**
 * Top bar + swipeable pager + droplet bottom bar for the four pager tabs.
 *
 * Source of truth for "which tab" is [Navigator] (so Home's "See all" links, widget deep links and the back
 * button keep working); the pager is kept in sync in both directions:
 * - navigator changed (tap, link, back) -> pager animates to that page;
 * - user swiped and the pager *settled* -> navigator selects that tab (mid-swipe positions are ignored).
 */
@Composable
private fun TabsHost(navigator: Navigator, initialTab: Route) {
    val s = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val pagerState = rememberPagerState(initialPage = MainTabs.pageOf(initialTab) ?: 0) { MainTabs.pagerTabs.size }
    // True from the moment a finger drags the pages until the next tap, link or Back moves them. Only then is a page
    // the pager stops on the user's choice. A tap that cuts off the animation of an earlier tap also lets the pager
    // "settle" for a moment on the page it was passing (Events, then Home quickly, stopped on Quit or half-way);
    // that page must never override the tap.
    val fingerDriven = remember { booleanArrayOf(false) }
    LaunchedEffect(pagerState) {
        pagerState.interactionSource.interactions.collect { if (it is DragInteraction.Start) fingerDriven[0] = true }
    }
    // Page the pager itself just reported to the navigator. That change must not be sent back as an animation:
    // a touch that stops a fling settles the pager for a moment, and animating to that page then pulled the pager
    // against the user's reverse swipe (it stopped, then carried on to the first page).
    val pagerReported = remember { intArrayOf(-1) }

    // navigator -> pager
    val navigatorTab = navigator.current
    LaunchedEffect(navigatorTab) {
        val page = MainTabs.pageOf(navigatorTab) ?: return@LaunchedEffect // leaving the host (detail, coach...)
        if (page == pagerReported[0]) {
            pagerReported[0] = -1
            return@LaunchedEffect
        }
        pagerReported[0] = -1
        fingerDriven[0] = false
        // A new tap always wins: stop a fling still running, then go all the way (also from half-way between pages).
        pagerState.stopScroll(MutatePriority.UserInput)
        if (pagerState.currentPage != page || pagerState.currentPageOffsetFraction != 0f) {
            if (reducedMotion) {
                pagerState.animateScrollToPage(page, animationSpec = tween(120))
            } else {
                pagerState.animateScrollToPage(page, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            }
        }
    }
    // pager -> navigator (settled page only, and only after a finger moved the pages)
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            if (!fingerDriven[0]) return@collect
            val tab = MainTabs.pagerTabs[page]
            if (MainTabs.isPagerTab(navigator.current) && navigator.current != tab) {
                pagerReported[0] = page
                navigator.selectTab(tab)
            }
        }
    }
    // Haptic tick when a swipe lands on a different page (taps give theirs on the tap).
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.drop(1).collect {
            if (fingerDriven[0]) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val items = remember(s) {
        listOf(
            DropletNavItem(NixIcon.Home, s.navHome),
            DropletNavItem(NixIcon.Shield, s.navQuit),
            DropletNavItem(NixIcon.CircleCheck, s.navBuild),
            DropletNavItem(NixIcon.Calendar, s.navEvents),
            DropletNavItem(NixIcon.Sparkle, s.navCoach),
        )
    }

    // The bar floats over the pages: they run to the bottom edge and scroll behind it (owner, 2026-11-23).
    val density = LocalDensity.current
    var barHeight by remember { mutableStateOf(0.dp) }
    // The glass bar shows the pages under it, blurred, as they scroll by.
    val pages = remember { FrostSource() }
    val glassBar = LocalGlassNavBar.current
    Column(Modifier.fillMaxSize()) {
        TopBar(navigator)
        Box(Modifier.weight(1f).fillMaxWidth()) {
        CompositionLocalProvider(LocalFloatingBarInset provides barHeight) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().frostSource(pages, enabled = glassBar),
            // Neighbours are pre-composed so a swipe never reveals an empty page; farther pages are disposed
            // (their scroll positions are saved by the pager and restored when they return).
            beyondViewportPageCount = 1,
            key = { it },
        ) { page ->
            Box(
                Modifier.fillMaxSize().semantics {
                    // TalkBack must only see the visible page; the bar is the way to move between tabs.
                    if (page != pagerState.currentPage) hideFromAccessibility()
                },
            ) {
                // The pager keeps the neighbours composed; their looping animations run only while any part of the
                // page is on screen (both pages during a swipe), so a hidden prayer card no longer redraws the app.
                val parentRunning = LocalAnimationsRunning.current
                val onScreen by remember(page) {
                    derivedStateOf { abs(page - (pagerState.currentPage + pagerState.currentPageOffsetFraction)) < 1f }
                }
                CompositionLocalProvider(LocalAnimationsRunning provides (parentRunning && onScreen)) {
                    when (MainTabs.pagerTabs[page]) {
                        Route.Home -> HomeScreen(navigator)
                        Route.BadHabits -> BadHabitsScreen(navigator)
                        Route.GoodHabits -> GoodHabitsScreen(navigator)
                        else -> EventsScreen(navigator)
                    }
                }
            }
        }
        }
            // Undo for a long-press delete, just above the bar, on every tab.
            UndoDeleteBar(Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp + barHeight))
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { barHeight = with(density) { it.height.toDp() } }
                    // Above the phone's navigation bar and the keyboard; the pages still show in the gap under the bar.
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
            ) {
        DropletNavBar(
            items = items,
            position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            reducedMotion = reducedMotion,
            behind = if (glassBar) pages else null,
            onSelect = { index ->
                val tab = MainTabs.barTabs[index]
                if (tab != navigator.current) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    navigator.selectTab(tab)
                }
            },
        )
            }
        }
    }
}

@Composable
private fun RouteContent(route: Route, navigator: Navigator) {
    when (route) {
        Route.Home -> HomeScreen(navigator)
        Route.BadHabits -> BadHabitsScreen(navigator)
        Route.GoodHabits -> GoodHabitsScreen(navigator)
        Route.Events -> EventsScreen(navigator)
        Route.Coach -> CoachScreen(navigator)
        Route.CoachHistory -> CoachHistoryScreen(navigator)
        Route.Profile -> ProfileScreen(navigator)
        Route.Settings -> SettingsScreen(navigator)
        Route.Integrations -> IntegrationsScreen(navigator)
        is Route.BadHabitDetail -> BadHabitDetailScreen(route.habitId, navigator)
        is Route.GoodHabitDetail -> GoodHabitDetailScreen(route.habitId, navigator)
        is Route.BadHabitForm -> BadHabitFormScreen(route.editId, navigator)
        is Route.GoodHabitForm -> GoodHabitFormScreen(route.editId, navigator)
        is Route.EventForm -> EventFormScreen(route.editId, navigator)
        is Route.Auth -> AuthHost(route, navigator, onGuest = null)
        Route.Account -> AccountScreen(navigator)
        Route.ChangePassword -> ChangePasswordScreen(navigator)
        Route.DeleteAccount -> DeleteAccountScreen(navigator)
        is Route.Legal -> LegalScreen(route.document, navigator)
        Route.KeepNixUra -> com.adhamelgendy.nixura.presentation.support.KeepNixUraScreen(navigator)
        Route.ReportBug -> com.adhamelgendy.nixura.presentation.support.ReportBugScreen(navigator)
        Route.Help -> com.adhamelgendy.nixura.presentation.support.HelpScreen(navigator)
        is Route.HelpTopic -> com.adhamelgendy.nixura.presentation.support.HelpTopicScreen(route.topic, navigator)
        is Route.Journey -> com.adhamelgendy.nixura.presentation.journey.JourneyScreen(route.focusKey, navigator)
    }
}

@Composable
private fun TopBar(navigator: Navigator) {
    val c = Nix.colors
    val profileVm: ProfileViewModel = koinViewModel()
    val profile by profileVm.uiState.collectAsStateWithLifecycle()
    var accountSheetOpen by rememberSaveable { mutableStateOf(false) }
    // Back from Profile or Settings (opened from the sheet) lands on the sheet again, not on the bare tab.
    LaunchedEffect(navigator.current) { if (navigator.takeAccountSheetReturn()) accountSheetOpen = true }
    if (accountSheetOpen) AccountSheet(profile.name, navigator, onDismiss = { accountSheetOpen = false })
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The logo alone (no dark square), lifted off the bar with a soft drop shadow (preview 2026-11-14).
        // Light theme (2026-11-18): a fresh cut of the artwork that keeps the chain links solid (the dark cut has
        // see-through gaps that showed on cream) and a soft purple shadow instead of the black one.
        val logo = if (c.isDark) Res.drawable.nixura_logo else Res.drawable.nixura_logo_light
        val shadow = if (c.isDark) Color.Black.copy(alpha = 0.6f) else NixUraPalette.Purple.copy(alpha = 0.28f)
        Box(Modifier.size(38.dp)) {
            Image(
                painterResource(logo),
                contentDescription = null,
                colorFilter = ColorFilter.tint(shadow),
                modifier = Modifier.matchParentSize().offset(x = 1.dp, y = 3.dp).blur(3.dp),
            )
            Image(painterResource(logo), contentDescription = null, modifier = Modifier.matchParentSize())
        }
        Spacer(Modifier.width(10.dp))
        Text("NixUra", style = NixType.Heading, color = c.textPrimary)
        Spacer(Modifier.weight(1f))
        Avatar(
            initial = profile.name.ifBlank { profile.accountEmail ?: "N" },
            size = 40.dp,
            modifier = Modifier.pressable(pressedScale = 0.9f, haptic = true) { accountSheetOpen = true },
        )
    }
}
