package com.adhamelgendy.nixura.widgets

import com.adhamelgendy.nixura.domain.model.DigitStyle
import com.adhamelgendy.nixura.domain.locale.AppLocales
import com.adhamelgendy.nixura.presentation.locale.Digits
import com.adhamelgendy.nixura.presentation.platform.systemLanguageTag
import com.adhamelgendy.nixura.presentation.util.formatDateTimeShort
import com.adhamelgendy.nixura.presentation.appearance.cardInk
import com.adhamelgendy.nixura.presentation.appearance.relativeLuminance
import com.adhamelgendy.nixura.presentation.appearance.eventCardLook
import com.adhamelgendy.nixura.domain.coach.durationText
import com.adhamelgendy.nixura.presentation.util.forDisplay
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.adhamelgendy.nixura.R
import com.adhamelgendy.nixura.domain.time.DayCalculator
import com.adhamelgendy.nixura.domain.usecase.LoadWidgetStateUseCase
import com.adhamelgendy.nixura.domain.widget.WidgetSizing
import com.adhamelgendy.nixura.domain.widget.EventWidgetState
import com.adhamelgendy.nixura.domain.widget.GoodWidgetState
import com.adhamelgendy.nixura.domain.widget.QuitWidgetState
import com.adhamelgendy.nixura.domain.widget.WidgetAppearance
import com.adhamelgendy.nixura.domain.widget.WidgetClockSplit
import com.adhamelgendy.nixura.domain.widget.WidgetKind
import com.adhamelgendy.nixura.domain.widget.WidgetLayoutPlan
import com.adhamelgendy.nixura.domain.widget.WidgetLayoutPlanner
import com.adhamelgendy.nixura.domain.widget.WidgetVariant
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import com.adhamelgendy.nixura.domain.recognition.GoodHabitFillStyle
import com.adhamelgendy.nixura.domain.money.Currencies
import com.adhamelgendy.nixura.presentation.appearance.StreakColorMapper
import com.adhamelgendy.nixura.presentation.appearance.goodFillColors
import com.adhamelgendy.nixura.presentation.appearance.prefersLightContentOnCard
import com.adhamelgendy.nixura.presentation.theme.DarkNixColors
import com.adhamelgendy.nixura.presentation.theme.LightNixColors
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.MAX_PRAYER_BEADS
import com.adhamelgendy.nixura.presentation.components.drawPrayerArchBadge
import com.adhamelgendy.nixura.presentation.components.drawPrayerBead
import com.adhamelgendy.nixura.presentation.components.drawPrayerStar
import com.adhamelgendy.nixura.presentation.components.icon
import com.adhamelgendy.nixura.presentation.components.prayerCardColors
import com.adhamelgendy.nixura.presentation.components.prayerStarIconTint
import com.adhamelgendy.nixura.domain.recognition.PrayerHabitDetector
import androidx.compose.ui.graphics.Color
import com.adhamelgendy.nixura.presentation.strings.Strings
import com.adhamelgendy.nixura.presentation.strings.stringsFor
import com.adhamelgendy.nixura.presentation.util.formatDateTime
import com.adhamelgendy.nixura.presentation.util.formatElapsed
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToInt
import org.koin.mp.KoinPlatform
import kotlin.time.Duration.Companion.milliseconds

/** A finished widget view plus the instant at which it must be re-rendered (`null` = only on data change / midnight). */
internal class RenderedWidget(val views: RemoteViews, val nextChangeAtEpochMillis: Long?)

/**
 * Builds the RemoteViews for one widget instance so that it looks like the matching in-app card
 * (`BadHabitCard`, `GoodHabitCard`, `EventCard`): same colors, corner radius, glyph badge, counter blocks with unit
 * labels, progress bar, week strip and streak row. The quit card is centered and shows no category or stage row;
 * the events card shows no reminder count; the good-habit week strip and streak row are shown at every size.
 *
 * The running clock is a system-driven Chronometer, so it ticks with no process and no alarm. A re-render is only
 * needed at [RenderedWidget.nextChangeAtEpochMillis], at local midnight, or when the data changes.
 *
 * Size handling: [WidgetLayoutPlanner] decides the layout family and which optional rows fit; titles are never dropped.
 */
internal object WidgetRenderer {
    /** Must match android:letterSpacing of the Chronometer in the counter layouts (tools/gen_widget_layouts.py). */
    private const val CLOCK_LETTER_SPACING = 0.1f


    private class Env(
        val context: Context,
        val widgetId: Int,
        val s: Strings,
        val c: WidgetColors,
        val widthDp: Int,
        val heightDp: Int,
        val darkTheme: Boolean,
        val rtl: Boolean,
    )

    /** Digits of the text on the widgets (Settings → Digits). The same for every widget, so one value is enough. */
    @Volatile
    private var digitStyle: DigitStyle = DigitStyle.WESTERN

    /**
     * What each quick-log widget was last drawn from (state, appearance, size). The data observer passes
     * `skipUnchanged = true`, so a widget a tap has already redrawn is not painted a second time.
     */
    private val lastGoodInput = java.util.concurrent.ConcurrentHashMap<Int, Any>()

