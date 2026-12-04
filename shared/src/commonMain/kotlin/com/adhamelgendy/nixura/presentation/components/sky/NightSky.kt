package com.adhamelgendy.nixura.presentation.components.sky

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.adhamelgendy.nixura.presentation.components.LocalAnimationsRunning
import com.adhamelgendy.nixura.presentation.platform.TiltXY
import com.adhamelgendy.nixura.presentation.platform.backdropBlurSupported
import com.adhamelgendy.nixura.presentation.platform.rememberDeviceTilt2D
import com.adhamelgendy.nixura.presentation.platform.rememberPowerSaveMode
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixUraPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * The night sky behind the app (owner decision 2026-12-04), or null where there is none: the light theme, the
 * "Night sky background" setting off. Frosted surfaces read it to show the sky blurred under themselves.
 */
val LocalNightSky = staticCompositionLocalOf<NightSkyState?> { null }

/**
 * Whether the floating nav bar is frosted glass that blurs the page under it: always over the night sky, and with the
 * sky off too while the "Glass nav bar" setting is on (owner decision 2026-12-04; dark theme, where a live blur works).
 */
val LocalGlassNavBar = staticCompositionLocalOf { false }

/** How see-through a frosted surface is: its own colour at this opacity over the frosted sky (mock: 0.58). */
const val FROST_TINT_ALPHA = 0.5f

/** A frosted card's own painting (good-habit fill, event gradient) at this opacity, so its colour still leads. */
const val FROST_PAINT_ALPHA = 0.62f

/**
 * The hairline edge of a frosted surface: light catches its top edge and fades down the sides, the way a pane of glass
 * looks. No sheen over the face: on small tiles it read as a glow (owner, 2026-12-04).
 */
private val FrostRim = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.24f),
    0.35f to Color.White.copy(alpha = 0.08f),
    1f to Color.White.copy(alpha = 0.04f),
)

/** The glass edge of a frosted surface; use it in place of a border. */
fun Modifier.frostRim(shape: Shape): Modifier = border(0.8.dp, FrostRim, shape)

/** Live blur of the page under the floating nav bar (the only surface that blurs live). */
private val LensBlur = 18.dp

/**
 * What the sky shows and where its layers are. One per app window, made by [NightSkyHost]. Layer pictures are drawn
 * once (the far layer into a small cached bitmap per strength, the star layers into recorded layers) and then only
 * moved: scroll, tilt and the strength fade change layer positions and opacity, never the drawing. Only the few
 * near stars (12 times a second) and a passing meteor repaint. Frosted surfaces copy from small pre-frosted pictures.
 */
@Stable
class NightSkyState internal constructor() {
    internal var geometry by mutableStateOf<SkyGeometry?>(null)
    internal var farQuiet by mutableStateOf<ImageBitmap?>(null)
    internal var farBalanced by mutableStateOf<ImageBitmap?>(null)

    // The sky as frosted glass sees it, drawn once, soft and small: frosted surfaces only copy a piece of these, so
    // they cost one image draw each and need no live blur (it made scrolling lag with many cards on screen).
    internal var frostFarQuiet by mutableStateOf<ImageBitmap?>(null)
    internal var frostFarBalanced by mutableStateOf<ImageBitmap?>(null)
    internal var frostStarsQuiet by mutableStateOf<ImageBitmap?>(null)
    internal var frostStarsExtra by mutableStateOf<ImageBitmap?>(null)

    /** 0 = Quiet, 1 = Balanced; fades between the two. */
    internal var balance by mutableFloatStateOf(1f)
    private var routeStrength by mutableStateOf(SkyStrength.BALANCED)
    private var quietHolds by mutableIntStateOf(0)

    /** Scroll of the current screen in pixels, from every list scrolled under the sky. */
    internal var scroll by mutableFloatStateOf(0f)
    internal var still by mutableStateOf(false)
    internal var tilt: State<TiltXY> = mutableStateOf(TiltXY.Zero)
    internal var timeMillis by mutableLongStateOf(0L)
    internal var meteor by mutableStateOf<MeteorPath?>(null)
    internal var meteorProgress by mutableFloatStateOf(0f)

    /** The host box: the sky's own coordinates (the whole window). Not state: read only to place frosted surfaces. */
    internal var root: LayoutCoordinates? = null

    internal val mid: List<MidStar> = SkyField.mid(SkyParams.Balanced.midStars)
    internal val near: List<NearStar> = SkyField.near(SkyParams.Balanced.nearStars)

