package com.adhamelgendy.nixura.notifications

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.annotation.IdRes
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.adhamelgendy.nixura.R
import com.adhamelgendy.nixura.domain.notification.TodayDetail
import com.adhamelgendy.nixura.domain.notification.TodayRing
import com.adhamelgendy.nixura.domain.notification.TodaySummary
import com.adhamelgendy.nixura.domain.recognition.HabitTopic
import com.adhamelgendy.nixura.domain.theme.HabitTheme
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.icon
import com.adhamelgendy.nixura.widgets.WidgetCardPainter
import kotlin.math.roundToInt

/**
 * The "Today" rings (owner decision 2026-12-03, option C): the middle of a `DecoratedCustomViewStyle` notification,
 * so the system keeps drawing the header and the buttons in the phone's own style.
 *
 * Collapsed: the title, "Next 8:40 PM" on the end side, and a small ring per habit with its glyph (or first
 * letter). Expanded: up to two rows of four rings (count inside, name under), then the next reminder, the event
 * and the streak on quiet lines.
 * A notification cannot scroll sideways, so a ninth habit and beyond become one "+N" ring.
 */
internal object TodayRemoteViews {
    private const val PER_ROW = 4
    private const val GLYPH_DP = 11

    /** Rings count in degrees, so any value above zero shows at least a short arc (DESIGN.md: 14°). */
    private const val FULL = 360
    private const val MIN_ARC = 14
    private val glyphs = LruCache<Triple<NixIcon, Int, Int>, Bitmap>(16)