    /**
     * Small painted pieces (prayer stars, beads, arch badge) depend only on a few values, so they are painted once
     * and reused; the same Bitmap object is also sent once per RemoteViews instead of once per view.
     */
    private val pieces = android.util.LruCache<String, android.graphics.Bitmap>(32)

    private fun piece(key: String, w: Int, h: Int, density: Float, block: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) =
        pieces.get(key) ?: WidgetCardPainter.compose(w, h, density, block).also { pieces.put(key, it) }

    /** `null` = [skipUnchanged] and this quick-log widget would look exactly as already drawn. */
    suspend fun render(context: Context, widgetId: Int, kind: WidgetKind, skipUnchanged: Boolean = false): RenderedWidget? {
        val appearance = loadAppearance()
        val language = AppLocales.resolve(appearance.languageCode, systemLanguageTag())
        val s = stringsFor(language)
        digitStyle = appearance.digitStyle
        val c = WidgetTheme.of(appearance.darkTheme)
        val (w, h) = sizeDp(context, widgetId)
        val env = Env(context, widgetId, s, c, w, h, appearance.darkTheme, AppLocales.isRtl(language))
        return try {
            val loader = KoinPlatform.getKoin().get<LoadWidgetStateUseCase>()
            val target = WidgetPrefs.targetOf(context, widgetId)
            when (kind) {
                WidgetKind.QUIT_COUNTER -> quit(env, loader.quit(target))
                WidgetKind.GOOD_QUICK_LOG -> {
                    val st = loader.good(target)
                    val input = Triple(st, appearance, w to h)
                    if (skipUnchanged && lastGoodInput[widgetId] == input) return null
                    good(env, st).also { lastGoodInput[widgetId] = input }
                }
                WidgetKind.EVENT -> event(env, loader.event(target))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            lastGoodInput.remove(widgetId)
            message(env, s.widgetError, s.widgetTapToOpen, WidgetIntents.open(context, widgetId, WidgetIntents.TYPE_HOME))
        }
    }

    private suspend fun loadAppearance(): WidgetAppearance = try {
        KoinPlatform.getKoin().get<LoadWidgetStateUseCase>().appearance()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        WidgetAppearance()
    }

    /**
     * The widget's size right now: min width x max height upright, max width x min height sideways
     * ([WidgetSizing]). Using min x min here used the landscape height in portrait, which on Pixel-style
     * launchers is far shorter than what is on screen (the prayer widget lost its arches).
     */
    private fun sizeDp(context: Context, widgetId: Int): Pair<Int, Int> {
        val o = AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetId)
        return WidgetSizing.currentSizeDp(
            minWidth = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0),
            minHeight = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0),
            maxWidth = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0),
            maxHeight = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0),
            landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE,
        )
    }

    // ===================== quit counter (BadHabitCard) =====================

    private fun quit(env: Env, state: QuitWidgetState): RenderedWidget = when (state) {
        QuitWidgetState.NoHabits -> message(env, env.s.widgetNoQuitHabits, env.s.widgetTapToAdd, WidgetIntents.open(env.context, env.widgetId, WidgetIntents.TYPE_ADD_QUIT))
        QuitWidgetState.NotConfigured -> message(env, env.s.widgetTitleQuit, env.s.widgetTapToChoose, WidgetIntents.configure(env.context, env.widgetId))
        QuitWidgetState.HabitMissing -> message(env, env.s.widgetHabitRemoved, env.s.widgetTapToChooseAnother, WidgetIntents.configure(env.context, env.widgetId))
        is QuitWidgetState.Active -> quitCard(env, state)
    }

    private fun quitCard(env: Env, st: QuitWidgetState.Active): RenderedWidget {
        // A hidden name: the "Clear for" label takes its place, once.
        val title = st.name?.forDisplay() ?: env.s.clearFor
        val plan = WidgetLayoutPlanner.plan(WidgetKind.QUIT_COUNTER, env.widthDp, env.heightDp, st.clock.days, title)
        val layout = when (plan.variant) {
            WidgetVariant.FULL -> R.layout.widget_bad_full
            WidgetVariant.ROW -> R.layout.widget_bad_row
            WidgetVariant.SLIM -> R.layout.widget_bad_slim
        }
        val rv = views(env, layout)
        val elapsed = st.elapsedMillis.milliseconds
        // Same gradient and shade progression as the in-app card; text follows its middle color, as in BadHabitCard.
        val gradient = StreakColorMapper().cardGradient(elapsed, st.colorArgb)
        val lightText = gradient.middle.prefersLightContentOnCard()
        val primary = if (lightText) WidgetTheme.ON_DARK_CARD_PRIMARY else WidgetTheme.ON_LIGHT_CARD_PRIMARY
        val mutedBase = if (lightText) WidgetTheme.ON_DARK_CARD_MUTED else WidgetTheme.ON_LIGHT_CARD_MUTED
        val muted = WidgetTheme.withAlpha(mutedBase, if (lightText) WidgetTheme.MUTED_ON_DARK_ALPHA else WidgetTheme.MUTED_ON_LIGHT_ALPHA)

        val (bw, bh) = paintSizePx(env)
        rv.setImageViewBitmap(R.id.w_bg, WidgetCardPainter.gradient(bw, bh, dpPx(env, 26f), gradient))
        tint(rv, R.id.w_border, if (lightText) 0xFFFFFFFF.toInt() else 0xFF000000.toInt(), if (lightText) 36 else 26)
        rv.setViewPadding(R.id.w_content, px(env, plan.paddingDp), px(env, plan.paddingDp), px(env, plan.paddingDp), px(env, plan.paddingDp))

        badge(env, rv, plan, st.topic.icon(), primary)
        text(rv, R.id.w_name, title, primary)
        // The planner shrinks the name (after dropping the badge) so that no word is split across lines
        if (plan.titleSizeDp > 0) rv.setTextViewTextSize(R.id.w_name, TypedValue.COMPLEX_UNIT_DIP, plan.titleSizeDp.toFloat())
        if (plan.variant == WidgetVariant.ROW) rv.setInt(R.id.w_name, "setMaxLines", plan.titleMaxLines)
        if (plan.variant == WidgetVariant.FULL) {
            rv.setInt(R.id.w_name, "setMaxLines", plan.titleMaxLines)
            text(rv, R.id.w_eyebrow, env.s.clearFor.uppercase(), muted)
            show(rv, R.id.w_eyebrow, plan.showCounterEyebrow && st.name != null)
            // One extra row fits under the counter: money saved when there is a tracker, else the longest streak.
            // (Showing both cut the second one in half at the bottom of the widget.)
            val saved = st.moneySaved
            val cost = st.cost
            val showMoney = saved != null && cost != null && plan.showLongest
            if (showMoney) {
                // The full "· 213 cigarettes not smoked" was cut on 2x2 widgets; the amount alone always fits.
                text(rv, R.id.w_saved, env.s.moneySavedShort(Currencies.formatWhole(saved!!.savedMinor, saved.currency)), primary)
            }
            show(rv, R.id.w_saved, showMoney)
            val longestYet = st.elapsedMillis > 0 && st.elapsedMillis >= st.longestStreakMillis
            text(
                rv, R.id.w_longest,
                if (longestYet) env.s.longestYet else env.s.longestLabel(durationText(st.longestStreakMillis.milliseconds)),
                if (longestYet) primary else muted,
            )
            show(rv, R.id.w_longest, plan.showLongest && !showMoney)
        }
        counter(env, rv, plan, st.clock, countDown = false, valueColor = primary, labelColor = muted)
        rv.setOnClickPendingIntent(R.id.w_root, WidgetIntents.open(env.context, env.widgetId, WidgetIntents.TYPE_QUIT, st.habitId))
        return RenderedWidget(rv, st.nextChangeAtEpochMillis)
    }

    // ===================== good habit quick log (GoodHabitCard) =====================

    private fun good(env: Env, state: GoodWidgetState): RenderedWidget = when (state) {
        GoodWidgetState.NoHabits -> message(env, env.s.widgetNoGoodHabits, env.s.widgetTapToAdd, WidgetIntents.open(env.context, env.widgetId, WidgetIntents.TYPE_ADD_GOOD))
        GoodWidgetState.NotConfigured -> message(env, env.s.widgetTitleBuild, env.s.widgetTapToChoose, WidgetIntents.configure(env.context, env.widgetId))
        GoodWidgetState.HabitMissing -> message(env, env.s.widgetHabitRemoved, env.s.widgetTapToChooseAnother, WidgetIntents.configure(env.context, env.widgetId))
        is GoodWidgetState.Active -> goodCard(env, state)
    }

    private fun goodCard(env: Env, st: GoodWidgetState.Active): RenderedWidget {
        val c = env.c
        // A prayer habit is drawn like the in-app prayer card: night sky with the star tiling, mosque and moon, gold
        // frame, arch badge, star buttons and one arch per prayer (all painted by the card's own drawing code).
        val prayer = st.fillStyle == GoodHabitFillStyle.PRAYER
        val marks = if (prayer && !st.isWeekly && st.dailyTarget in 2..MAX_PRAYER_BEADS) st.dailyTarget else 0
        // The planner puts the habit name first: it drops the badge, then moves the buttons below the name, before the
        // name would be squeezed; on short wide widgets (about 4x2) it keeps the streak row.
        val plan = WidgetLayoutPlanner.plan(WidgetKind.GOOD_QUICK_LOG, env.widthDp, env.heightDp, title = st.name, prayerMarks = marks, prayer = prayer)
        val stacked = plan.controlsBelow
        val full = plan.variant == WidgetVariant.FULL
        val layout = when {
            prayer && stacked && full -> R.layout.widget_good_prayer_narrow
            stacked -> R.layout.widget_good_full_narrow // buttons under the name; rows the plan hides stay hidden
            prayer && full -> R.layout.widget_good_prayer
            full -> R.layout.widget_good_full
            plan.variant == WidgetVariant.ROW -> R.layout.widget_good_row
            else -> R.layout.widget_good_slim
        }
        val prayerLayout = layout == R.layout.widget_good_prayer || layout == R.layout.widget_good_prayer_narrow
        val hasBadge = layout != R.layout.widget_good_slim
        val hasProgress = layout != R.layout.widget_good_slim
        val hasWeek = layout != R.layout.widget_good_row && layout != R.layout.widget_good_slim // narrow is also used by SLIM when stacked; the plan then hides the strip
        val hasStreak = layout != R.layout.widget_good_slim
        val rv = views(env, layout)
        // Same fill as GoodHabitCard (goodFillColors): the card turns green, or fills with water, as today's count grows.
        val nix = if (env.darkTheme) DarkNixColors else LightNixColors
        val water = st.fillStyle == GoodHabitFillStyle.WATER
        val fill = goodFillColors(st.progress, water, nix)
        val pc = if (prayer) prayerCardColors(st.progress) else null
        val contentC = pc?.content ?: fill.content
        val backgroundC = pc?.background ?: fill.background
        val doneSquareC = pc?.doneSquare ?: fill.doneSquare
        val content = contentC.toArgb()
        val muted = (pc?.contentMuted ?: fill.contentMuted).toArgb()
        val cardTone = backgroundC.toArgb()
        val tone = if (st.progress > 0f) content else c.accent
        val solid = st.progress >= 0.99f
        val density = env.context.resources.displayMetrics.density
        val pad = px(env, plan.paddingDp)

        when {
            prayer -> {
                val (bw, bh) = paintSizePx(env)
                // The mosque stands in the room left under the rows (and the bottom padding) of a tall widget;
                // a short widget gets the big mosque of the Home row, as the scene decides by height.
                val freeDp = if (prayerLayout) bh / density - 2 * plan.paddingDp - plan.usedHeightDp + plan.paddingDp - 2f else Float.MAX_VALUE
                rv.setImageViewBitmap(R.id.w_bg, WidgetCardPainter.prayerCard(bw, bh, density, 22f, st.progress, freeDp))
                tint(rv, R.id.w_border, c.border, 0) // the gold frame is painted
            }
            water -> {
                val (bw, bh) = paintSizePx(env)
                rv.setImageViewBitmap(R.id.w_bg, WidgetCardPainter.liquid(bw, bh, dpPx(env, 22f), st.progress, nix.surface, fill.liquidSurface, fill.liquidDepth))
                tint(rv, R.id.w_border, c.border, c.borderAlpha)
            }
            else -> {
                tint(rv, R.id.w_bg, cardTone)
                tint(rv, R.id.w_border, c.border, c.borderAlpha)
            }
        }
        rv.setViewPadding(R.id.w_content, pad, pad, pad, pad)

        text(rv, R.id.w_name, st.name.forDisplay(), content)
        rv.setInt(R.id.w_name, "setMaxLines", plan.titleMaxLines)
        val progressColor = muted
        val progressText = if (st.isWeekly) env.s.weekProgress(st.count, st.target) else env.s.todayProgress(st.count, st.target)
        // As on the in-app card: no bold "0 day streak", an invitation instead.
        val streakText = when {
            st.currentStreakDays <= 0 -> if (st.isWeekly) env.s.streakStartWeek else env.s.streakStartToday
            st.isWeekly -> env.s.streakWeeks(st.currentStreakDays)
            else -> env.s.streakDays(st.currentStreakDays)
        }
        // The day streak is always visible: in its own row when the plan has room for it, otherwise merged into the
        // sub line under the name (the stacked layout shows its count on the button row, so there the sub line is the streak alone).
        val streakInRow = hasStreak && plan.showStreakRow
        // Beside the buttons there is room for one short line: with no streak yet that is the count alone
        // ("Start a streak today · 1 / 5 today" ended in "Start a ..." on a small prayer widget).
        val merged = if (st.currentStreakDays > 0) "$streakText · $progressText" else progressText
        text(rv, R.id.w_sub, if (streakInRow) progressText else if (stacked) streakText else merged, progressColor)
        if (stacked) {
            text(rv, R.id.w_count, "${st.count}/${st.target}", content)
            rv.setTextViewTextSize(R.id.w_count, TypedValue.COMPLEX_UNIT_DIP, if (full) 24f else 20f)
            show(rv, R.id.w_sub, !streakInRow) // the count is on the button row; the sub line only carries the streak when there is no streak row
        }
        if (hasBadge) {
            if (prayer) {
                show(rv, R.id.w_badge, plan.showBadge)
                val size = (44 * density).toInt()
                rv.setImageViewBitmap(R.id.w_badge_bg, piece("badge:$size:$solid", size, size, density) { drawPrayerArchBadge(solid) })
                show(rv, R.id.w_badge_icon, false)
            } else {
                badge(env, rv, plan, st.topic.icon(), tone)
            }
        }

        // buttons as on the card: a soft minus in the content color, and plus in the accent (content-colored once done,
        // with a tick when a once-a-day habit is done); the gold and outlined stars on a prayer card
        show(rv, R.id.w_minus, plan.showMinus)
        val plusIcon = if (st.done && (st.target == 1 || st.isWeekly)) R.drawable.ic_w_tick else R.drawable.ic_w_plus
        rv.setImageViewResource(R.id.w_plus_icon, plusIcon)
        if (prayer) {
            val size = (52 * density).toInt()
            rv.setImageViewBitmap(R.id.w_minus_bg, piece("star-:$size:$solid:${contentC.value}", size, size, density) { drawPrayerStar(true, solid, contentC) })
            tint(rv, R.id.w_minus_bd, c.border, 0)
            tint(rv, R.id.w_minus_icon, prayerStarIconTint(true, solid, contentC).toArgb())
            rv.setImageViewBitmap(R.id.w_plus_bg, piece("star+:$size:$solid:${contentC.value}", size, size, density) { drawPrayerStar(false, solid, contentC) })
            tint(rv, R.id.w_plus_icon, prayerStarIconTint(false, solid, contentC).toArgb())
        } else {
            tint(rv, R.id.w_minus_bg, content, 26)
            tint(rv, R.id.w_minus_bd, c.border, 0)
            tint(rv, R.id.w_minus_icon, content)
            tint(rv, R.id.w_plus_bg, if (st.done) content else c.accent)
            tint(rv, R.id.w_plus_icon, if (st.done) cardTone else c.onAccent)
        }
        rv.setContentDescription(R.id.w_plus, env.s.widgetAddOne)
        rv.setContentDescription(R.id.w_minus, env.s.widgetRemoveOne)
        rv.setOnClickPendingIntent(R.id.w_plus, WidgetIntents.adjust(env.context, env.widgetId, st.habitId, increment = true))
        rv.setOnClickPendingIntent(R.id.w_minus, WidgetIntents.adjust(env.context, env.widgetId, st.habitId, increment = false))

        if (hasProgress) {
            show(rv, R.id.w_prog, plan.showProgress && !prayer) // the prayer card has its arches instead
            tint(rv, R.id.w_prog_track, content, 26)
            tint(rv, R.id.w_prog_fill, if (st.progress > 0f) content else c.accent)
            rv.setInt(R.id.w_prog_fill, "setImageLevel", (st.progress * 10_000).toInt())
        }
        if (prayerLayout) {
            // one arch per prayer, gold with a tick once prayed; the five prayers' names under them
            val markIds = intArrayOf(R.id.w_mark0, R.id.w_mark1, R.id.w_mark2, R.id.w_mark3, R.id.w_mark4, R.id.w_mark5, R.id.w_mark6, R.id.w_mark7)
            val cellIds = intArrayOf(R.id.w_mark_cell0, R.id.w_mark_cell1, R.id.w_mark_cell2, R.id.w_mark_cell3, R.id.w_mark_cell4, R.id.w_mark_cell5, R.id.w_mark_cell6, R.id.w_mark_cell7)
            val nameIds = intArrayOf(R.id.w_mark_name0, R.id.w_mark_name1, R.id.w_mark_name2, R.id.w_mark_name3, R.id.w_mark_name4, R.id.w_mark_name5, R.id.w_mark_name6, R.id.w_mark_name7)
            val names = if (marks == PrayerHabitDetector.DAILY_PRAYERS) env.s.prayerNames else emptyList()
            val mw = (30 * density).toInt()
            val mh = (34 * density).toInt()
            for (i in markIds.indices) {
                show(rv, cellIds[i], i < marks)
                if (i >= marks) continue
                val lit = i < st.todayCount
                rv.setImageViewBitmap(markIds[i], piece("bead:$mw:$mh:$lit:$solid:${contentC.value}", mw, mh, density) { drawPrayerBead(if (lit) 1f else 0f, solid, contentC) })
                val name = names.getOrNull(i)
                show(rv, nameIds[i], name != null)
                if (name != null) text(rv, nameIds[i], name, if (lit) content else muted)
            }
            show(rv, R.id.w_marks, plan.showPrayerMarks && marks > 0)
        }
        if (hasWeek) {
            // week strip: same colors as WeekStrip/DaySquare on the card (idle = content at 10%, colored by how much of
            // the target was reached); today gets a real outline (dedicated drawable, tinted with the content color)
            val onLightContent = !backgroundC.prefersLightContentOnCard()
            val todayFrame = if (onLightContent) R.drawable.widget_square_today_on_light else R.drawable.widget_square_today_on_dark
            // Stronger than the card's 10%: a widget sits on any wallpaper and is seen small, so the empty
            // squares were barely visible (owner, 2026-11-14).
            val idle = contentC.copy(alpha = 0.24f).compositeOver(backgroundC)
            val letters = env.s.weekdayLetters
            val sq = intArrayOf(R.id.w_wk_sq0, R.id.w_wk_sq1, R.id.w_wk_sq2, R.id.w_wk_sq3, R.id.w_wk_sq4, R.id.w_wk_sq5, R.id.w_wk_sq6)
            val bd = intArrayOf(R.id.w_wk_bd0, R.id.w_wk_bd1, R.id.w_wk_bd2, R.id.w_wk_bd3, R.id.w_wk_bd4, R.id.w_wk_bd5, R.id.w_wk_bd6)
            val lt = intArrayOf(R.id.w_wk_letter0, R.id.w_wk_letter1, R.id.w_wk_letter2, R.id.w_wk_letter3, R.id.w_wk_letter4, R.id.w_wk_letter5, R.id.w_wk_letter6)
            st.week.forEachIndexed { i, day ->
                text(rv, lt[i], letters.getOrElse(day.isoWeekday - 1) { "" }, muted)
                if (day.enabled) tint(rv, sq[i], lerp(idle, doneSquareC, day.ratio).toArgb()) else tint(rv, sq[i], c.surface, 0)
                when {
                    day.isToday -> {
                        rv.setImageViewResource(bd[i], todayFrame)
                        rv.setViewVisibility(bd[i], View.VISIBLE)
                    }
                    !day.enabled -> tint(rv, bd[i], c.border, c.borderAlpha / 2)
                    else -> tint(rv, bd[i], c.border, 0)
                }
            }
            show(rv, R.id.w_week, plan.showWeek)
        }
        if (hasStreak) {
            // streak row: "N day streak" + "N times in total" (weekly: "N week streak" + "N days in total")
            tint(rv, R.id.w_flame, if (st.progress >= 0.6f) content else c.accentWarm)
            show(rv, R.id.w_flame, st.currentStreakDays > 0) // no flame on "Start a streak today"
            text(rv, R.id.w_streak_text, streakText, if (st.currentStreakDays > 0) content else muted)
            val totalText = if (st.isWeekly) env.s.daysDoneTotal(st.totalTimesDone) else env.s.timesDoneTotal(st.totalTimesDone)
            text(rv, R.id.w_total_text, totalText, muted)
            show(rv, R.id.w_total_text, env.widthDp >= 200) // on narrow widgets the streak keeps the whole row
            show(rv, R.id.w_streak_row, plan.showStreakRow)
        }
        rv.setOnClickPendingIntent(R.id.w_root, WidgetIntents.open(env.context, env.widgetId, WidgetIntents.TYPE_GOOD, st.habitId))
        return RenderedWidget(rv, null) // changes only with data or at local midnight
    }

    // ===================== events (EventCard) =====================

    private fun event(env: Env, state: EventWidgetState): RenderedWidget = when (state) {
        EventWidgetState.NoEvents -> message(env, env.s.widgetNoEvents, env.s.widgetTapToAdd, WidgetIntents.open(env.context, env.widgetId, WidgetIntents.TYPE_ADD_EVENT))
        EventWidgetState.EventMissing -> message(env, env.s.widgetEventRemoved, env.s.widgetTapToChooseAnother, WidgetIntents.configure(env.context, env.widgetId))
        is EventWidgetState.Upcoming -> eventCard(env, state.title, state.category, state.targetAtEpochMillis, state.clock, false, state.nextChangeAtEpochMillis)
        is EventWidgetState.Passed -> eventCard(env, state.title, state.category, state.targetAtEpochMillis, state.clock, true, state.nextChangeAtEpochMillis)
    }

    private fun eventCard(
        env: Env,
        title: String,
        category: com.adhamelgendy.nixura.domain.model.EventCategory,
        targetAt: Long,
        clock: WidgetClockSplit,
        passed: Boolean,
        nextChange: Long,
    ): RenderedWidget {
        val c = env.c
        val plan = WidgetLayoutPlanner.plan(WidgetKind.EVENT, env.widthDp, env.heightDp, clock.days, title.forDisplay())
        val layout = when (plan.variant) {
            WidgetVariant.FULL -> R.layout.widget_event_full
            WidgetVariant.ROW -> R.layout.widget_event_row
            WidgetVariant.SLIM -> R.layout.widget_event_slim
        }
        val rv = views(env, layout)
        // The category color, warming as the event comes closer, as on the in-app event card.
        val surface = androidx.compose.ui.graphics.Color(c.surface)
        val daysLeft = clock.days + clock.remainderMillis / 86_400_000f
        val look = eventCardLook(category, daysLeft, passed, surface, isDark = surface.relativeLuminance() < 0.2f)
        tint(rv, R.id.w_bg, look.start.toArgb())
        tint(rv, R.id.w_border, look.edge.copy(alpha = 1f).toArgb(), (look.edge.alpha * 255).toInt())
        val pad = px(env, plan.paddingDp)
        rv.setViewPadding(R.id.w_content, pad, pad, pad, pad)

        // Text ink picked by contrast on the tinted card (the theme's muted grey was unreadable on orange).
        val ink = look.start.cardInk()
        val primary = ink.primary.toArgb()
        val muted = ink.muted.toArgb()
        text(rv, R.id.w_name, title.forDisplay(), primary)
        rv.setInt(R.id.w_name, "setMaxLines", plan.titleMaxLines)
        if (plan.titleSizeDp > 0) rv.setTextViewTextSize(R.id.w_name, TypedValue.COMPLEX_UNIT_DIP, plan.titleSizeDp.toFloat())
        if (plan.variant != WidgetVariant.SLIM) {
            val dayCalc = runCatching { KoinPlatform.getKoin().get<DayCalculator>() }.getOrNull()
            // The row is short on width: "15 Nov · 9:00 AM" there, with the weekday on taller widgets.
            val date = dayCalc?.let {
                if (plan.variant == WidgetVariant.ROW) formatDateTimeShort(targetAt, it, env.s) else formatDateTime(targetAt, it, env.s, includeYear = false)
            } ?: ""
            text(rv, R.id.w_eyebrow_cat, env.s.categoryLabel(category).uppercase(), if (passed) muted else look.accent.toArgb()) // the category's own colour (owner preference)
            show(rv, R.id.w_eyebrow_cat, plan.variant == WidgetVariant.FULL || plan.showCategory)
            text(rv, R.id.w_date, date, muted)
            show(rv, R.id.w_date, plan.showDate && date.isNotEmpty())
        }
        if (plan.variant == WidgetVariant.FULL) {
            text(rv, R.id.w_eyebrow, (if (passed) env.s.passedSince else env.s.startsIn).uppercase(), muted)
            show(rv, R.id.w_eyebrow, plan.showCounterEyebrow)
        }
        // DAYS / HRS / MIN / SEC in the category's colour, matching the category name above (owner preference)
        counter(env, rv, plan, clock, countDown = !passed, valueColor = primary, labelColor = if (passed) muted else look.accent.toArgb())
        rv.setOnClickPendingIntent(R.id.w_root, WidgetIntents.open(env.context, env.widgetId, WidgetIntents.TYPE_EVENTS))
        return RenderedWidget(rv, nextChange)
    }

    // ===================== shared pieces =====================

    /**
     * Days / hours / minutes / seconds like `CounterBlocks`: whole days are a block of their own; hours:minutes:seconds
     * is one Chronometer (system-driven, ticks by itself) with the unit labels laid out under it. The label row
     * follows what the Chronometer prints (MM:SS in the first hour); `nextChangeAtEpochMillis` re-renders at the switch.
     */
    private fun counter(env: Env, rv: RemoteViews, plan: WidgetLayoutPlan, clock: WidgetClockSplit, countDown: Boolean, valueColor: Int, labelColor: Int) {
        val size = plan.counterSizeDp.toFloat()
        val hasDays = clock.days > 0
        show(rv, R.id.w_days_block, hasDays)
        rv.setTextViewText(R.id.w_days, shown(clock.days.toString()))
        rv.setTextColor(R.id.w_days, valueColor)
        rv.setTextViewTextSize(R.id.w_days, TypedValue.COMPLEX_UNIT_DIP, size)
        text(rv, R.id.w_days_label, env.s.unitDays.uppercase(), labelColor)
        show(rv, R.id.w_days_label, plan.showUnitLabels)

        rv.setTextViewTextSize(R.id.w_clock, TypedValue.COMPLEX_UNIT_DIP, size)
        rv.setTextColor(R.id.w_clock, valueColor)
        // Chronometer bases are on the elapsedRealtime clock: count-up started `remainder` ago, countdown ends `remainder` from now.
        val base = SystemClock.elapsedRealtime() + if (countDown) clock.remainderMillis else -clock.remainderMillis
        rv.setChronometerCountDown(R.id.w_clock, countDown)
        // The Chronometer prints "MM:SS" inside the first hour; the "0:" prefix keeps it "H:MM:SS", so the hours field (and
        // its HRS label) is always there, like the in-app counter. From one hour on it prints H:MM:SS by itself (no prefix).
        rv.setChronometer(R.id.w_clock, base, if (clock.showsHours) null else "0:%s", true)

        show(rv, R.id.w_clock_labels, plan.showUnitLabels)
        // The unit labels are centered under their digits using the REAL layout of the clock text: the cells' widths are
        // measured with a Paint set up like the Chronometer (bold sans, tnum, 0.1 em letter spacing, same size) on the
        // string "H:MM:SS", at the boundaries between digits and colons. A colon is wider in context than on its own, so
        // measuring ghost ":" text (the old way) put HRS and MIN too far right. The ghosts in the layout are empty
        // TextViews whose width is their left padding. Falls back to ghost text if the measurement is not possible.
        val ghosts = intArrayOf(R.id.w_gh_h, R.id.w_sp_hm, R.id.w_gh_m, R.id.w_sp_ms, R.id.w_gh_s)
        val widths = clockCellWidthsPx(env, size, clock.hoursDigits)
        if (widths != null) {
            for (i in ghosts.indices) {
                rv.setTextViewText(ghosts[i], "")
                rv.setViewPadding(ghosts[i], widths[i], 0, 0, 0)
            }
            // every digit cell ends with the letter spacing; shift each label left by it so it is centered under the ink
            val ls = (size * CLOCK_LETTER_SPACING * env.context.resources.displayMetrics.density).roundToInt()
            for (id in intArrayOf(R.id.w_lbl_h, R.id.w_lbl_m, R.id.w_lbl_s)) rv.setViewPadding(id, 0, 0, ls, 0)
        } else {
            val fallback = arrayOf("0".repeat(clock.hoursDigits), ":", "00", ":", "00")
            for (i in ghosts.indices) {
                rv.setTextViewTextSize(ghosts[i], TypedValue.COMPLEX_UNIT_DIP, size)
                rv.setTextViewText(ghosts[i], shown(fallback[i]))
            }
        }
        text(rv, R.id.w_lbl_h, env.s.unitHours.uppercase(), labelColor)
        text(rv, R.id.w_lbl_m, env.s.unitMinutes.uppercase(), labelColor)
        text(rv, R.id.w_lbl_s, env.s.unitSeconds.uppercase(), labelColor)
    }

    /**
     * Widths in px of the five label cells under the clock text "H:MM:SS" (hours digits, colon, minutes, colon, seconds),
     * taken from the cumulative advances of the shaped string, so colons and digits have their real in-context width.
     */
    private fun clockCellWidthsPx(env: Env, sizeDp: Float, hoursDigits: Int): IntArray? = runCatching {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.DEFAULT_BOLD
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, sizeDp, env.context.resources.displayMetrics)
            letterSpacing = CLOCK_LETTER_SPACING
            fontFeatureSettings = "tnum"
        }
        val text = "0".repeat(hoursDigits) + ":00:00"
        val n = text.length
        fun adv(offset: Int) = paint.getRunAdvance(text, 0, n, 0, n, false, offset)
        val edges = floatArrayOf(0f, adv(hoursDigits), adv(hoursDigits + 1), adv(hoursDigits + 3), adv(hoursDigits + 4), adv(n))
        IntArray(5) { i -> (edges[i + 1] - edges[i]).roundToInt().coerceAtLeast(0) }
    }.getOrNull()

    /**
     * Glyph badge: the habit's category icon on a rounded square of the same color at 14% (as `GlyphBadge`). The icon
     * is drawn by the app's own icon code ([drawNixIcon]) into a bitmap, so widget and card show the same glyph.
     */
    private fun badge(env: Env, rv: RemoteViews, plan: WidgetLayoutPlan, icon: NixIcon, color: Int) {
        show(rv, R.id.w_badge, plan.showBadge)
        if (!plan.showBadge) return
        val density = env.context.resources.displayMetrics.density
        rv.setImageViewBitmap(R.id.w_badge_icon, WidgetCardPainter.icon((24 * density).toInt(), density, icon, Color(color)))
        tint(rv, R.id.w_badge_bg, color, 36)
    }

    /** Empty, "tap to choose" and error states, drawn as a small card in the same style. */
    fun message(env: Any, title: String, subtitle: String, onClick: PendingIntent): RenderedWidget {
        val e = env as Env
        val rv = views(e, R.layout.widget_message)
        tint(rv, R.id.w_bg, e.c.surface)
        tint(rv, R.id.w_border, e.c.border, e.c.borderAlpha)
        text(rv, R.id.w_name, title, e.c.textPrimary)
        text(rv, R.id.w_caption, subtitle, e.c.textSecondary)
        rv.setOnClickPendingIntent(R.id.w_root, onClick)
        return RenderedWidget(rv, null)
    }

    // ---- tiny RemoteViews helpers ----

    private fun tint(rv: RemoteViews, id: Int, color: Int, alpha: Int = 255) {
        rv.setInt(id, "setColorFilter", color or (0xFF shl 24))
        rv.setInt(id, "setImageAlpha", alpha)
    }

    /** A widget layout laid out in the app's language direction (the layouts use start/end throughout). */
    private fun views(env: Env, layout: Int): RemoteViews = RemoteViews(env.context.packageName, layout).also {
        it.setInt(R.id.w_root, "setLayoutDirection", if (env.rtl) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR)
    }

    private fun shown(value: String): String = Digits.localize(value, digitStyle)

    private fun text(rv: RemoteViews, id: Int, value: String, color: Int) {
        rv.setTextViewText(id, shown(value))
        rv.setTextColor(id, color)
    }

    private fun show(rv: RemoteViews, id: Int, visible: Boolean) = rv.setViewVisibility(id, if (visible) View.VISIBLE else View.GONE)

    private fun px(env: Env, dp: Int): Int = (dp * env.context.resources.displayMetrics.density).toInt()

    private fun dpPx(env: Env, dp: Float): Float = dp * env.context.resources.displayMetrics.density

    /** Size of a painted background: the same current size the layout was planned for ([sizeDp]). */
    private fun paintSizePx(env: Env): Pair<Int, Int> = px(env, env.widthDp) to px(env, env.heightDp)

}