    /** The strength now shown: Quiet while any sheet holds it, else the screen's own. */
    val strength: SkyStrength get() = if (quietHolds > 0) SkyStrength.QUIET else routeStrength

    /** The screen now shown asks for this strength. */
    fun show(strength: SkyStrength) {
        routeStrength = strength
    }

    /** A sheet is open: Quiet until [releaseQuiet]. */
    fun holdQuiet() {
        quietHolds++
    }

    fun releaseQuiet() {
        quietHolds = (quietHolds - 1).coerceAtLeast(0)
    }

    /** A new screen: the layers glide back to their resting place. */
    suspend fun settleScroll() {
        if (still || scroll == 0f) {
            scroll = 0f
            return
        }
        animate(scroll, 0f, animationSpec = tween(SETTLE_MILLIS)) { value, _ -> scroll = value }
    }

    internal fun addScroll(delta: Float) {
        if (!still) scroll = (scroll + delta).coerceAtLeast(0f)
    }

    /** Where [coordinates] are in the sky, or null when they are in another window (a sheet, a dialog). */
    internal fun positionOf(coordinates: LayoutCoordinates): Offset? {
        val sky = root ?: return null
        if (!sky.isAttached || !coordinates.isAttached) return null
        if (coordinates.findRootCoordinates() !== sky.findRootCoordinates()) return null
        return sky.localPositionOf(coordinates, Offset.Zero)
    }

    internal fun resize(size: IntSize, density: Float) {
        val old = geometry
        // The keyboard can shrink the window: keep the taller sky instead of redrawing it.
        val height = if (old != null && old.screen.width == size.width && old.density == density) maxOf(old.screen.height, size.height) else size.height
        if (old != null && old.screen.width == size.width && old.screen.height == height && old.density == density) return
        geometry = SkyGeometry(IntSize(size.width, height), density)
        farQuiet = null
        farBalanced = null
        frostFarQuiet = null
        frostFarBalanced = null
        frostStarsQuiet = null
        frostStarsExtra = null
    }

    // Under frosted glass the layers follow scroll only: tilt moves them a few dp, which the frost hides, and leaving
    // it out keeps every card from repainting while the phone is held in a hand.
    internal fun frostFarY(g: SkyGeometry): Float = -SkyMotion.farShift(scroll, g.farMaxShift)

    internal fun frostStarsY(g: SkyGeometry): Float = -SkyMotion.wrappedShift(scroll, SkyMotion.MID_SCROLL, g.layerH.toFloat())

    // Layer positions, in pixels, from the resting place (scroll, tilt). Read while drawing or in a graphics layer.
    internal fun farOffset(g: SkyGeometry): Offset {
        val t = tilt.value
        return Offset(-t.x * g.px(SkyMotion.FAR_TILT_DP), -SkyMotion.farShift(scroll, g.farMaxShift) - t.y * g.px(SkyMotion.FAR_TILT_DP))
    }

    internal fun midOffset(g: SkyGeometry): Offset {
        val t = tilt.value
        return Offset(-t.x * g.px(SkyMotion.MID_TILT_DP), -SkyMotion.wrappedShift(scroll, SkyMotion.MID_SCROLL, g.layerH.toFloat()) - t.y * g.px(SkyMotion.MID_TILT_DP))
    }

    internal fun nearOffset(g: SkyGeometry): Offset {
        val t = tilt.value
        return Offset(-t.x * g.px(SkyMotion.NEAR_TILT_DP), -SkyMotion.wrappedShift(scroll, SkyMotion.NEAR_SCROLL, g.layerH.toFloat()) - t.y * g.px(SkyMotion.NEAR_TILT_DP))
    }

    internal companion object {
        const val SETTLE_MILLIS = 500
        const val FADE_MILLIS = 600
        /** 12 steps a second: the slowest twinkle still breathes smoothly, and the app draws fewer frames at rest. */
        const val TWINKLE_STEP_MILLIS = 83L
    }
}

/** Sizes of the sky for one screen size, in pixels. Layers reach past the screen so tilt and scroll never show an edge. */
internal class SkyGeometry(val screen: IntSize, val density: Float) {
    fun px(dp: Float): Float = dp * density
    val bleedX = px(24f).roundToInt()
    val bleedTop = px(24f).roundToInt()
    val bleedBottom = px(116f).roundToInt()
    val layerW = screen.width + 2 * bleedX
    val layerH = screen.height + bleedTop + bleedBottom

