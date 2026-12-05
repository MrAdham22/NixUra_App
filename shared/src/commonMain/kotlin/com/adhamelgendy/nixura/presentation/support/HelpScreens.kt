package com.adhamelgendy.nixura.presentation.support

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.adhamelgendy.nixura.domain.guide.HelpSearch
import com.adhamelgendy.nixura.presentation.appearance.StreakColorMapper
import com.adhamelgendy.nixura.presentation.components.NixButton
import com.adhamelgendy.nixura.presentation.components.NixButtonStyle
import com.adhamelgendy.nixura.presentation.components.NixCard
import com.adhamelgendy.nixura.presentation.components.NixIcon
import com.adhamelgendy.nixura.presentation.components.NixIconView
import com.adhamelgendy.nixura.presentation.components.NixTextField
import com.adhamelgendy.nixura.presentation.components.SectionLabel
import com.adhamelgendy.nixura.presentation.components.SubScreen
import com.adhamelgendy.nixura.presentation.components.Text
import com.adhamelgendy.nixura.presentation.components.pressable
import com.adhamelgendy.nixura.presentation.guide.GuideTarget
import com.adhamelgendy.nixura.presentation.guide.GuideViewModel
import com.adhamelgendy.nixura.presentation.guide.tipIdsFor
import com.adhamelgendy.nixura.presentation.navigation.Navigator
import com.adhamelgendy.nixura.presentation.navigation.Route
import com.adhamelgendy.nixura.presentation.settings.SettingsViewModel
import com.adhamelgendy.nixura.presentation.strings.HelpTopicId
import com.adhamelgendy.nixura.presentation.strings.HelpTopicText
import com.adhamelgendy.nixura.presentation.strings.LocalStrings
import com.adhamelgendy.nixura.presentation.strings.Strings
import com.adhamelgendy.nixura.presentation.theme.Nix
import com.adhamelgendy.nixura.presentation.theme.NixType
import kotlin.time.Duration.Companion.days
import org.koin.compose.viewmodel.koinViewModel

/** Where a topic's button goes: replay that screen's tips there ("Show me"), or open the settings it is about. */
private sealed interface TopicAction {
    data class ShowMe(val tab: Route.Tab, val targets: Set<GuideTarget>) : TopicAction
    data class Open(val route: Route) : TopicAction
}

private fun iconOf(id: HelpTopicId): NixIcon = when (id) {
    HelpTopicId.QUIT -> NixIcon.Shield
    HelpTopicId.BUILD -> NixIcon.CircleCheck
    HelpTopicId.EVENTS -> NixIcon.Calendar
    HelpTopicId.HOME -> NixIcon.Home
    HelpTopicId.SAY_IT -> NixIcon.Mic
    HelpTopicId.COACH -> NixIcon.Sparkle
    HelpTopicId.REWARDS -> NixIcon.Moon
    HelpTopicId.NOTIFICATIONS -> NixIcon.Bell
    HelpTopicId.WIDGETS -> NixIcon.Phone
    HelpTopicId.ACCOUNT -> NixIcon.Lock
    HelpTopicId.LANGUAGE -> NixIcon.Globe
}

private fun actionOf(id: HelpTopicId): TopicAction = when (id) {
    HelpTopicId.QUIT -> TopicAction.ShowMe(Route.BadHabits, setOf(GuideTarget.QuitCard, GuideTarget.Timeline))
    HelpTopicId.BUILD -> TopicAction.ShowMe(Route.GoodHabits, setOf(GuideTarget.GoodCard, GuideTarget.Calendar))
    HelpTopicId.EVENTS -> TopicAction.ShowMe(Route.Events, setOf(GuideTarget.EventCard))
    HelpTopicId.HOME -> TopicAction.ShowMe(Route.Home, setOf(GuideTarget.Progress, GuideTarget.ProfileScores))
    HelpTopicId.SAY_IT -> TopicAction.ShowMe(Route.Home, setOf(GuideTarget.Voice))
    HelpTopicId.COACH -> TopicAction.ShowMe(Route.Coach, setOf(GuideTarget.CoachHeader))
    HelpTopicId.REWARDS -> TopicAction.Open(Route.Journey())
    HelpTopicId.NOTIFICATIONS, HelpTopicId.LANGUAGE -> TopicAction.Open(Route.Settings)
    HelpTopicId.WIDGETS -> TopicAction.ShowMe(Route.BadHabits, emptySet())
    HelpTopicId.ACCOUNT -> TopicAction.Open(Route.Account)
}

private fun HelpTopicText.searchTexts(): List<String> = listOf(title, summary, keywords) + sections.flatMap { listOf(it.heading, it.body) }

/**
 * "How NixUra works": every part of the app as a short topic, a search over topics and quick answers, and ways to
 * see the intro, the screen tips and the "Getting started" card again. Reached from Settings, the account sheet,
 * the ? in the top bar and the "Need help?" launcher shortcut.
 */
