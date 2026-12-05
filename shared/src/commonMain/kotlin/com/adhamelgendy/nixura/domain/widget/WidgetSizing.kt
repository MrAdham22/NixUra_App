package com.adhamelgendy.nixura.domain.widget

/**
 * The size a home-screen widget really has right now, from the four sizes Android reports.
 *
 * Android gives a widget a min and a max width and height. Upright (portrait) the widget is
 * min width x max height; sideways (landscape) it is max width x min height. Planning with
 * min width x min height (the old way) used the *landscape* height in portrait: on Pixel-style
 * launchers that is far shorter than what is on screen, so the prayer widget dropped its prayer
 * arches although there was room. The painted background already used the portrait size; layout
 * and background now use the same size from here.
 */
object WidgetSizing {
    const val FALLBACK_WIDTH_DP = 160
    const val FALLBACK_HEIGHT_DP = 120

    /** (width, height) in dp. A missing value (0 or less) falls back to its partner, then to a default. */
    fun currentSizeDp(minWidth: Int, minHeight: Int, maxWidth: Int, maxHeight: Int, landscape: Boolean): Pair<Int, Int> {
        val minW = minWidth.positiveOr(maxWidth.positiveOr(FALLBACK_WIDTH_DP))
        val maxW = maxWidth.positiveOr(minW)
        val minH = minHeight.positiveOr(maxHeight.positiveOr(FALLBACK_HEIGHT_DP))
        val maxH = maxHeight.positiveOr(minH)
        return if (landscape) maxW to minH else minW to maxH
    }

    private fun Int.positiveOr(fallback: Int): Int = if (this > 0) this else fallback
}