    /** The far layer stops before its spare height under the screen runs out. */
    val farMaxShift = bleedBottom - px(SkyMotion.FAR_TILT_DP + 5f)

    /** The far layer is soft: a bitmap at about 1.25 pixels per dp is enough and keeps memory low (~3 MB). */
    val farScale = minOf(1f, 1.25f / density)

    /** The frosted pictures are soft by nature: 0.75 pixels per dp, scaled up smoothly, is the frost itself (~1 MB each). */
    val frostScale = minOf(1f, 0.75f / density)
}

/**
 * The whole app sits on this: the night sky with its layers, a dawn glow at the bottom and a veil under the status
 * bar, or the plain theme background when [enabled] is false or the theme is light. Scrolling any list inside moves
 * the layers at different speeds; so does tilting the phone. Still under reduced motion; no meteors, twinkles or
 * tilt under battery saver.
 */
@Composable
fun NightSkyHost(enabled: Boolean, modifier: Modifier = Modifier, glassNavBar: Boolean = false, content: @Composable () -> Unit) {
    val c = Nix.colors
    val on = enabled && c.isDark
    val state = if (on) remember { NightSkyState() } else null
    val density = LocalDensity.current
    Box(
        modifier
            .fillMaxSize()
            .background(c.background)
            .then(
                if (state == null) Modifier else Modifier
                    .nestedScroll(remember(state) { SkyScrollConnection(state) })
                    .onGloballyPositioned { state.root = it }
                    .onSizeChanged { state.resize(it, density.density) },
            ),
    ) {
        if (state != null) SkyLayers(state)
        val glassBar = state != null || (glassNavBar && c.isDark && backdropBlurSupported)
        CompositionLocalProvider(LocalNightSky provides state, LocalGlassNavBar provides glassBar, content = content)
    }
}

private class SkyScrollConnection(private val state: NightSkyState) : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        // A finger moving up scrolls the list on (consumed.y < 0): the sky follows, slower.
        if (consumed.y != 0f) state.addScroll(-consumed.y)
        return Offset.Zero
    }
}

