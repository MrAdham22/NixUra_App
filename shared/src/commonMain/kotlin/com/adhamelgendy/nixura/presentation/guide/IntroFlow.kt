package com.adhamelgendy.nixura.presentation.guide

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.adhamelgendy.nixura.presentation.components.CravingChip
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.adhamelgendy.nixura.presentation.appearance.StreakColorMapper
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixButtonStyle
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.NixProgressBar
import com.adhamelgendy.nixura.presentation.components.NixTextField
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.components.pressable
import com.adhamelgendy.nixura.presentation.platform.rememberReducedMotion
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.days

/** What the user picked to begin with on the last intro page. */
enum class FirstStep { Quit, Build, Event, SayIt, LookAround }

/** The intro pages, in order. The last one is the choice of a first step. */
internal enum class IntroPage { Quit, Build, Coach, Rewards, Choose }

/**
 * First run: three short pages that explain the ideas (quitting, building and events, the coach and privacy), then a
 * choice of what to change first, which opens the real form (or the voice note). Skippable at every step; replayed
 * from Help or Settings.
 */
@Composable
fun IntroFlow(
    currentName: String,
    signedIn: Boolean,
    voiceAvailable: Boolean,
    onFinish: (name: String, step: FirstStep) -> Unit,
) {
    val s = LocalStrings.current
    val c = Nix.colors
    val pages = IntroPage.entries
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    var name by rememberSaveable { mutableStateOf("") }
    var choice by rememberSaveable { mutableStateOf(FirstStep.Quit) }
    val askName = currentName.isBlank() // read live: the profile is still loading on the first frame

    fun finish(step: FirstStep) = onFinish(name.trim(), step)
    fun goTo(page: Int) = scope.launch {
        if (reducedMotion) pager.scrollToPage(page) else pager.animateScrollToPage(page, animationSpec = tween(320))
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .background(Brush.verticalGradient(listOf(c.accent.copy(alpha = 0.18f), Color.Transparent, Color.Transparent)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
                if (pager.currentPage < pages.lastIndex) {
                    NixButton(s.guideSkip, { finish(FirstStep.LookAround) }, style = NixButtonStyle.Ghost)
                } else {
                    Spacer(Modifier.height(48.dp))
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth(), key = { it }) { index ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (pages[index]) {
                        IntroPage.Quit -> {
                            QuitArt()
                            PageText(s.introQuitTitle, s.introQuitBody)
                        }
                        IntroPage.Build -> {
                            BuildArt()
                            PageText(s.introBuildTitle, s.introBuildBody)
                        }
                        IntroPage.Coach -> {
                            CoachArt(signedIn)
                            PageText(s.introCoachTitle, if (signedIn) s.introCoachBodySignedIn else s.introCoachBody)
                        }
                        IntroPage.Rewards -> {
                            RewardsTeaser(Modifier.padding(top = 24.dp))
                            PageText(s.introRewardsTitle, s.introRewardsBody)
                        }
                        IntroPage.Choose -> ChoosePage(
                            choice = choice,
                            onChoice = { choice = it },
                            signedIn = signedIn,
                            voiceAvailable = voiceAvailable,
                            askName = askName,
                            name = name,
                            onName = { name = it },
                        )
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Dots(pages.size, pager.currentPage)
                Spacer(Modifier.height(14.dp))
                when (pager.currentPage) {
                    pages.lastIndex -> {
                        NixButton(s.introContinue, { finish(choice) }, Modifier.fillMaxWidth())
                        NixButton(s.guideExplore, { finish(FirstStep.LookAround) }, Modifier.fillMaxWidth(), style = NixButtonStyle.Ghost)
                    }
                    pages.lastIndex - 1 -> NixButton(s.introLetsStart, { goTo(pages.lastIndex) }, Modifier.fillMaxWidth())
                    else -> NixButton(s.guideNext, { goTo(pager.currentPage + 1) }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun PageText(title: String, body: String) {
    val c = Nix.colors
    Spacer(Modifier.height(6.dp))
    Text(title, style = NixType.Title, color = c.textPrimary)
    Text(body, style = NixType.Body, color = c.textSecondary)
}

@Composable
private fun Dots(count: Int, current: Int) {
    val c = Nix.colors
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == current) 18.dp else 6.dp, tween(220), label = "dot")
            Box(Modifier.height(6.dp).width(width).clip(CircleShape).background(if (i == current) c.accentWarm else c.textMuted.copy(alpha = 0.35f)))
        }
    }
}

/** Three cards of one habit at day 0, 9 and 34: the real streak colours, so the user sees the card lighten. */
@Composable
private fun QuitArt() {
    val s = LocalStrings.current
    val mapper = remember { StreakColorMapper() }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(0 to 0, 9 to 4, 34 to 6).forEach { (day, stages) ->
            val base = mapper.cardBackgroundForActiveStreak(day.days)
            val content = if (base.luminance() > 0.45f) Color(0xFF1D1A39) else Color(0xFFFFF7F5)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(base, lerp(base, Color.White, 0.18f))))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(s.introSampleQuit, style = NixType.Small, color = content.copy(alpha = 0.8f))
                Text(s.daysCount(day), style = NixType.counter(24), color = content)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(6) { i ->
                        Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(content.copy(alpha = if (i < stages) 0.95f else 0.25f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildArt() {
    val s = LocalStrings.current
    val c = Nix.colors
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SampleCard(NixIcon.Drop, c.water, s.introSampleWater, s.introSampleWaterProgress) { NixProgressBar(0.62f, color = c.water) }
        SampleCard(NixIcon.Dumbbell, c.positive, s.introSampleGym, s.introSampleGymProgress) { NixProgressBar(0.66f, color = c.positive) }
        SampleCard(NixIcon.Calendar, c.accentWarm, s.introSampleEvent, s.introSampleEventWhen) {
            Text(s.introSampleEventReminders, style = NixType.Small, color = c.textMuted)
        }
    }
}

@Composable
private fun SampleCard(icon: NixIcon, tint: Color, title: String, detail: String, extra: @Composable ColumnScope.() -> Unit) {
    val c = Nix.colors
    NixCard(Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(14.dp), shapeRadius = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(tint.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                NixIconView(icon, tint, size = 20.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = NixType.BodyStrong, color = c.textPrimary)
                Text(detail, style = NixType.Small, color = c.textSecondary)
            }
        }
        Spacer(Modifier.height(10.dp))
        extra()
    }
}

@Composable
private fun CoachArt(signedIn: Boolean) {
    val s = LocalStrings.current
    val c = Nix.colors
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SampleCravingCard()
        NixCard(Modifier.fillMaxWidth(), color = c.surfaceRaised, padding = androidx.compose.foundation.layout.PaddingValues(14.dp), shapeRadius = 20.dp) {
            Row {
                NixIconView(NixIcon.Sparkle, c.accentWarm, size = 18.dp)
                Spacer(Modifier.width(10.dp))
                Text(s.introSampleCoach, style = NixType.Body, color = c.textPrimary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ModeCard(NixIcon.Lock, s.introGuestTitle, s.introGuestBody, highlighted = !signedIn, Modifier.weight(1f))
            ModeCard(NixIcon.Sparkle, s.introSignedTitle, s.introSignedBody, highlighted = signedIn, Modifier.weight(1f))
        }
    }
}

/**
 * A quit card as it looks on the Quit tab, with its real Craving? button ringed, so the user knows where to tap when
 * a craving hits. A picture only: it takes no taps and is read out as one line.
 */
@Composable
private fun SampleCravingCard() {
    val s = LocalStrings.current
    val c = Nix.colors
    val base = remember { StreakColorMapper().cardBackgroundForActiveStreak(9.days) }
    val ink = if (base.luminance() > 0.45f) Color(0xFF1D1A39) else Color(0xFFFFF7F5)
    val pulse by rememberInfiniteTransition(label = "cravingRing").animateFloat(
        0.45f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "cravingRingAlpha",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = s.introSampleQuit + ", " + s.daysCount(9) + ", " + s.cravingAction }
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(base, lerp(base, Color.White, 0.18f))))
            .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(s.introSampleQuit, style = NixType.Small, color = ink.copy(alpha = 0.8f))
            Text(s.daysCount(9), style = NixType.counter(24), color = ink)
        }
        Box(
            Modifier
                .border(2.dp, c.accentWarm.copy(alpha = pulse), RoundedCornerShape(50))
                .padding(4.dp),
        ) {
            CravingChip(ink) {}
        }
    }
}

@Composable
private fun ModeCard(icon: NixIcon, title: String, body: String, highlighted: Boolean, modifier: Modifier) {
    val c = Nix.colors
    NixCard(
        modifier,
        borderColor = if (highlighted) c.accentWarm.copy(alpha = 0.7f) else c.border,
        padding = androidx.compose.foundation.layout.PaddingValues(12.dp),
        shapeRadius = 18.dp,
    ) {
        NixIconView(icon, if (highlighted) c.accentWarm else c.textMuted, size = 18.dp)
        Spacer(Modifier.height(6.dp))
        Text(title, style = NixType.SmallStrong, color = c.textPrimary)
        Text(body, style = NixType.Small, color = c.textSecondary)
    }
}

@Composable
private fun ChoosePage(
    choice: FirstStep,
    onChoice: (FirstStep) -> Unit,
    signedIn: Boolean,
    voiceAvailable: Boolean,
    askName: Boolean,
    name: String,
    onName: (String) -> Unit,
) {
    val s = LocalStrings.current
    val c = Nix.colors
    Spacer(Modifier.height(4.dp))
    Text(s.introChooseTitle, style = NixType.Title, color = c.textPrimary)
    Text(s.introChooseBody, style = NixType.Body, color = c.textSecondary)
    Option(NixIcon.Shield, c.accent, s.introChooseQuit, s.introChooseQuitHint, choice == FirstStep.Quit) { onChoice(FirstStep.Quit) }
    Option(NixIcon.CircleCheck, c.positive, s.introChooseBuild, s.introChooseBuildHint, choice == FirstStep.Build) { onChoice(FirstStep.Build) }
    Option(NixIcon.Calendar, c.accentWarm, s.introChooseEvent, s.introChooseEventHint, choice == FirstStep.Event) { onChoice(FirstStep.Event) }
    if (voiceAvailable) {
        Option(
            NixIcon.Mic, c.accentWarm, s.introChooseSay,
            if (signedIn) s.introChooseSayHint else s.introChooseSayGuestHint,
            choice == FirstStep.SayIt,
        ) { onChoice(FirstStep.SayIt) }
    }
    if (askName) {
        Spacer(Modifier.height(2.dp))
        NixTextField(name, onName, label = s.nameLabel, placeholder = s.namePlaceholder, maxLength = 40)
    }
}

@Composable
private fun Option(icon: NixIcon, tint: Color, title: String, hint: String, selected: Boolean, onClick: () -> Unit) {
    val c = Nix.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .semantics { this.selected = selected }
            .pressable(pressedScale = 0.98f, role = Role.RadioButton, onClick = onClick)
            .clip(shape)
            .background(if (selected) c.surfaceRaised else c.surface)
            .border(1.5.dp, if (selected) c.accentWarm else Color.Transparent, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            NixIconView(icon, tint, size = 20.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = NixType.BodyStrong, color = c.textPrimary)
            Text(hint, style = NixType.Small, color = c.textSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(22.dp).clip(CircleShape).background(if (selected) c.accentWarm else c.surfaceRaised),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) NixIconView(NixIcon.Tick, c.onAccent, size = 14.dp, strokeWidth = 2.4f)
        }
    }
}
