package com.adhamelgendy.nixura.presentation.components

import androidx.compose.material3.ModalBottomSheetProperties
import com.adhamelgendy.nixura.presentation.platform.SheetBackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.adhamelgendy.nixura.presentation.theme.Nix

/** The app's bottom sheet: rounded, themed, scrolls when the content is tall, swipe down or tap outside to close. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NixSheet(
    onDismiss: () -> Unit,
    /** The content draws its own handle, padding and system-bar space, so it can fill the sheet to its edges. */
    edgeToEdge: Boolean = false,
    /** When set, Back calls this instead of closing the sheet (a step inside the sheet goes back to the one before). */
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Nix.colors
    // The night sky goes Quiet while a sheet is open (owner decision 2026-12-04).
    val sky = com.adhamelgendy.nixura.presentation.components.sky.LocalNightSky.current
    androidx.compose.runtime.DisposableEffect(sky) {
        sky?.holdQuiet()
        onDispose { sky?.releaseQuiet() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = if (edgeToEdge) null else ({ BottomSheetDefaults.DragHandle(color = c.textMuted.copy(alpha = 0.5f)) }),
        contentWindowInsets = { if (edgeToEdge) WindowInsets(0) else BottomSheetDefaults.windowInsets },
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = onBack == null),
    ) {
        SheetBackHandler(enabled = onBack != null) { onBack?.invoke() }
        Column(
            if (edgeToEdge) Modifier.fillMaxWidth().verticalScroll(rememberScrollState()) else Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 22.dp, end = 22.dp, bottom = 22.dp),
            content = content,
        )
    }
}