@Composable
private fun SkyLayers(state: NightSkyState) {
    val reduced = rememberReducedMotion()
    val powerSave = rememberPowerSaveMode()
    val ambient = LocalAnimationsRunning.current && !reduced && !powerSave
    state.still = reduced
    state.tilt = rememberDeviceTilt2D(enabled = ambient)
    val g = state.geometry ?: return

    // Strength fade (Balanced on Home, Quiet on text screens and under sheets).
    val target = if (state.strength == SkyStrength.BALANCED) 1f else 0f
    LaunchedEffect(target, reduced) {
        if (reduced) state.balance = target
        else animate(state.balance, target, animationSpec = tween(NightSkyState.FADE_MILLIS)) { v, _ -> state.balance = v }
    }
    // The far picture of the strength shown, drawn once off the main thread.
    LaunchedEffect(g, state.strength) {
        val strength = state.strength
        if (strength == SkyStrength.BALANCED && state.farBalanced == null) {
            val (far, frost) = withContext(Dispatchers.Default) { drawFarBitmap(g, SkyParams.Balanced) to drawFrostFar(g, SkyParams.Balanced) }
            state.farBalanced = far
            state.frostFarBalanced = frost
        } else if (strength == SkyStrength.QUIET && state.farQuiet == null) {
            val (far, frost) = withContext(Dispatchers.Default) { drawFarBitmap(g, SkyParams.Quiet) to drawFrostFar(g, SkyParams.Quiet) }
            state.farQuiet = far
            state.frostFarQuiet = frost
        }
        if (state.frostStarsQuiet == null) {
            val quiet = 0 until SkyParams.Quiet.midStars
            val extra = SkyParams.Quiet.midStars until state.mid.size
            val quietNear = 0 until SkyParams.Quiet.nearStars
            val extraNear = SkyParams.Quiet.nearStars until state.near.size
            val (q, e) = withContext(Dispatchers.Default) {
                drawFrostStars(g, state.mid, quiet, state.near, quietNear) to drawFrostStars(g, state.mid, extra, state.near, extraNear)
            }
            state.frostStarsQuiet = q
            state.frostStarsExtra = e
        }
    }
    // Twinkles: a slow step (12 a second), not every frame.
    LaunchedEffect(ambient) {
        while (ambient) {
            delay(NightSkyState.TWINKLE_STEP_MILLIS)
            state.timeMillis += NightSkyState.TWINKLE_STEP_MILLIS
        }
    }
    // Meteors: one now and then, somewhere on screen, on every screen with the sky (owner, 2026-12-04).
    val topInset = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat()
    LaunchedEffect(ambient, g) {
        state.meteor = null
        while (ambient) {
            delay(Random.nextLong(Meteors.MIN_GAP_MILLIS, Meteors.MAX_GAP_MILLIS + 1))
            state.meteor = Meteors.pick(
                random = { Random.nextFloat() },
                width = g.screen.width.toFloat(),
                height = g.screen.height.toFloat(),
                travelX = g.px(Meteors.TRAVEL_X_DP),
                travelY = g.px(Meteors.TRAVEL_Y_DP),
                tail = g.px(Meteors.TAIL_DP),
                margin = g.px(16f),
                top = topInset,
                bottomLimit = g.screen.height * 0.62f,
            )
            var start = -1L
            while (true) {
                val p = withFrameMillis { now ->
                    if (start < 0) start = now
                    (now - start).toFloat() / Meteors.DURATION_MILLIS
                }
                state.meteorProgress = p.coerceAtMost(1f)
                if (p >= 1f) break
            }
            state.meteor = null
        }
    }

    // Far: gradient, nebula, dust and dim stars (bitmap).
    Spacer(
        Modifier.overscan(g, g.layerH)
            .graphicsLayer { val o = state.farOffset(g); translationX = o.x; translationY = o.y }
            .drawBehind { drawFarImages(state, IntOffset.Zero) },
    )
    // Middle stars: the Quiet ones, then the Balanced extras fading with the strength.
    Spacer(
        Modifier.overscan(g, g.layerH * 2)
            .graphicsLayer { val o = state.midOffset(g); translationX = o.x; translationY = o.y }
            .drawBehind { drawMid(state.mid, g, 0 until SkyParams.Quiet.midStars, 1f) },
    )
    Spacer(
        Modifier.overscan(g, g.layerH * 2)
            .graphicsLayer {
                val o = state.midOffset(g); translationX = o.x; translationY = o.y
                alpha = state.balance
                compositingStrategy = CompositingStrategy.ModulateAlpha // no offscreen buffer for a fading layer
            }
            .drawBehind { drawMid(state.mid, g, SkyParams.Quiet.midStars until state.mid.size, 1f) },
    )
    // Dawn glow and hills: they stay put.
    Spacer(Modifier.overscan(g, g.layerH).graphicsLayer { alpha = SkyMotion.lerp(SkyParams.Quiet.horizon, SkyParams.Balanced.horizon, state.balance); compositingStrategy = CompositingStrategy.ModulateAlpha }.drawBehind { drawHorizon(g) })
    Spacer(Modifier.overscan(g, g.layerH).graphicsLayer { alpha = SkyMotion.lerp(SkyParams.Quiet.hills, SkyParams.Balanced.hills, state.balance); compositingStrategy = CompositingStrategy.ModulateAlpha }.drawBehind { drawHills(g) })
    // Near twinkling stars.
    Spacer(
        Modifier.overscan(g, g.layerH * 2)
            .graphicsLayer { val o = state.nearOffset(g); translationX = o.x; translationY = o.y }
            .drawBehind { drawNear(state, g) },
    )
    // A passing meteor.
    Spacer(Modifier.fillMaxSize().drawBehind { drawMeteor(state, g) })
    // Veil: the status bar and titles always read.
    Spacer(Modifier.fillMaxSize().drawBehind { drawVeil(g) })
}

/** Lays a layer out [height] tall and as wide as the sky, from just above and before the screen. */
private fun Modifier.overscan(g: SkyGeometry, height: Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints.fixed(g.layerW, height))
    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(-g.bleedX, -g.bleedTop) }
}

/**
 * Content that a frosted surface floating over it shows blurred: the pages under the nav bar. Mark the content with
 * [frostSource] and pass this to [FrostedBackdrop] as `behind`.
 */
@Stable
class FrostSource {
    internal var layer: GraphicsLayer? = null
    internal var position by mutableStateOf<Offset?>(null)
}

/**
 * Records this content so a [FrostedBackdrop] over it can show it blurred. The content still draws as before, once;
 * the surface over it replays the same recording, so nothing is drawn twice when the page changes. No effect when not
 * [enabled].
 */
@Composable
fun Modifier.frostSource(source: FrostSource, enabled: Boolean): Modifier {
    if (!enabled) return this
    val layer = rememberGraphicsLayer()
    SideEffect { source.layer = layer }
    return this
        .onGloballyPositioned { val p = it.positionInRoot(); if (p != source.position) source.position = p }
        .drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }
}

