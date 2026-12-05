package com.adhamelgendy.nixura.presentation.navigation

import com.adhamelgendy.nixura.presentation.components.sky.SkyStrength

/**
 * How much night sky a route shows (owner decision 2026-12-04): Balanced on Home and the other tab pages around it,
 * Quiet on every text-heavy screen (Coach chat, Settings, forms, details, account and support screens).
 */
fun Route.skyStrength(): SkyStrength = if (MainTabs.isPagerTab(this)) SkyStrength.BALANCED else SkyStrength.QUIET