@Composable
fun HelpScreen(navigator: Navigator) {
    val s = LocalStrings.current
    val c = Nix.colors
    val guide: GuideViewModel = koinViewModel()
    val settings: SettingsViewModel = koinViewModel()
    var query by rememberSaveable { mutableStateOf("") }
    var open by rememberSaveable { mutableStateOf(-1) }
    var tipsReset by remember { mutableStateOf(false) }
    val topics = s.helpTopics.filter { HelpSearch.matches(query, it.searchTexts()) }
    val faq = s.helpFaq.withIndex().filter { HelpSearch.matches(query, listOf(it.value.question, it.value.answer)) }

    SubScreen(title = s.helpTitle, onBack = { navigator.back() }) {
        Text(s.helpIntro, style = NixType.Body, color = c.textSecondary)
        NixTextField(query, { query = it }, placeholder = s.helpSearchPlaceholder, maxLength = 60)

        if (topics.isEmpty() && faq.isEmpty()) {
            Text(s.helpNoResults, style = NixType.Body, color = c.textMuted)
        }
        if (topics.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                topics.forEach { topic -> TopicRow(topic) { navigator.push(Route.HelpTopic(topic.id)) } }
            }
        }
        if (faq.isNotEmpty()) {
            SectionLabel(s.helpQuickAnswers)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                faq.forEach { (index, item) ->
                    FaqCard(item, expanded = open == index, onToggle = { open = if (open == index) -1 else index })
                }
            }
        }

        if (query.isBlank()) {
            SectionLabel(s.helpSeeAgain)
            NixCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                AgainRow(NixIcon.Reset, s.helpReplayIntro) {
                    settings.onReplayGuide()
                    navigator.popToTab()
                }
                AgainRow(NixIcon.Sparkle, if (tipsReset) s.helpTipsReset else s.helpShowTipsAgain) {
                    guide.onShowTipsAgain(emptyList())
                    tipsReset = true
                }
                AgainRow(NixIcon.Tick, s.helpShowChecklist) {
                    guide.onHideChecklist(false)
                    navigator.selectTab(Route.Home)
                }
            }
        }

        NixCard(Modifier.fillMaxWidth()) {
            Text(s.helpStillStuck, style = NixType.Heading, color = c.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(s.helpStillStuckBody, style = NixType.Body, color = c.textSecondary)
            Spacer(Modifier.height(14.dp))
            NixButton(s.helpReport, { navigator.push(Route.ReportBug) }, Modifier.fillMaxWidth(), style = NixButtonStyle.Secondary, icon = NixIcon.Mail)
        }
    }
}

@Composable
private fun TopicRow(topic: HelpTopicText, onClick: () -> Unit) {
    val c = Nix.colors
    NixCard(Modifier.fillMaxWidth(), onClick = onClick, padding = PaddingValues(horizontal = 14.dp, vertical = 12.dp), shapeRadius = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(c.accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                NixIconView(iconOf(topic.id), c.accent, size = 20.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(topic.title, style = NixType.BodyStrong, color = c.textPrimary)
                Text(topic.summary, style = NixType.Small, color = c.textSecondary)
            }
            Spacer(Modifier.width(8.dp))
            NixIconView(NixIcon.Chevron, c.textMuted, size = 16.dp)
        }
    }
}

@Composable
private fun AgainRow(icon: NixIcon, label: String, onClick: () -> Unit) {
    val c = Nix.colors
    Row(
        Modifier.fillMaxWidth().pressable(pressedScale = 0.98f, onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NixIconView(icon, c.accentWarm, size = 18.dp)
        Spacer(Modifier.width(12.dp))
        Text(label, style = NixType.Body, color = c.textPrimary, modifier = Modifier.weight(1f))
    }
}

/** One topic: short sections, a picture where it helps, and a button to see it in the real app. */
@Composable
fun HelpTopicScreen(id: HelpTopicId, navigator: Navigator) {
    val s = LocalStrings.current
    val c = Nix.colors
    val guide: GuideViewModel = koinViewModel()
    val topic = s.helpTopics.firstOrNull { it.id == id } ?: return
    SubScreen(title = topic.title, onBack = { navigator.back() }) {
        Text(topic.summary, style = NixType.Body, color = c.textSecondary)
        if (id == HelpTopicId.QUIT) StageStrip(s)
        if (id == HelpTopicId.REWARDS) com.adhamelgendy.nixura.presentation.guide.RewardsTeaser()
        topic.sections.forEach { section ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(section.heading, style = NixType.Heading, color = c.textPrimary)
                Text(section.body, style = NixType.Body, color = c.textSecondary)
            }
        }
        when (val action = actionOf(id)) {
            is TopicAction.ShowMe -> if (action.targets.isNotEmpty()) NixButton(
                s.helpShowMe,
                {
                    guide.onShowTipsAgain(tipIdsFor(action.targets))
                    navigator.selectTab(action.tab)
                },
                Modifier.fillMaxWidth(),
            )
            is TopicAction.Open -> NixButton(
                when (action.route) {
                    Route.Account -> s.helpOpenAccount
                    is Route.Journey -> s.helpOpenRewards
                    else -> s.helpOpenSettings
                },
                { navigator.push(action.route) },
                Modifier.fillMaxWidth(),
                style = NixButtonStyle.Secondary,
            )
        }
    }
}

/** The six colour stages of a quit card, in the real streak colours, with their days under them. */
@Composable
private fun StageStrip(s: Strings) {
    val mapper = remember { StreakColorMapper() }
    val days = listOf(0, 1, 3, 7, 14, 30)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            days.forEach { d ->
                Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(10.dp)).background(mapper.cardBackgroundForActiveStreak(d.days)))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            days.forEach { d ->
                Text(
                    if (d == 0) s.helpStageStart else s.daysCount(d), style = NixType.Smaller, color = Nix.colors.textMuted,
                    modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}
