package com.adhamelgendy.nixura.presentation.platform

import androidx.compose.runtime.Composable

/** While [enabled], the system Back inside a sheet calls [onBack] instead of closing the sheet. No-op where there is no Back. */
@Composable
expect fun SheetBackHandler(enabled: Boolean, onBack: () -> Unit)
