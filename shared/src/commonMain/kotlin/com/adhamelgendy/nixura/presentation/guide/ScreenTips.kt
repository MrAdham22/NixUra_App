package com.adhamelgendy.nixura.presentation.guide

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.adhamelgendy.nixura.domain.guide.TipQueue
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixButtonStyle
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.strings.Strings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import kotlinx.coroutines.delay

/**
 * A first-visit tip: shown once, the first time [target] is on screen on a route that [on] accepts. Its text and the
 * element it points at are defined together, so they cannot drift apart. [id]s are stored: never rename one.
 */
internal data class ScreenTip(
    val id: String,
    val target: GuideTarget,
    val on: (Route) -> Boolean,
    val text: (Strings, signedIn: Boolean) -> Pair<String, String>,
    /** Guests on the coach get a "Sign in" button next to "Got it". */
    val offersSignIn: (signedIn: Boolean) -> Boolean = { false },
)

/** Every tip, at most two per screen, in the order they play. */
internal val screenTips: List<ScreenTip> = listOf(
    ScreenTip("home.scores", GuideTarget.Progress, { it == Route.Home }, { s, _ -> s.tipScoresTitle to s.tipScoresBody }),
    ScreenTip("home.voice", GuideTarget.Voice, { it == Route.Home }, { s, signedIn -> s.tipVoiceTitle to if (signedIn) s.tipVoiceBody else s.tipVoiceGuestBody }),
    ScreenTip("quit.card", GuideTarget.QuitCard, { it == Route.BadHabits }, { s, _ -> s.tipQuitCardTitle to s.tipQuitCardBody }),
    ScreenTip("quit.timeline", GuideTarget.Timeline, { it is Route.BadHabitDetail }, { s, _ -> s.tipTimelineTitle to s.tipTimelineBody }),
    ScreenTip("good.card", GuideTarget.GoodCard, { it == Route.GoodHabits }, { s, _ -> s.tipGoodCardTitle to s.tipGoodCardBody }),
    ScreenTip("good.calendar", GuideTarget.Calendar, { it is Route.GoodHabitDetail }, { s, _ -> s.tipCalendarTitle to s.tipCalendarBody }),
    ScreenTip("events.card", GuideTarget.EventCard, { it == Route.Events }, { s, _ -> s.tipEventCardTitle to s.tipEventCardBody }),
    ScreenTip(
        "coach.mode", GuideTarget.CoachHeader, { it == Route.Coach },
        { s, signedIn -> if (signedIn) s.tipCoachAiTitle to s.tipCoachAiBody else s.tipCoachGuestTitle to s.tipCoachGuestBody },
        offersSignIn = { signedIn -> !signedIn },
    ),
    ScreenTip("profile.scores", GuideTarget.ProfileScores, { it == Route.Profile }, { s, _ -> s.tipProfileTitle to s.tipProfileBody }),
)

/** The tips a Help topic's "Show me" plays again. */
internal fun tipIdsFor(targets: Set<GuideTarget>): List<String> = screenTips.filter { it.target in targets }.map { it.id }

/** True while at least one tip is waiting, so targets are only tracked while they may still be needed. */
internal fun tipsPending(seen: Set<String>): Boolean = screenTips.any { it.id !in seen }

/**
 * Shows the next unseen tip for [route] once the screen has settled (no tip pops up mid-transition) and its target
 * is really inside the window. One tip at a time; "Got it" or a tap on the highlight stores it as seen.
 */
@Composable
fun TipHost(
    route: Route,
    targets: GuideTargets,
    seen: Set<String>,
    signedIn: Boolean,
    onSeen: (String) -> Unit,
    onSignIn: () -> Unit,
    busy: Set<GuideTarget> = emptySet(),
) {
    val s = LocalStrings.current
    var settled by remember(route) { mutableStateOf(false) }
    LaunchedEffect(route) {
        delay(SETTLE_MILLIS)
        settled = true
    }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    // Measure the window even while no tip shows, so the first one appears in the right place.
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot(); size = it.size })
    if (!settled || size == IntSize.Zero) return
    val window = Rect(Offset.Zero, size.toSize())
    // A busy target (another overlay sits on it) waits; the screen's other tip may go first.
    fun holeOf(target: GuideTarget): Rect? =
        if (target in busy) null else targets.bounds[target]?.translate(-origin)?.takeIf { window.contains(it.center) }?.intersect(window)
    val tip = TipQueue.next(screenTips.filter { it.on(route) }, { it.id }, seen) { holeOf(it.target) != null } ?: return
    val hole = holeOf(tip.target) ?: return
    val (title, body) = tip.text(s, signedIn)
    Spotlight(hole, size, key = tip.id) {
        Text(title, style = NixType.Heading, color = Nix.colors.textPrimary)
        Spacer(Modifier.height(4.dp))
        Text(body, style = NixType.Body, color = Nix.colors.textSecondary)
        Spacer(Modifier.height(14.dp))
        if (tip.offersSignIn(signedIn)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NixButton(s.authSignIn, { onSeen(tip.id); onSignIn() }, Modifier.weight(1f), style = NixButtonStyle.Secondary)
                NixButton(s.tipGotIt, { onSeen(tip.id) }, Modifier.weight(1f))
            }
        } else {
            NixButton(s.tipGotIt, { onSeen(tip.id) }, Modifier.fillMaxWidth())
        }
    }
}

/**
 * Dims everything except [hole] (in this box's coordinates) and shows [content] in a card above or below it, on the
 * side with more room; a target too tall for either side gets the card over its lower edge. Works in RTL as is,
 * because the hole comes from real layout bounds.
 */
@Composable
internal fun Spotlight(hole: Rect, size: IntSize, key: Any, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val c = Nix.colors
    val margin = with(density) { 8.dp.toPx() }
    val shown = hole.inflate(margin)
    val animated by animateRectAsState(shown, tween(320), label = "tipHole")
    val radius = with(density) { 22.dp.toPx() }
    val ring = c.accentWarm
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawBehind {
                drawRect(Color(0xE0100E24))
                drawRoundRect(Color.Black, animated.topLeft, animated.size, CornerRadius(radius), blendMode = BlendMode.Clear)
                drawRoundRect(ring, animated.topLeft, animated.size, CornerRadius(radius), style = Stroke(2.dp.toPx()))
            }
            // Only the card's own button closes a tip: a stray tap or scroll anywhere else is swallowed, so the
            // tip never vanishes before it is read (owner request 2026-12-03). The card's button sees the touch
            // first, because this box takes events only after its children in the main pass.
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
    ) {
        val pad = 16.dp
        val minRoom = with(density) { 220.dp.toPx() }
        val above = shown.top
        val below = size.height - shown.bottom
        val cardModifier = when {
            below >= minRoom && below >= above ->
                Modifier.align(Alignment.TopCenter).padding(start = pad, end = pad, top = with(density) { shown.bottom.toDp() } + 12.dp)
            above >= minRoom ->
                Modifier.align(Alignment.BottomCenter).padding(start = pad, end = pad, bottom = with(density) { (size.height - shown.top).toDp() } + 12.dp)
            else -> Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(pad)
        }
        AnimatedContent(
            targetState = key,
            modifier = cardModifier.fillMaxWidth(),
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
            label = "tipCard",
        ) { _ ->
            NixCard(Modifier.fillMaxWidth(), color = c.surfaceRaised) { content() }
        }
    }
}

private const val SETTLE_MILLIS = 700L
