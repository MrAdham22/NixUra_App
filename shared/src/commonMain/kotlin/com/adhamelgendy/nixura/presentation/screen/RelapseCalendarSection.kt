package com.adhamelgendy.nixura.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.adhamelgendy.nixura.domain.relapse.RelapseDays
import com.adhamelgendy.nixura.domain.relapse.SlipMoment
import com.adhamelgendy.nixura.domain.time.CivilCalendar
import com.adhamelgendy.nixura.domain.time.DayCalculator
import com.adhamelgendy.nixura.presentation.appearance.DayIntensity
import com.adhamelgendy.nixura.presentation.components.DaySquare
import com.adhamelgendy.nixura.presentation.components.GlyphBadge
import com.adhamelgendy.nixura.presentation.components.MonthGrid
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixSheet
import com.adhamelgendy.nixura.presentation.components.SectionLabel
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import com.adhamelgendy.nixura.presentation.util.formatClockMinutes
import com.adhamelgendy.nixura.presentation.util.formatDate
import org.koin.compose.koinInject

/**
 * A quit habit's slips on a month calendar: days with a slip are marked in [com.adhamelgendy.nixura.presentation.theme.NixColors.slip],
 * days before tracking began are inactive, and tapping a marked day lists the time of every slip that day.
 */
@Composable
internal fun RelapseCalendarSection(relapseTimestamps: List<Long>, trackingStartEpochMillis: Long?, nowEpochMillis: Long) {
    val s = LocalStrings.current
    val c = Nix.colors
    val days = koinInject<DayCalculator>()
    val relapses = remember(days) { RelapseDays(days) }
    val byDay = remember(relapseTimestamps) { relapses.byDay(relapseTimestamps) }
    val todayIndex = days.dayIndexOf(nowEpochMillis)
    val startDay = listOfNotNull(trackingStartEpochMillis?.let(days::dayIndexOf), byDay.keys.minOrNull()).minOrNull() ?: todayIndex

    val today = CivilCalendar.civilFromDayIndex(todayIndex)
    val start = CivilCalendar.civilFromDayIndex(startDay)
    val currentMonthIndex = today.year * 12 + today.month - 1
    val startMonthIndex = start.year * 12 + start.month - 1
    // Months since year 0, so it survives rotation as a single Int.
    var monthIndex by rememberSaveable { mutableStateOf(currentMonthIndex) }
    var openDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val year = monthIndex.floorDiv(12)
    val month = monthIndex.mod(12) + 1
    val inMonth = relapses.countInMonth(byDay, CivilCalendar.dayIndexFromCivil(year, month, 1), CivilCalendar.monthLength(year, month))

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(s.relapseHistory)
        NixCard {
            MonthGrid(
                year = year,
                month = month,
                subtitle = s.slipsThisMonth(inMonth),
                onPrevMonth = { monthIndex -= 1 },
                onNextMonth = { monthIndex += 1 },
                canGoPrev = monthIndex > startMonthIndex,
                canGoNext = monthIndex < currentMonthIndex,
            ) { day, dayOfMonth ->
                val slips = byDay[day]
                DaySquare(
                    level = if (slips != null) DayIntensity.FULL else 0,
                    modifier = Modifier.weight(1f),
                    label = dayOfMonth.toString(),
                    isToday = day == todayIndex,
                    selected = day == openDay,
                    enabled = day in startDay..todayIndex,
                    doneColor = c.slip,
                    onClick = if (slips != null) ({ openDay = day }) else null,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(c.slip))
                Spacer(Modifier.width(6.dp))
                Text(s.slipLegend, style = NixType.Small, color = c.textMuted, modifier = Modifier.weight(1f))
            }
            if (byDay.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(s.slipDayHint, style = NixType.Smaller, color = c.textMuted)
            }
        }
    }

    val day = openDay
    val slips = day?.let(byDay::get)
    if (day != null && slips != null) SlipDaySheet(day, slips, onDismiss = { openDay = null })
}

/** The day's date, how many slips it had, and the time of each one, earliest first. */
@Composable
private fun SlipDaySheet(day: Long, slips: List<SlipMoment>, onDismiss: () -> Unit) {
    val s = LocalStrings.current
    val c = Nix.colors
    NixSheet(onDismiss) {
        Text(formatDate(day, s, includeWeekday = true), style = NixType.Heading, color = c.textPrimary)
        Spacer(Modifier.height(2.dp))
        Text(s.slipsOnDay(slips.size), style = NixType.Small, color = c.textMuted)
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            slips.forEach { slip ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlyphBadge(NixIcon.Clock, c.textPrimary, c.slip.copy(alpha = 0.45f), size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(formatClockMinutes(slip.minuteOfDay, s), style = NixType.BodyStrong, color = c.textPrimary)
                }
            }
        }
    }
}
