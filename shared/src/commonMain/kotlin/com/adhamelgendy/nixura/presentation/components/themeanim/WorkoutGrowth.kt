package com.adhamelgendy.nixura.presentation.components.themeanim

import kotlin.math.abs

/**
 * The workout man gets bigger as the habit's streak grows: one size per streak week, four sizes in all (0 to
 * [MAX_LEVEL]). Worked out from the streak every time, never stored, so breaking the streak shrinks him back.
 * Each [Part] names the scene layers it widens (the shape layers only; the rig's nulls have their own `_pv` names, so
 * nothing is scaled twice) and how much it grows per level across the limb (y) and along it or across the torso (x).
 */
internal object WorkoutGrowth {

    const val MAX_LEVEL = 3
    private const val DAYS_PER_WEEK = 7

    /** [currentStreak] is in days for a daily habit and in weeks for a [weekly] one. */
    fun level(currentStreak: Int, weekly: Boolean): Int =
        (if (weekly) currentStreak else currentStreak / DAYS_PER_WEEK).coerceIn(0, MAX_LEVEL)

    /**
     * One axis of a grown layer's scale. Compottie 2.3.3 hands a dynamic scale over in percent (100 = normal size)
     * but reads the answer as a factor (1 = normal), so a source this big is percent and comes back divided by 100.
     * A source already in factors (a later Compottie) passes through as it is. Scale 0 (a hidden part) stays 0.
     */
    fun grownAxis(source: Float, factor: Float): Float =
        if (abs(source) > PERCENT_SOURCE_ABOVE) source * factor / PERCENT else source * factor

    private const val PERCENT = 100f
    /** No scene scales a layer past 5x, and none sits below 5% except hidden parts at 0. */
    private const val PERCENT_SOURCE_ABOVE = 5f

    enum class Part(val layers: List<String>, private val perLevelX: Float, private val perLevelY: Float) {
        /** Front view: wider chest and shoulders. */
        TORSO(listOf("nx_torso", "nx_torso_rim", "nx_torso_shadow"), 0.05f, 0f),
        /** Bench side view: a deeper chest. */
        SIDE_TORSO(listOf("nx_shirt", "nx_shirt_shadow"), 0f, 0.06f),
        DELTOID(listOf("nx_deltoid", "nx_deltoid_shadow"), 0.10f, 0.10f),
        BICEP(listOf("nx_bicep", "nx_bicep_shadow"), 0.03f, 0.15f),
        UPPER_ARM(listOf("nx_upperarm", "nx_upperarm_shadow"), 0f, 0.08f),
        FOREARM(listOf("nx_forearm", "nx_forearm_shadow"), 0f, 0.06f);

        fun scaleX(level: Int): Float = 1f + perLevelX * level.coerceIn(0, MAX_LEVEL)
        fun scaleY(level: Int): Float = 1f + perLevelY * level.coerceIn(0, MAX_LEVEL)
    }
}