    fun collapsed(context: Context, summary: TodaySummary, digits: (String) -> String): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_today_collapsed).apply {
            setTextViewText(R.id.today_title, digits(summary.title))
            setTextViewText(R.id.today_next, summary.nextShort?.let(digits).orEmpty())
            setViewVisibility(R.id.today_next, visibleIf(summary.nextShort != null))
            removeAllViews(R.id.today_rings)
            summary.rings.forEach { addView(R.id.today_rings, smallRing(context, it, digits)) }
            if (summary.moreRings > 0) addView(R.id.today_rings, smallMore(context, digits("+${summary.moreRings}")))
            setViewVisibility(R.id.today_rings, visibleIf(summary.rings.isNotEmpty()))
        }

    fun expanded(context: Context, summary: TodaySummary, digits: (String) -> String): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_today_expanded).apply {
            setTextViewText(R.id.today_title, digits(summary.title))
            val cells = summary.rings.map { bigRing(context, it, digits) } +
                listOfNotNull(summary.moreRings.takeIf { it > 0 }?.let { bigMore(context, digits("+$it"), summary.moreLabel) })
            val rows = cells.chunked(PER_ROW)
            removeAllViews(R.id.today_row1)
            removeAllViews(R.id.today_row2)
            rows.getOrNull(0)?.forEach { addView(R.id.today_row1, it) }
            rows.getOrNull(1)?.let { second ->
                second.forEach { addView(R.id.today_row2, it) }
                repeat(PER_ROW - second.size) { addView(R.id.today_row2, filler(context)) } // keeps the four columns
            }
            setViewVisibility(R.id.today_row1, visibleIf(rows.isNotEmpty()))
            setViewVisibility(R.id.today_row2, visibleIf(rows.size > 1))
            setViewVisibility(R.id.today_divider, visibleIf(rows.isNotEmpty() && summary.details.isNotEmpty()))
            detail(summary, TodayDetail.Kind.NEXT, R.id.today_next_row, R.id.today_next_text, digits)
            detail(summary, TodayDetail.Kind.EVENT, R.id.today_event_row, R.id.today_event_text, digits)
            detail(summary, TodayDetail.Kind.STREAK, R.id.today_streak_row, R.id.today_streak_text, digits)
        }

    private fun RemoteViews.detail(summary: TodaySummary, kind: TodayDetail.Kind, @IdRes row: Int, @IdRes text: Int, digits: (String) -> String) {
        val line = summary.details.firstOrNull { it.kind == kind }
        setViewVisibility(row, visibleIf(line != null))
        setTextViewText(text, line?.text?.let(digits).orEmpty())
    }

    private fun smallRing(context: Context, ring: TodayRing, digits: (String) -> String): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_today_ring_small).apply {
            showBar(ring)
            setContentDescription(R.id.ring_root, digits(ring.description))
            val glyph = glyphOf(ring)
            if (glyph != null) {
                setImageViewBitmap(R.id.ring_glyph, glyphBitmap(context, glyph, colorOf(ring.theme)))
                setViewVisibility(R.id.ring_glyph, View.VISIBLE)
            } else if (ring.initial != null) {
                setTextViewText(R.id.ring_initial, ring.initial) // owner decision 2026-12-04: a letter, not an empty ring
                setViewVisibility(R.id.ring_initial, View.VISIBLE)
            }
        }

    private fun smallMore(context: Context, plus: String): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_today_ring_small).apply {
            setViewVisibility(R.id.ring_other, View.VISIBLE)
            setProgressBar(R.id.ring_other, 1, 0, false)
            setTextViewText(R.id.ring_more, plus)
            setViewVisibility(R.id.ring_more, View.VISIBLE)
        }

    private fun bigRing(context: Context, ring: TodayRing, digits: (String) -> String): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_today_ring).apply {
            showBar(ring)
            setTextViewText(R.id.ring_count, if (ring.done) "✓" else digits("${ring.count}/${ring.target}"))
            setTextViewText(R.id.ring_label, ring.label)
            setContentDescription(R.id.ring_root, digits(ring.description))
        }

    private fun bigMore(context: Context, plus: String, label: String): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_today_ring).apply {
            setViewVisibility(R.id.ring_other, View.VISIBLE)
            setProgressBar(R.id.ring_other, 1, 0, false)
            setTextViewText(R.id.ring_count, plus)
            setTextViewText(R.id.ring_label, label)
        }

    private fun filler(context: Context): RemoteViews =
        RemoteViews(context.packageName, R.layout.notification_today_ring).apply {
            setViewVisibility(R.id.ring_root, View.INVISIBLE)
        }

    /** One drawable per colour: `RemoteViews` cannot tint a progress bar below Android 12. */
    private fun RemoteViews.showBar(ring: TodayRing) {
        val bar = when (ring.theme) {
            HabitTheme.WATER -> R.id.ring_water
            HabitTheme.PRAYER -> R.id.ring_prayer
            else -> R.id.ring_other
        }
        val target = ring.target.coerceAtLeast(1)
        val degrees = when {
            ring.done || ring.count >= target -> FULL
            ring.count <= 0 -> 0
            else -> (ring.count * FULL / target).coerceAtLeast(MIN_ARC)
        }
        setViewVisibility(bar, View.VISIBLE)
        setProgressBar(bar, FULL, degrees, false)
    }

    /** The card's glyph; an unrecognised habit shows its first letter instead (no leaf in notifications, 2026-11-22). */
    private fun glyphOf(ring: TodayRing): NixIcon? = when (ring.theme) {
        HabitTheme.WATER -> HabitTopic.WATER.icon()
        HabitTheme.PRAYER -> HabitTopic.PRAYER.icon()
        else -> ring.topic.takeUnless { it == HabitTopic.OTHER_BUILD || it == HabitTopic.OTHER_QUIT }?.icon()
    }

    @ColorRes
    private fun colorOf(theme: HabitTheme): Int = when (theme) {
        HabitTheme.WATER -> R.color.today_ring_water
        HabitTheme.PRAYER -> R.color.today_ring_prayer
        else -> R.color.today_ring_other
    }

    /** Painted in the ring's colour for the current shade; a dark/light switch repaints it at the next refresh. */
    private fun glyphBitmap(context: Context, icon: NixIcon, @ColorRes colorRes: Int): Bitmap {
        val density = context.resources.displayMetrics.density
        val sizePx = (GLYPH_DP * density).roundToInt()
        val argb = ContextCompat.getColor(context, colorRes)
        val key = Triple(icon, argb, sizePx)
        return glyphs.get(key) ?: WidgetCardPainter.icon(sizePx, density, icon, Color(argb), 2f).also { glyphs.put(key, it) }
    }

    private fun visibleIf(visible: Boolean): Int = if (visible) View.VISIBLE else View.GONE
}
