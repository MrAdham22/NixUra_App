package com.adhamelgendy.nixura.presentation.platform

/**
 * Whether a live blur of what lies behind a surface works here (Android 12+ RenderEffect, iOS). Where it does not, the
 * floating nav bar shows only the frosted sky instead of a sharp copy of the page under a tint.
 */
expect val backdropBlurSupported: Boolean
