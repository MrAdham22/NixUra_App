package com.adhamelgendy.nixura.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import kotlinx.coroutines.launch

/**
 * A column whose items the user reorders by long-pressing one and dragging it (Quit and Build tabs).
 *
 * The item calls `startDrag` from its own long-press, so a tap still opens it and the finger that is already down
 * carries the drag. Moves are read in the Initial pass and consumed, so the page does not scroll under the finger.
 *
 * Motion (2026-12-12): the card lifts (scale + shadow, spring), stays exactly under the finger, and the neighbours
 * slide out of its way instead of jumping; on release it springs into its slot. Near the top or bottom of the visible
 * page ([LocalScrollViewport], set by [TabScreen]) the page scrolls with it, faster the closer the finger is to the
 * edge. "Remove animations" turns the slides off; the lift stays a plain state change.
 *
 * [onReorder] gets the new order once, on release, and only if it changed. Screen readers get "Move up" and
 * "Move down" actions instead of the gesture.
 */
@Composable
fun <T> ReorderableColumn(
    items: List<T>,
    keyOf: (T) -> Any,
    onReorder: (List<T>) -> Unit,
    modifier: Modifier = Modifier,
    spacing: Dp = 14.dp,
    content: @Composable (item: T, index: Int, startDrag: () -> Unit, dragging: Boolean) -> Unit,
) {
    val s = LocalStrings.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val viewport = LocalScrollViewport.current
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val edgePx = with(density) { EDGE_ZONE.toPx() }
    val maxSpeedPx = with(density) { MAX_SCROLL_PER_FRAME.toPx() }

    // The dragged order (keys) while dragging, and after release until the saved order comes back from the database.
    var order by remember { mutableStateOf<List<Any>?>(null) }
    var dragKey by remember { mutableStateOf<Any?>(null) }
    // Finger in the column's own coordinates, and where on the card it grabbed (set by the first move event).
    var fingerY by remember { mutableFloatStateOf(0f) }
    var grabY by remember { mutableStateOf<Float?>(null) }
    var columnTopInRoot by remember { mutableFloatStateOf(0f) }
    val tops = remember { mutableStateMapOf<Any, Float>() }
    val heights = remember { mutableStateMapOf<Any, Int>() }
    // Per card: the slide that eases it from its old slot to the new one; and the lift (0 resting, 1 held).
    val slides = remember { mutableMapOf<Any, Animatable<Float, *>>() }
    val lifts = remember { mutableMapOf<Any, Animatable<Float, *>>() }
    // The card just released: its offset springs from where the finger left it to 0.
    var settleKey by remember { mutableStateOf<Any?>(null) }
    val settle = remember { Animatable(0f) }

    val keys = items.map(keyOf)
    if (dragKey == null && order != null && (order == keys || order!!.toSet() != keys.toSet())) order = null
    val shown = order?.let { o -> items.sortedBy { o.indexOf(keyOf(it)) } } ?: items
    val latestShown by rememberUpdatedState(shown)
    val latestOnReorder by rememberUpdatedState(onReorder)

    fun commit(newOrder: List<Any>) {
        if (newOrder != keys) {
            order = newOrder
            latestOnReorder(items.sortedBy { newOrder.indexOf(keyOf(it)) })
        }
    }

    val latestCommit by rememberUpdatedState<(List<Any>) -> Unit>({ commit(it) })

    fun move(k: Any, by: Int) {
        val o = shown.map(keyOf).toMutableList()
        val from = o.indexOf(k)
        val to = from + by
        if (from < 0 || to !in o.indices) return
        o.add(to, o.removeAt(from))
        commit(o)
    }

    /** How far the held card is drawn from its slot: it follows the finger, wherever its slot now is. */
    fun dragOffset(k: Any): Float {
        val grab = grabY ?: return 0f
        return fingerY - grab - (tops[k] ?: 0f)
    }

    /** Moves the held card one slot when its middle passes a neighbour's middle. */
    fun swapIfPast(k: Any) {
        val grab = grabY ?: return
        val o = latestShown.map(keyOf).toMutableList()
        val i = o.indexOf(k)
        if (i < 0) return
        val middle = fingerY - grab + (heights[k] ?: 0) / 2f
        fun middleOf(other: Any) = (tops[other] ?: 0f) + (heights[other] ?: 0) / 2f
        when {
            i < o.lastIndex && middle > middleOf(o[i + 1]) -> o.add(i + 1, o.removeAt(i))
            i > 0 && middle < middleOf(o[i - 1]) -> o.add(i - 1, o.removeAt(i))
            else -> return
        }
        order = o
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun release() {
        val k = dragKey ?: return
        val from = dragOffset(k)
        dragKey = null
        grabY = null
        settleKey = k
        scope.launch {
            settle.snapTo(from)
            if (reducedMotion) settle.snapTo(0f) else settle.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = 500f))
            if (settleKey == k) settleKey = null
        }
        lifts[k]?.let { lift -> scope.launch { lift.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) } }
        val o = order
        if (o != null) latestCommit(o) else order = null
    }

    // Edge scrolling, once per frame while a card is held.
    LaunchedEffect(dragKey, viewport) {
        val k = dragKey ?: return@LaunchedEffect
        val vp = viewport ?: return@LaunchedEffect
        while (true) {
            withFrameNanos { }
            if (grabY == null) continue
            val fingerInRoot = columnTopInRoot + fingerY
            val speed = when {
                fingerInRoot < vp.topInRoot + edgePx -> -maxSpeedPx * ((vp.topInRoot + edgePx - fingerInRoot) / edgePx).coerceIn(0f, 1f)
                fingerInRoot > vp.bottomInRoot - edgePx -> maxSpeedPx * ((fingerInRoot - (vp.bottomInRoot - edgePx)) / edgePx).coerceIn(0f, 1f)
                else -> 0f
            }
            if (speed == 0f) continue
            val moved = vp.scroll.dispatchRawDelta(speed)
            if (moved != 0f) {
                // The page moved under a still finger, so the finger is now further along the list.
                fingerY += moved
                swapIfPast(k)
            }
        }
    }

    Column(
        modifier
            .onGloballyPositioned { columnTopInRoot = it.positionInRoot().y }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val k = dragKey ?: continue
                        val change = event.changes.firstOrNull() ?: continue
                        if (!change.pressed) {
                            release()
                            continue
                        }
                        fingerY = change.position.y
                        if (grabY == null) grabY = fingerY - (tops[k] ?: 0f)
                        change.consume()
                        swapIfPast(k)
                    }
                }
            },
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        shown.forEachIndexed { index, item ->
            val k = keyOf(item)
            key(k) {
                val dragging = k == dragKey
                val slide = slides.getOrPut(k) { Animatable(0f) }
                val lift = lifts.getOrPut(k) { Animatable(0f) }
                Box(
                    Modifier
                        .onGloballyPositioned { coords ->
                            heights[k] = coords.size.height
                            val newTop = coords.positionInParent().y
                            val oldTop = tops[k]
                            tops[k] = newTop
                            // A neighbour that changed slot starts from where it was drawn and glides to its new place.
                            if (oldTop != null && oldTop != newTop && k != dragKey && k != settleKey && !reducedMotion) {
                                scope.launch {
                                    slide.snapTo(slide.value + oldTop - newTop)
                                    slide.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 420f))
                                }
                            }
                        }
                        .zIndex(if (dragging || k == settleKey) 1f else 0f)
                        .graphicsLayer {
                            translationY = when {
                                dragging -> dragOffset(k)
                                k == settleKey -> settle.value
                                else -> slide.value
                            }
                            val l = lift.value
                            scaleX = 1f + 0.035f * l
                            scaleY = 1f + 0.035f * l
                            shadowElevation = 18.dp.toPx() * l
                        }
                        .semantics {
                            customActions = listOfNotNull(
                                if (index > 0) CustomAccessibilityAction(s.moveUp) { move(k, -1); true } else null,
                                if (index < shown.lastIndex) CustomAccessibilityAction(s.moveDown) { move(k, +1); true } else null,
                            )
                        },
                ) {
                    content(item, index, {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        order = shown.map(keyOf)
                        grabY = null
                        settleKey = null
                        dragKey = k
                        scope.launch {
                            if (reducedMotion) lift.snapTo(1f) else lift.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
                        }
                    }, dragging)
                }
            }
        }
    }
}

/** How close to the top or bottom of the visible page the finger must be for the page to scroll. */
private val EDGE_ZONE = 96.dp

/** Scroll speed at the very edge (per frame, ~1100 dp/s at 60 Hz); it ramps up from 0 across [EDGE_ZONE]. */
private val MAX_SCROLL_PER_FRAME = 18.dp
