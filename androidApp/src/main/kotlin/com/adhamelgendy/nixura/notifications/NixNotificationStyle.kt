package com.adhamelgendy.nixura.notifications

import android.content.Context
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import com.adhamelgendy.nixura.R
import com.adhamelgendy.nixura.domain.notification.NixChannel
import com.adhamelgendy.nixura.domain.notification.NixChannelGroup
import com.adhamelgendy.nixura.domain.notification.NotificationKind
import com.adhamelgendy.nixura.domain.theme.HabitTheme
import com.adhamelgendy.nixura.domain.notification.NotificationGlyph
import com.adhamelgendy.nixura.domain.recognition.HabitTopic
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.icon

/** How one notification looks: the parts that let the user tell its type apart before reading it. */
data class NixNotificationStyle(
    @DrawableRes val smallIcon: Int,
    @ColorInt val accent: Int,
    /** A `NotificationCompat.CATEGORY_*`: lets the system rank it and apply Do Not Disturb rules correctly. */
    val category: String,
    /** A habit's card glyph, drawn instead of [smallIcon]; `null` = [smallIcon]. */
    val glyph: NixIcon? = null,
    /** A colour that differs between the dark and light shade; wins over [accent] when set. */
    @ColorRes val accentRes: Int? = null,
) {
    @ColorInt
    fun accentIn(context: Context): Int = accentRes?.let { context.getColor(it) } ?: accent
}

/**
 * The Android look per kind (and per habit theme for good habits). Colours are the brand palette from DESIGN.md;
 * water and prayer reuse the card colours from `HabitThemeVisuals` (dark theme values, the app's default).
 */
object NixNotificationStyles {
    @ColorInt private const val ROSE = 0xFFAE445A.toInt() // quit cards
    @ColorInt private const val WINE = 0xFF862549.toInt() // events
    @ColorInt private const val AMBER = 0xFFF39F5A.toInt() // coach, app and rewards
    @ColorInt private const val BLUSH = 0xFFE8BCB9.toInt() // other good habits and Today: the palette's soft blush
    @ColorInt private const val WATER = 0xFF5BB6EC.toInt() // HabitThemeVisuals.WaterDark
    @ColorInt private const val GOLD = 0xFFF1B451.toInt() // HabitThemeVisuals.GoldDark

    /** [theme] and [topic] describe one good habit; a bundle passes neither and gets the kind's plain look. */
    fun of(kind: NotificationKind, theme: HabitTheme? = null, topic: HabitTopic? = null): NixNotificationStyle =
        base(kind, theme).copy(glyph = NotificationGlyph.topicToDraw(kind, theme, topic)?.icon()).let {
            // The NixUra mark takes the app icon's violet (owner decision 2026-12-04): light on a dark shade, deeper on a light one.
            if (it.glyph == null && it.smallIcon == R.drawable.ic_notification) it.copy(accentRes = R.color.nixura_mark) else it
        }

    private fun base(kind: NotificationKind, theme: HabitTheme?): NixNotificationStyle = when (kind) {
        NotificationKind.EVENT -> NixNotificationStyle(R.drawable.ic_notif_event, WINE, NotificationCompat.CATEGORY_EVENT)
        NotificationKind.GOOD_HABIT -> when (theme) {
            HabitTheme.WATER -> NixNotificationStyle(R.drawable.ic_notif_water, WATER, NotificationCompat.CATEGORY_REMINDER)
            HabitTheme.PRAYER -> NixNotificationStyle(R.drawable.ic_notif_prayer, GOLD, NotificationCompat.CATEGORY_REMINDER)
            else -> NixNotificationStyle(R.drawable.ic_notification, BLUSH, NotificationCompat.CATEGORY_REMINDER)
        }
        NotificationKind.QUIT_MILESTONE -> NixNotificationStyle(R.drawable.ic_notif_quit, ROSE, NotificationCompat.CATEGORY_STATUS)
        NotificationKind.COACH -> NixNotificationStyle(R.drawable.ic_notif_coach, AMBER, NotificationCompat.CATEGORY_RECOMMENDATION)
        NotificationKind.APP -> NixNotificationStyle(R.drawable.ic_notification, AMBER, NotificationCompat.CATEGORY_STATUS)
        NotificationKind.TODAY -> NixNotificationStyle(R.drawable.ic_notification, BLUSH, NotificationCompat.CATEGORY_STATUS)
        NotificationKind.REWARD -> NixNotificationStyle(R.drawable.ic_notif_reward, AMBER, NotificationCompat.CATEGORY_STATUS)
    }

    @StringRes
    fun nameOf(channel: NixChannel): Int = when (channel) {
        NixChannel.EVENTS -> R.string.channel_reminders_name
        NixChannel.GOOD_HABITS -> R.string.channel_good_habits_name
        NixChannel.QUIT_PROGRESS -> R.string.channel_quit_progress_name
        NixChannel.COACH -> R.string.channel_coach_name
        NixChannel.APP -> R.string.channel_app_name
        NixChannel.TODAY -> R.string.channel_today_name
        NixChannel.REWARDS -> R.string.channel_rewards_name
    }

    @StringRes
    fun descriptionOf(channel: NixChannel): Int = when (channel) {
        NixChannel.EVENTS -> R.string.channel_reminders_description
        NixChannel.GOOD_HABITS -> R.string.channel_good_habits_description
        NixChannel.QUIT_PROGRESS -> R.string.channel_quit_progress_description
        NixChannel.COACH -> R.string.channel_coach_description
        NixChannel.APP -> R.string.channel_app_description
        NixChannel.TODAY -> R.string.channel_today_description
        NixChannel.REWARDS -> R.string.channel_rewards_description
    }

    @StringRes
    fun nameOf(group: NixChannelGroup): Int = when (group) {
        NixChannelGroup.HABITS -> R.string.channel_group_habits
        NixChannelGroup.EVENTS -> R.string.channel_group_events
        NixChannelGroup.COACH_AND_APP -> R.string.channel_group_coach_app
    }
}
