package com.adhamelgendy.nixura.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adhamelgendy.nixura.domain.time.CivilCalendar
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType

/**
 * The month layout shared by calendars: "December 2026" with previous/next arrows, the weekday letters (week starts on
 * Saturday, [CivilCalendar.WEEK_START_ISO_DAY]) and one [cell] per day of the month, laid out like [MonthCalendar].
 * In a right-to-left layout the grid runs right to left and the arrows mirror by themselves.
 */
@Composable
fun MonthGrid(
    year: Int,
    month: Int,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    cell: @Composable RowScope.(day: Long, dayOfMonth: Int) -> Unit,
) {
    val s = LocalStrings.current
    val c = Nix.colors
    val firstDay = CivilCalendar.dayIndexFromCivil(year, month, 1)
    val lead = CivilCalendar.weekColumn(firstDay)
    val length = CivilCalendar.monthLength(year, month)
    val rows = (lead + length + 6) / 7

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.monthYear(s.monthNames[month - 1], year), style = NixType.Heading, color = c.textPrimary)
                if (subtitle != null) Text(subtitle, style = NixType.Small, color = c.textMuted)
            }
            NixIconButton(NixIcon.Back, { if (canGoPrev) onPrevMonth() }, size = 36.dp, tint = arrowTint(canGoPrev))
            Spacer(Modifier.width(8.dp))
            NixIconButton(NixIcon.Chevron, { if (canGoNext) onNextMonth() }, size = 36.dp, tint = arrowTint(canGoNext))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CivilCalendar.inWeekOrder(s.weekdayLetters).forEach {
                Text(it, style = NixType.Small, color = c.textMuted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        for (row in 0 until rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (col in 0 until 7) {
                    val dayOfMonth = row * 7 + col - lead + 1
                    if (dayOfMonth < 1 || dayOfMonth > length) Spacer(Modifier.weight(1f).aspectRatio(1f))
                    else cell(firstDay + dayOfMonth - 1, dayOfMonth)
                }
            }
        }
    }
}

@Composable
private fun arrowTint(enabled: Boolean) = if (enabled) Nix.colors.textPrimary else Nix.colors.textMuted.copy(alpha = 0.4f)
