package com.adhamelgendy.nixura.presentation.guide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import org.koin.compose.viewmodel.koinViewModel

/** Ids of the form tips (stored: never rename one). */
object FormTip {
    const val QUIT = "form.quit"
    const val GOOD = "form.good"
    const val EVENT = "form.event"
}

/**
 * A one-time hint at the top of an add form: shown the first time that form is used to add something, then never
 * again (it counts as seen when the form closes). A warm edge on the start side marks it as a tip, not a field.
 */
@Composable
fun FirstTimeTip(id: String, text: String, show: Boolean = true) {
    val vm: GuideViewModel = koinViewModel()
    val progress by vm.progress.collectAsStateWithLifecycle()
    // Decided once, when the form opens: the tip must not vanish while the user is reading it.
    val loaded = progress ?: return
    val visible = remember(id) { show && id !in loaded.seenTips }
    if (!visible) return
    val latestVm by rememberUpdatedState(vm)
    DisposableEffect(id) { onDispose { latestVm.onTipSeen(id) } }
    val c = Nix.colors
    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surfaceRaised),
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(c.accentWarm))
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            NixIconView(NixIcon.Info, c.accentWarm, Modifier.padding(top = 2.dp), size = 16.dp)
            Spacer(Modifier.width(10.dp))
            Column { Text(text, style = NixType.Small, color = c.textSecondary) }
        }
    }
}
