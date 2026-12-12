package com.adhamelgendy.nixura.presentation.screen

import com.adhamelgendy.nixura.presentation.guide.GuideTarget
import com.adhamelgendy.nixura.presentation.guide.guideTarget
import com.adhamelgendy.nixura.presentation.util.personForDisplay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.adhamelgendy.nixura.domain.calculator.ScoreTrend
import com.adhamelgendy.nixura.domain.model.Gender
import com.adhamelgendy.nixura.domain.time.CivilCalendar
import com.adhamelgendy.nixura.presentation.components.NixChip
import com.adhamelgendy.nixura.presentation.components.pressable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import com.adhamelgendy.nixura.presentation.components.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.ScoreKind
import com.adhamelgendy.nixura.presentation.components.ScoreSheet
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.adhamelgendy.nixura.domain.time.DayCalculator
import com.adhamelgendy.nixura.presentation.components.Avatar
import com.adhamelgendy.nixura.presentation.components.ErrorBanner
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixButtonStyle
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixTextField
import com.adhamelgendy.nixura.presentation.components.SectionLabel
import com.adhamelgendy.nixura.presentation.components.SubScreen
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.profile.ProfileViewModel
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProfileScreen(navigator: Navigator) {
    val vm: ProfileViewModel = koinViewModel()
    val state by vm.uiState.collectAsStateWithLifecycle()
    val days = koinInject<DayCalculator>()
    val s = LocalStrings.current
    val c = Nix.colors
    var editing by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf<Gender?>(null) }
    val stats = state.stats
    var scoreSheet by remember { mutableStateOf<ScoreKind?>(null) }

    SubScreen(title = s.profileTitle, onBack = { navigator.back() }) {
        state.errorMessage?.let { ErrorBanner(it, vm::onDismissError) }

        // Who this is, compact: the ring avatar, the name (tap to edit) and how long they've been here.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Avatar(state.name.ifBlank { "N" }, size = 60.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(
                    Modifier.pressable(enabled = !editing) {
                        name = state.name; email = state.email; age = state.age?.toString().orEmpty(); gender = state.gender; editing = true
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        state.name.personForDisplay().ifBlank { s.profileNoName },
                        style = NixType.Heading, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!editing) {
                        Spacer(Modifier.width(8.dp))
                        NixIconView(NixIcon.Pencil, c.textMuted, size = 16.dp)
                    }
                }
                val details = listOfNotNull(
                    stats.firstStartMillis?.let { first ->
                        val d = CivilCalendar.civilFromDayIndex(days.dayIndexOf(first))
                        s.profileSince(s.monthYear(s.monthNames[d.month - 1], d.year))
                    },
                    state.age?.let { s.ageYears(it) },
                    state.gender?.let { if (it == Gender.MALE) s.genderMale else s.genderFemale },
                )
                if (details.isNotEmpty()) Text(details.joinToString(" · "), style = NixType.Small, color = c.textMuted)
                if (state.email.isNotBlank()) {
                    Text(state.email, style = NixType.Small, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (editing) {
            NixCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    NixTextField(name, { name = it }, label = s.nameLabel, placeholder = s.namePlaceholder, maxLength = 40)
                    if (state.accountEmail == null) {
                        NixTextField(email, { email = it }, label = s.emailLabel, placeholder = "name@example.com", keyboardType = KeyboardType.Email, maxLength = 80)
                    } else {
                        Text(s.accountEmailManaged, style = NixType.Small, color = c.textMuted)
                    }
                    NixTextField(age, { age = it.filter { ch -> ch.isDigit() } }, label = s.ageLabel, placeholder = "25", keyboardType = KeyboardType.Number, maxLength = 3)
                    Text(s.genderLabel, style = NixType.SmallStrong, color = c.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Optional: tapping the chosen one again clears it.
                        NixChip(s.genderMale, gender == Gender.MALE, { gender = if (gender == Gender.MALE) null else Gender.MALE })
                        NixChip(s.genderFemale, gender == Gender.FEMALE, { gender = if (gender == Gender.FEMALE) null else Gender.FEMALE })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NixButton(s.cancel, { editing = false }, Modifier.weight(1f), style = NixButtonStyle.Secondary)
                        NixButton(s.save, { vm.onSave(name, email, age, gender) { editing = false } }, Modifier.weight(1f), loading = state.isSaving)
                    }
                }
            }
        }

        // The scores with their last 30 days: Home shows today, Profile shows the way here.
        SectionLabel(s.profileLast30Days)
        Row(Modifier.height(IntrinsicSize.Min).guideTarget(GuideTarget.ProfileScores), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TrendCard(s.quitScoreTitle, stats.quitScore, stats.quitTrend, c.accentWarm, s.noBadHabitsYet, Modifier.weight(1f).fillMaxHeight()) { scoreSheet = ScoreKind.BreakingFree }
            TrendCard(s.disciplineScoreTitle, stats.disciplineScore, stats.disciplineTrend, c.positive, if (stats.goodHabitCount > 0) s.disciplineWaiting else s.noGoodHabitsYet, Modifier.weight(1f).fillMaxHeight()) { scoreSheet = ScoreKind.Discipline }
        }

        // The rewards screen: how many are earned and how close the next one is (never the full list: they stay a surprise).
        NixCard(Modifier.fillMaxWidth(), onClick = { navigator.push(Route.Journey()) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NixIconView(NixIcon.Trophy, c.accentWarm, size = 22.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(s.journeyProfileRow, style = NixType.BodyStrong, color = c.textPrimary)
                        if (stats.rewardsEarned > 0) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stats.rewardsEarned.toString(), style = NixType.SmallStrong, color = c.accentWarm,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(c.accentWarm.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 1.dp),
                            )
                        }
                    }
                    stats.nextRewardDays?.let { Text(s.journeyNextMystery(s.daysCount(it)), style = NixType.Small, color = c.textSecondary) }
                }
                NixIconView(NixIcon.Chevron, c.textMuted, size = 16.dp)
            }
        }

        SectionLabel(s.profileTotals)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(s.statClearDays, stats.totalClearDays.toString(), Modifier.weight(1f), info = s.infoClearDays)
            StatTile(s.statBestStreak, s.daysCount(stats.bestStreakDays.toInt()), Modifier.weight(1f), info = s.infoBestAcross)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(s.statCheckIns, stats.totalTimesDone.toString(), Modifier.weight(1f), info = s.infoCheckIns)
            StatTile(s.statDaysWithApp, s.daysCount(stats.daysWithApp), Modifier.weight(1f), info = s.infoDaysWithApp)
        }
    }
    scoreSheet?.let { kind -> ScoreSheet(kind, stats, onDismiss = { scoreSheet = null }) }
}