/**
 * The glass under a frosted surface: the sky as frosted glass sees it at this spot (soft nebula, stars as small
 * lights, the dawn glow), then [tint]. With [behind] (the nav bar over the pages) the page under it shows too, under a
 * live blur (Android 12+ and iOS; older Android shows the frosted sky only). Stars slide by under the glass as the page
 * scrolls. Where there is no sky here (light theme, setting off, inside a sheet or dialog window) it is [solid]. Put
 * it first in a Box, with `Modifier.matchParentSize()`, and give the Box a [frostRim].
 */
@Composable
fun FrostedBackdrop(
    shape: Shape,
    solid: Color,
    modifier: Modifier = Modifier,
    tint: Color = solid.copy(alpha = solid.alpha * FROST_TINT_ALPHA),
    behind: FrostSource? = null,
) {
    val sky = LocalNightSky.current
    val lens = behind != null && backdropBlurSupported
    if (sky == null && !lens) {
        Spacer(modifier.background(solid, shape))
        return
    }
    // Without the sky (the "Glass nav bar" setting) the glass shows the page over the plain background.
    val base = Nix.colors.background
    val position = remember { mutableStateOf<Offset?>(null) }
    val inRoot = remember { mutableStateOf<Offset?>(null) }
    val blur = with(LocalDensity.current) { LensBlur.toPx() }
    Spacer(
        modifier
            .onGloballyPositioned {
                val p = if (sky != null) sky.positionOf(it) else it.positionInRoot()
                if (p != position.value) position.value = p
                if (lens) it.positionInRoot().let { r -> if (r != inRoot.value) inRoot.value = r }
            }
            .graphicsLayer {
                renderEffect = if (lens && position.value != null) BlurEffect(blur, blur, TileMode.Clamp) else null
                this.shape = shape
                clip = true
            }
            .drawBehind {
                val p = position.value
                if (p == null) {
                    drawRect(solid)
                    return@drawBehind
                }
                if (sky != null) drawFrostAt(sky, p) else drawRect(base)
                if (lens) {
                    val layer = behind?.layer
                    val at = behind?.position
                    val me = inRoot.value
                    if (layer != null && at != null && me != null) translate(at.x - me.x, at.y - me.y) { drawLayer(layer) }
                }
                drawRect(tint)
            },
    )
}

/** The frosted pictures as seen from [p], a point of the sky: one image draw per picture, then the dawn glow. */
private fun DrawScope.drawFrostAt(sky: NightSkyState, p: Offset) {
    val g = sky.geometry ?: return
    val b = sky.balance
    val x = (-g.bleedX - p.x).roundToInt()
    val dst = IntSize(g.layerW, g.layerH)
    fun image(img: ImageBitmap?, y: Float, alpha: Float) {
        if (img == null || alpha <= 0f || y > size.height || y + g.layerH < 0f) return
        drawImage(img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset(x, y.roundToInt()), dst, alpha = alpha)
    }
    val top = -g.bleedTop - p.y
    val farY = top + sky.frostFarY(g)
    if (sky.frostFarQuiet != null) {
        image(sky.frostFarQuiet, farY, 1f)
        image(sky.frostFarBalanced, farY, b)
    } else {
        image(sky.frostFarBalanced, farY, 1f)
    }
    val starsY = top + sky.frostStarsY(g)
    for (copy in 0..1) {
        val y = starsY + copy * g.layerH
        image(sky.frostStarsQuiet, y, 1f)
        image(sky.frostStarsExtra, y, b)
    }
    translate(x.toFloat(), top) { drawHorizon(g, SkyMotion.lerp(SkyParams.Quiet.horizon, SkyParams.Balanced.horizon, b)) }
}

/**
 * A copy of the sky, standing still in the window, for a screen that is sliding in or out: it covers the other screen
 * the way the old solid background did, while the sky looks like one sky that never moves.
 */
@Composable
fun SkyCopy(modifier: Modifier = Modifier) {
    val sky = LocalNightSky.current ?: return
    val position = remember { mutableStateOf<Offset?>(null) }
    Spacer(
        modifier
            .onGloballyPositioned { position.value = sky.positionOf(it) }
            .graphicsLayer { clip = true }
            .drawBehind {
                val p = position.value ?: return@drawBehind
                drawRect(NixUraPalette.Navy)
                drawSkyAt(sky, p)
            },
    )
}

