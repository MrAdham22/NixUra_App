package com.adhamelgendy.nixura.presentation.platform

import android.os.Build

actual val backdropBlurSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
