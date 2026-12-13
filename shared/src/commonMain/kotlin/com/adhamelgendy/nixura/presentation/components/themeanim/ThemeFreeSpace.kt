package com.adhamelgendy.nixura.presentation.components.themeanim

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

/**
 * Where the page's own content ends, so a scene can stand in the empty space under it (the workout man). Set by
 * [ThemeFreeSpaceMarker] and read by scenes only while drawing, so a moving form never recomposes them.
 */
@Stable
class ThemeFreeSpace {
    /** Root y in px of the end of the page's content; -1 until the marker is placed. */
    internal val top = mutableFloatStateOf(-1f)
}

/** Provided by [HabitThemeBackdrop] to its content; null outside it. */
internal val LocalThemeFreeSpace = staticCompositionLocalOf<ThemeFreeSpace?> { null }

/** Place right after the page's last control: the space below it is where a scene may stand. */
@Composable
fun ThemeFreeSpaceMarker() {
    val freeSpace = LocalThemeFreeSpace.current ?: return
    Spacer(Modifier.onGloballyPositioned { freeSpace.top.floatValue = it.positionInRoot().y })
}