/** The whole sky as seen from [p], a point of the sky (where a sliding screen sits). */
private fun DrawScope.drawSkyAt(sky: NightSkyState, p: Offset) {
    val g = sky.geometry ?: return
    drawFar(sky, p)
    val origin = Offset(-g.bleedX - p.x, -g.bleedTop - p.y)
    val mid = sky.midOffset(g)
    translate(origin.x + mid.x, origin.y + mid.y) {
        drawMid(sky.mid, g, 0 until SkyParams.Quiet.midStars, 1f)
        drawMid(sky.mid, g, SkyParams.Quiet.midStars until sky.mid.size, sky.balance)
    }
    translate(origin.x, origin.y) {
        drawHorizon(g, SkyMotion.lerp(SkyParams.Quiet.horizon, SkyParams.Balanced.horizon, sky.balance))
        drawHills(g, SkyMotion.lerp(SkyParams.Quiet.hills, SkyParams.Balanced.hills, sky.balance))
    }
    val near = sky.nearOffset(g)
    translate(origin.x + near.x, origin.y + near.y) { drawNear(sky, g) }
    translate(-p.x, -p.y) { drawVeil(g) }
}

// ---- drawing -------------------------------------------------------------------------------------------------------

/** The far layer as seen from [at], a point of the sky (where a sliding screen sits). */
private fun DrawScope.drawFar(state: NightSkyState, at: Offset) {
    val g = state.geometry ?: return
    val o = state.farOffset(g)
    drawFarImages(state, IntOffset((o.x - g.bleedX - at.x).roundToInt(), (o.y - g.bleedTop - at.y).roundToInt()))
}

/** The far layer's pictures at [dstOffset]: both strengths, the Balanced one fading in over the Quiet one. */
private fun DrawScope.drawFarImages(state: NightSkyState, dstOffset: IntOffset) {
    val g = state.geometry ?: return
    val quiet = state.farQuiet
    val balanced = state.farBalanced
    val b = state.balance
    val dst = IntSize(g.layerW, g.layerH)
    fun draw(image: ImageBitmap, alpha: Float) =
        drawImage(image, IntOffset.Zero, IntSize(image.width, image.height), dstOffset, dst, alpha = alpha)
    when {
        quiet != null && balanced != null -> {
            draw(quiet, 1f)
            if (b > 0f) draw(balanced, b)
        }
        balanced != null -> draw(balanced, 1f)
        quiet != null -> draw(quiet, 1f)
    }
}

/** Draws the far layer into a new bitmap (gradient, plum nebula, a milky band of dust, dim stars). Any thread. */
internal fun drawFarBitmap(g: SkyGeometry, params: SkyParams): ImageBitmap {
    val w = (g.layerW * g.farScale).roundToInt().coerceAtLeast(1)
    val h = (g.layerH * g.farScale).roundToInt().coerceAtLeast(1)
    val image = ImageBitmap(w, h)
    CanvasDrawScope().draw(Density(g.density * g.farScale), LayoutDirection.Ltr, Canvas(image), Size(w.toFloat(), h.toFloat())) {
        drawRect(Brush.verticalGradient(0f to Color(0xFF151230), 0.55f to NixUraPalette.Navy, 1f to Color(0xFF241B42)))
        val field = SkyField.far(params, size.width, size.height)
        for (blob in field.blobs) {
            val color = Color(0xFF000000.toInt() or blob.rgb)
            val center = Offset(blob.x * size.width, blob.y * size.height)
            drawRect(Brush.radialGradient(listOf(color.copy(alpha = 0.55f * params.nebula), color.copy(alpha = 0f)), center, blob.radius * size.width))
        }
        val dustSide = 0.8.dp.toPx()
        for (d in field.dust) drawRect(Color(0xFFE8DCF0).copy(alpha = d.alpha), Offset(d.x, d.y), Size(dustSide, dustSide))
        for (s in field.stars) drawCircle(Color(0xFFECE6F5).copy(alpha = s.alpha), s.radiusDp.dp.toPx(), Offset(s.x, s.y))
    }
    return image
}

/**
 * The far layer as frosted glass sees it, small and soft (any thread): the gradient, the nebula a touch richer (the
 * mock's saturate(1.25)) and the milky band as a haze. No single stars: frost melts dim points away.
 */
