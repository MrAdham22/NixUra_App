package com.adhamelgendy.nixura.domain.guide

import com.adhamelgendy.nixura.data.local.dao.PreferenceDao
import com.adhamelgendy.nixura.data.local.entity.PreferenceEntity
import com.adhamelgendy.nixura.data.repository.GuideRepositoryImpl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GettingStartedTest {
    private val none = GettingStarted.Facts(hasQuitHabit = false, hasEvent = false, anyGoodHabitLogged = false)

    @Test fun quittingLeadsAndPlatformRowsAreOptional() {
        val all = GettingStarted.steps(widgetsAvailable = true, voiceAvailable = true)
        assertEquals(GettingStartedStep.QUIT, all.first())
        assertEquals(GettingStartedStep.entries, all)
        val phone = GettingStarted.steps(widgetsAvailable = false, voiceAvailable = false)
        assertFalse(GettingStartedStep.HOME_WIDGET in phone)
        assertFalse(GettingStartedStep.SAY_IT in phone)
    }

    @Test fun dataProvesOnlyWhatItCan() {
        val proven = GettingStarted.provenByData(GettingStarted.Facts(hasQuitHabit = true, hasEvent = true, anyGoodHabitLogged = true))
        assertEquals(setOf(GettingStartedStep.QUIT, GettingStartedStep.EVENT, GettingStartedStep.LOG_GOOD), proven)
        assertTrue(GettingStarted.provenByData(none).isEmpty())
    }

    @Test fun savedStepsStayTickedAfterTheDataIsGone() {
        val progress = GuideProgress(doneSteps = setOf(GettingStartedStep.QUIT))
        assertTrue(GettingStartedStep.QUIT in GettingStarted.done(progress, none))
    }

    @Test fun cardLeavesWhenHiddenOrFinished() {
        val steps = GettingStarted.steps(widgetsAvailable = false, voiceAvailable = false)
        assertTrue(GettingStarted.isVisible(GuideProgress(), none, steps))
        assertFalse(GettingStarted.isVisible(GuideProgress(checklistHidden = true), none, steps))
        assertFalse(GettingStarted.isVisible(GuideProgress(doneSteps = steps.toSet()), none, steps))
        // A row that this phone does not show (the widget) never keeps the card open.
        assertFalse(GettingStarted.isVisible(GuideProgress(doneSteps = steps.toSet() - GettingStartedStep.HOME_WIDGET), none, steps))
    }
}

class TipQueueTest {
    private data class Tip(val id: String, val onScreen: Boolean)

    @Test fun firstUnseenTipThatIsOnScreen() {
        val tips = listOf(Tip("a", true), Tip("b", false), Tip("c", true))
        assertEquals("a", TipQueue.next(tips, { it.id }, emptySet()) { it.onScreen }?.id)
        assertEquals("c", TipQueue.next(tips, { it.id }, setOf("a")) { it.onScreen }?.id)
        assertNull(TipQueue.next(tips, { it.id }, setOf("a", "c")) { it.onScreen })
    }
}

class HelpSearchTest {
    @Test fun everyWordMustMatchAnyCase() {
        val texts = listOf("Quitting a habit", "The live counter and slips")
        assertTrue(HelpSearch.matches("", texts))
        assertTrue(HelpSearch.matches("SLIP counter", texts))
        assertFalse(HelpSearch.matches("slip widget", texts))
    }

    @Test fun arabicLettersPeopleMixUpStillMatch() {
        val texts = listOf("إخفاء الاسم خارج التطبيق", "الصلاة")
        assertTrue(HelpSearch.matches("اخفاء", texts))
        assertTrue(HelpSearch.matches("صلاه", texts))
        assertTrue(HelpSearch.matches("الصَّلاة", texts))
    }
}

class GuideRepositoryTest {
    private class Prefs : PreferenceDao {
        val rows = MutableStateFlow<Map<String, String>>(emptyMap())
        override fun observeAll(): Flow<List<PreferenceEntity>> = rows.map { m -> m.map { PreferenceEntity(it.key, it.value) } }
        override suspend fun getAll(): List<PreferenceEntity> = rows.value.map { PreferenceEntity(it.key, it.value) }
        override suspend fun upsertAll(items: List<PreferenceEntity>) { rows.value = rows.value + items.associate { it.key to it.value } }
        override suspend fun delete(key: String) { rows.value = rows.value - key }
    }

    @Test fun storesTipsStepsAndHiding() = runTest {
        val repo = GuideRepositoryImpl(Prefs())
        assertEquals(GuideProgress(), repo.observe().first())
        repo.markTipSeen("home.scores")
        repo.markTipSeen("quit.card")
        repo.markStepDone(GettingStartedStep.COACH)
        repo.setChecklistHidden(true)
        val saved = repo.observe().first()
        assertEquals(setOf("home.scores", "quit.card"), saved.seenTips)
        assertEquals(setOf(GettingStartedStep.COACH), saved.doneSteps)
        assertTrue(saved.checklistHidden)

        repo.forgetTips(listOf("quit.card"))
        assertEquals(setOf("home.scores"), repo.observe().first().seenTips)
        repo.forgetTips(emptyList())
        assertTrue(repo.observe().first().seenTips.isEmpty())
    }
}
