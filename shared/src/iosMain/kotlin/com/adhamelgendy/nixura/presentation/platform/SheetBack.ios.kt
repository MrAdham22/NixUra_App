package com.adhamelgendy.nixura.presentation.platform

import androidx.compose.runtime.Composable

/** iOS has no system Back button; the sheet's own Cancel goes back. */
@Composable
actual fun SheetBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