internal fun drawFrostFar(g: SkyGeometry, params: SkyParams): ImageBitmap = frostCanvas(g) {
    drawRect(Brush.verticalGradient(0f to Color(0xFF151230), 0.55f to NixUraPalette.Navy, 1f to Color(0xFF241B42)))
    val field = SkyField.far(params, size.width, size.height)
    for (blob in field.blobs) {
        val color = Color(0xFF000000.toInt() or blob.rgb)
        val center = Offset(blob.x * size.width, blob.y * size.height)
        drawRect(Brush.radialGradient(listOf(color.copy(alpha = 0.7f * params.nebula), color.copy(alpha = 0f)), center, blob.radius * size.width * 1.1f))
    }
    val haze = 4.dp.toPx()
    for (d in field.dust) drawCircle(Color(0xFFE8DCF0).copy(alpha = d.alpha * 0.35f), haze, Offset(d.x, d.y))
}

/**
 * The middle and near stars [mid] / [near] as frosted glass sees them (any thread): each a small soft light with a
 * brighter heart, as a bright point looks through real frosted glass. One copy of the layer; it is drawn twice to wrap.
 */
internal fun drawFrostStars(g: SkyGeometry, stars: List<MidStar>, mid: IntRange, nearStars: List<NearStar>, near: IntRange): ImageBitmap =
    frostCanvas(g) {
        fun light(color: Color, alpha: Float, center: Offset, radius: Float) = drawCircle(
            Brush.radialGradient(0f to color.copy(alpha = alpha), 0.3f to color.copy(alpha = alpha * 0.45f), 1f to color.copy(alpha = 0f), center = center, radius = radius),
            radius,
            center,
        )
        for (i in mid) {
            val s = stars[i]
            light(if (s.warm) MidWarm else MidCool, s.alpha * 0.42f, Offset(s.x * size.width, s.y * size.height), (5f + s.radiusDp * 2f).dp.toPx())
        }
        for (i in near) {
            val s = nearStars[i]
            val center = Offset(s.x * size.width, s.y * size.height)
            light(Blush, 0.22f, center, 20.dp.toPx())
            light(NearGlow, 0.5f, center, 11.dp.toPx())
        }
    }

/** A frosted picture: the sky layer's size at [SkyGeometry.frostScale], drawn with dp sizes that match the screen. */
private fun frostCanvas(g: SkyGeometry, block: DrawScope.() -> Unit): ImageBitmap {
    val w = (g.layerW * g.frostScale).roundToInt().coerceAtLeast(1)
    val h = (g.layerH * g.frostScale).roundToInt().coerceAtLeast(1)
    val image = ImageBitmap(w, h)
    CanvasDrawScope().draw(Density(g.density * g.frostScale), LayoutDirection.Ltr, Canvas(image), Size(w.toFloat(), h.toFloat()), block)
    return image
}

private val MidCool = Color(0xFFF5F0FF)
private val MidWarm = Color(0xFFFFD6BE)
private val Blush = NixUraPalette.Blush

/** The middle stars [range], twice (one copy under the other, for wrapping), at [alpha]. Layer coordinates. */
private fun DrawScope.drawMid(stars: List<MidStar>, g: SkyGeometry, range: IntRange, alpha: Float) {
    if (alpha <= 0f) return
    val h = g.layerH.toFloat()
    for (copy in 0..1) for (i in range) {
        val s = stars[i]
        val center = Offset(s.x * g.layerW, s.y * h + copy * h)
        val r = g.px(s.radiusDp)
        if (s.glow) {
            drawCircle(Brush.radialGradient(listOf(Blush.copy(alpha = s.alpha * 0.3f * alpha), Blush.copy(alpha = 0f)), center, r * 5f), r * 5f, center)
        }
        drawCircle((if (s.warm) MidWarm else MidCool).copy(alpha = s.alpha * alpha), r, center)
    }
}

private val NearGlow = Color(0xFFFFECE2)

/** The near stars, each at its twinkle light; the Balanced extras fade with the strength. Layer coordinates. */
private fun DrawScope.drawNear(state: NightSkyState, g: SkyGeometry) {
    val h = g.layerH.toFloat()
    val quietCount = SkyParams.Quiet.nearStars
    for (copy in 0..1) state.near.forEachIndexed { i, s ->
        val strength = if (i < quietCount) 1f else state.balance
        if (strength <= 0f) return@forEachIndexed
        val light = (if (state.still) SkyMotion.STILL_TWINKLE else SkyMotion.twinkle(s, state.timeMillis)) * strength
        val center = Offset(s.x * g.layerW, s.y * h + copy * h)
        val core = g.px(s.sizeDp / 2f)
        val inner = core + g.px(7f)
        val outer = core + g.px(17f)
        drawCircle(Brush.radialGradient(listOf(Blush.copy(alpha = 0.25f * light), Blush.copy(alpha = 0f)), center, outer), outer, center)
        drawCircle(Brush.radialGradient(listOf(NearGlow.copy(alpha = 0.75f * light), NearGlow.copy(alpha = 0f)), center, inner), inner, center)
        drawCircle(Color.White.copy(alpha = light), core, center)
    }
}