/** One score as a tile: its name, the number with its 30-day change, and a trend line. Tap for how it was worked out. */
@Composable
private fun TrendCard(
    title: String,
    score: Int?,
    trend: ScoreTrend,
    color: Color,
    emptyText: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = Nix.colors
    NixCard(modifier, padding = PaddingValues(16.dp), onClick = if (score != null) onClick else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = NixType.BodyStrong, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (score != null) {
                Spacer(Modifier.width(6.dp))
                NixIconView(NixIcon.Chevron, c.textMuted, size = 16.dp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(score?.let { "$it%" } ?: "—", style = NixType.counter(30), color = if (score == null) c.textMuted else color)
            trend.change?.takeIf { score != null && it != 0 }?.let { change ->
                Spacer(Modifier.width(6.dp))
                Text(
                    (if (change > 0) "▲ " else "▼ ") + kotlin.math.abs(change),
                    style = NixType.SmallStrong,
                    color = if (change > 0) c.positive else c.accent,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (score == null) {
            Text(emptyText, style = NixType.Small, color = c.textSecondary)
        } else {
            Sparkline(trend.points, color, Modifier.fillMaxWidth().height(36.dp))
        }
    }
}

/** A small line through the counted points, left to right in time (mirrored in RTL like the rest of the layout). */
@Composable
private fun Sparkline(points: List<Int?>, color: Color, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier) {
        val counted = points.withIndex().filter { it.value != null }
        if (counted.size < 2) return@Canvas
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)
        val inset = 3.dp.toPx()
        val path = Path()
        counted.forEachIndexed { i, (index, value) ->
            val x = (index * stepX).let { if (rtl) size.width - it else it }
            val y = inset + (size.height - 2 * inset) * (1f - value!!.coerceIn(0, 100) / 100f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        // A faint track across the whole 30 days, so a short history reads as "started here", not as a broken chart.
        val baseY = size.height - inset
        drawLine(color.copy(alpha = 0.18f), Offset(0f, baseY), Offset(size.width, baseY), strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
        drawPath(path, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val (lastIndex, lastValue) = counted.last()
        val lastX = (lastIndex * stepX).let { if (rtl) size.width - it else it }
        drawCircle(color, 3.5.dp.toPx(), Offset(lastX, inset + (size.height - 2 * inset) * (1f - lastValue!!.coerceIn(0, 100) / 100f)))
    }
}
