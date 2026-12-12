package com.adhamelgendy.nixura.presentation.components

import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType

/** Scrollable page used by the five bottom-navigation tabs. */
@Composable
fun TabScreen(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val underBar = LocalFloatingBarInset.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = {
            content()
            // Room to scroll the last card above the floating nav bar (and the phone's own bar under it).
            Spacer(Modifier.height(16.dp + underBar))
        },
    )
}

/**
 * How much of the bottom of a tab page the floating nav bar covers, with the phone's navigation bar under it. Tab pages
 * run to the bottom edge of the screen and scroll behind the bar; [TabScreen] ends with this much space.
 */
val LocalFloatingBarInset = compositionLocalOf<Dp> { 0.dp }

/** Page with a back button, used by detail, form, profile and settings routes. */
@Composable
fun SubScreen(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    /** Pinned under the scrolling content, in the thumb zone (e.g. the quit detail's craving and slip bar). */
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NixIconButton(NixIcon.Back, onBack, background = Nix.colors.surface.copy(alpha = 0.6f), bordered = false)
            Spacer(Modifier.width(14.dp))
            Text(title, style = NixType.Heading, color = Nix.colors.textPrimary, modifier = Modifier.weight(1f), maxLines = 1)
            actions()
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            content = {
                content()
                Spacer(Modifier.height(24.dp))
            },
        )
        bottomBar?.invoke()
    }
}
