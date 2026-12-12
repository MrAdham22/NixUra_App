package com.adhamelgendy.nixura.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.adhamelgendy.nixura.presentation.strings.LocalStrings

/**
 * A column whose items the user reorders by long-pressing one and dragging it (Quit and Build tabs).
 *
 * The item calls `startDrag` from its own long-press, so a tap still opens it and the finger that is already down
 * carries the drag. Moves are read in the Initial pass and consumed, so the screen does not scroll while dragging.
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
    val spacingPx = with(LocalDensity.current) { spacing.toPx() }
    // The dragged order (keys) while dragging, and after release until the saved order comes back from the database.
    var order by remember { mutableStateOf<List<Any>?>(null) }
    var dragKey by remember { mutableStateOf<Any?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<Any, Int>() }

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

    // The pointer loop below starts once, so it reaches the current list through these.
    val latestCommit by rememberUpdatedState<(List<Any>) -> Unit>({ commit(it) })

    fun move(k: Any, by: Int) {
        val o = shown.map(keyOf).toMutableList()
        val from = o.indexOf(k)
        val to = from + by
        if (from < 0 || to !in o.indices) return
        o.add(to, o.removeAt(from))
        commit(o)
    }

    Column(
        modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val k = dragKey ?: continue
                    val change = event.changes.firstOrNull() ?: continue
                    if (!change.pressed) {
                        val o = order
                        dragKey = null
                        offset = 0f
                        if (o != null) latestCommit(o) else order = null
                        continue
                    }
                    offset += change.position.y - change.previousPosition.y
                    change.consume()
                    // Swap with a neighbour once the card is past half of it.
                    val o = latestShown.map(keyOf).toMutableList()
                    val i = o.indexOf(k)
                    if (offset > 0 && i < o.lastIndex) {
                        val step = (heights[o[i + 1]] ?: 0) + spacingPx
                        if (offset > step / 2) { o.add(i + 1, o.removeAt(i)); offset -= step; order = o }
                    } else if (offset < 0 && i > 0) {
                        val step = (heights[o[i - 1]] ?: 0) + spacingPx
                        if (-offset > step / 2) { o.add(i - 1, o.removeAt(i)); offset += step; order = o }
                    }
                }
            }
        },
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        shown.forEachIndexed { index, item ->
            val k = keyOf(item)
            key(k) {
                val dragging = k == dragKey
                Box(
                    Modifier
                        .onSizeChanged { heights[k] = it.height }
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer {
                            if (dragging) {
                                translationY = offset
                                scaleX = 1.03f
                                scaleY = 1.03f
                                shadowElevation = 16.dp.toPx()
                            }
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
                        offset = 0f
                        dragKey = k
                    }, dragging)
                }
            }
        }
    }
}