/** The dawn glow along the bottom edge (mock: an ellipse 120% wide, 90% high, from orange through rose to nothing). */
private fun DrawScope.drawHorizon(g: SkyGeometry, alpha: Float = 1f) {
    if (alpha <= 0f) return
    val boxH = g.px(260f)
    val bottom = (g.bleedTop + g.screen.height).toFloat() + g.px(30f)
    val w = g.layerW.toFloat()
    val ry = boxH * 0.9f
    val rx = w * 1.2f
    val center = Offset(w / 2f, bottom)
    scale(rx / ry, 1f, pivot = center) {
        drawRect(
            Brush.radialGradient(
                0f to NixUraPalette.Orange.copy(alpha = 0.5f * alpha),
                0.35f to NixUraPalette.Rose.copy(alpha = 0.35f * alpha),
                0.7f to NixUraPalette.Purple.copy(alpha = 0f),
                center = center,
                radius = ry,
            ),
            topLeft = Offset(center.x - ry, bottom - boxH),
            size = Size(ry * 2f, boxH),
        )
    }
}

/** Two faint hill silhouettes in the dawn glow (mock path, 340 × 120, stretched to 175 dp at the bottom). */
private fun DrawScope.drawHills(g: SkyGeometry, alpha: Float = 1f) {
    if (alpha <= 0f) return
    val bottom = (g.bleedTop + g.screen.height).toFloat() + g.px(30f)
    val h = g.px(175f)
    val sx = g.layerW / 340f
    val sy = h / 120f
    fun path(points: List<Pair<Float, Float>>) = Path().apply {
        points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * sx, bottom - h + y * sy) else lineTo(x * sx, bottom - h + y * sy) }
        lineTo(340f * sx, bottom)
        lineTo(0f, bottom)
        close()
    }
    drawPath(path(BackHills), Color(0xFF2A1F4A), alpha = 0.7f * alpha)
    drawPath(path(FrontHills), Color(0xFF191533), alpha = 0.95f * alpha)
}

private val BackHills = listOf(0f to 70f, 40f to 52f, 78f to 66f, 120f to 38f, 160f to 60f, 205f to 44f, 250f to 64f, 292f to 48f, 340f to 62f)
private val FrontHills = listOf(0f to 92f, 55f to 74f, 100f to 88f, 150f to 70f, 210f to 90f, 262f to 76f, 340f to 88f)

private val MeteorHead = Color(0xFFFFF0E8)

/** The meteor of the moment, if any: a bright head with a tail that grows behind it. Screen coordinates. */
private fun DrawScope.drawMeteor(state: NightSkyState, g: SkyGeometry) {
    val path = state.meteor ?: return
    val f = Meteors.frame(path, state.meteorProgress)
    if (f.alpha <= 0f) return
    val dx = path.endX - path.startX
    val dy = path.endY - path.startY
    val len = kotlin.math.hypot(dx, dy)
    val tail = g.px(Meteors.TAIL_DP) * f.tailScale
    val head = Offset(f.headX, f.headY)
    val end = Offset(f.headX - dx / len * tail, f.headY - dy / len * tail)
    drawLine(
        Brush.linearGradient(listOf(MeteorHead.copy(alpha = 0f), MeteorHead.copy(alpha = 0.95f * f.alpha)), end, head),
        end, head, strokeWidth = g.px(1.5f), cap = StrokeCap.Round,
    )
    drawCircle(MeteorHead.copy(alpha = f.alpha), g.px(1.2f), head)
}

/** Navy at the top, fading out by 120 dp, so the status bar and screen titles read on any sky. Screen coordinates. */
private fun DrawScope.drawVeil(g: SkyGeometry) {
    val h = g.px(120f)
    drawRect(Brush.verticalGradient(listOf(NixUraPalette.Navy.copy(alpha = 0.85f), NixUraPalette.Navy.copy(alpha = 0f)), 0f, h), size = Size(g.screen.width.toFloat(), h))
}
