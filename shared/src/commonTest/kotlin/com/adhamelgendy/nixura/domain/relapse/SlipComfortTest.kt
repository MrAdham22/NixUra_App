package com.adhamelgendy.nixura.domain.relapse

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class SlipComfortTest {
    private val usual = SlipFacts(endedStreak = 2.days, best = 5.days, earlierRelapses = 2, lastSevenDays = 1)

    @Test
    fun everyLineHasAUniqueIdAndBothLanguages() {
        val all = SlipComfort.all
        assertEquals(all.size, all.map { it.id }.toSet().size, "ids are unique")
        all.forEach { e ->
            listOf(e.en.first, e.en.second, e.ar.first, e.ar.second).forEach { assertTrue(it.isNotBlank(), e.id) }
            assertNotEquals(e.en.second, e.ar.second, "${e.id} is translated")
        }
    }

    @Test
    fun theSituationFollowsTheNumbers() {
        assertEquals(SlipSituation.FIRST, usual.copy(earlierRelapses = 0).situation)
        assertEquals(SlipSituation.FREQUENT, usual.copy(lastSevenDays = 3).situation)
        assertEquals(SlipSituation.AFTER_LONG_STREAK, usual.copy(endedStreak = 9.days).situation)
        assertEquals(SlipSituation.USUAL, usual.situation)
    }

    @Test
    fun aLineIsNotRepeatedWhileAnUnseenOneFits() {
        // Show the "sad" lines one after another: each is new until all were seen.
        val history = mutableListOf<String>()
        val seen = (1..3).map {
            SlipComfort.pick(usual, SlipFeeling.SAD, history, arabic = false, random = Random(it)).also { line -> history.add(0, line.id) }.id
        }
        assertEquals(3, seen.toSet().size)
        // All three seen: the one seen longest ago comes back first.
        assertEquals(seen.first(), SlipComfort.pick(usual, SlipFeeling.SAD, history, arabic = false, random = Random(9)).id)
    }

    @Test
    fun aRunOfSlipsDoesNotRepeatAcrossTheGeneralPool() {
        var history = emptyList<String>()
        val ids = (1..10).map { n ->
            SlipComfort.pick(usual, null, history, arabic = false, random = Random(n)).id.also { history = ComfortHistory.add(history, it) }
        }
        assertEquals(10, ids.toSet().size, "ten slips, ten different lines")
    }

    @Test
    fun aFeelingBringsItsOwnWordsAndHopelessAlwaysPointsToHelp() {
        SlipFeeling.entries.forEach { feeling ->
            val line = SlipComfort.pick(usual, feeling, emptyList(), arabic = false, random = Random(1))
            assertTrue(line.id.isNotEmpty())
        }
        repeat(5) { n ->
            val hopeless = SlipComfort.pick(usual, SlipFeeling.HOPELESS, emptyList(), arabic = false, random = Random(n))
            assertTrue("emergency" in hopeless.body, hopeless.body)
            val arabic = SlipComfort.pick(usual, SlipFeeling.HOPELESS, emptyList(), arabic = true, random = Random(n))
            assertTrue("الطوارئ" in arabic.body, arabic.body)
        }
    }

    @Test
    fun theSituationShapesTheLineWhenNoFeelingIsPicked() {
        val frequent = usual.copy(lastSevenDays = 4)
        val fitting = (1..30).map { SlipComfort.pick(frequent, null, emptyList(), arabic = false, random = Random(it)).id }.toSet()
        assertTrue(fitting.any { it.startsWith("r") }, "the pattern lines can show")
        assertTrue(fitting.none { it.startsWith("f") || it.startsWith("l") }, "no first-slip or long-streak lines")
    }

    @Test
    fun thePersonalLineUsesTheUsersOwnNumbers() {
        assertEquals(
            "You stayed clear for 2 days, and your best is 5 days. Both are yours, and one slip doesn't erase them.",
            SlipComfort.personalLine(usual, arabic = false),
        )
        assertEquals("You stayed clear for 5 days, your best yet. That stays in your history.", SlipComfort.personalLine(usual.copy(endedStreak = 5.days), arabic = false))
        assertTrue("fresh start" in SlipComfort.personalLine(usual.copy(endedStreak = 20.minutes), arabic = false))
        assertTrue("يومان" in SlipComfort.personalLine(usual, arabic = true))
        assertTrue("3 ساعات" in SlipComfort.personalLine(usual.copy(endedStreak = 3.hours, best = 3.hours), arabic = true))
    }

    @Test
    fun theMorningNoteIsPrivateAndVaries() {
        val notes = (0L..20L).map { SlipComfort.morningNote(seed = it, arabic = false) }
        assertTrue(notes.map { it.id }.toSet().size > 2, "it varies from day to day")
        notes.forEach { n ->
            val text = (n.title + " " + n.body).lowercase()
            assertTrue(listOf("slip", "relapse", "habit", "smok").none { it in text }, text)
        }
    }

    @Test
    fun theHistoryKeepsTheNewestFirstWithoutDuplicates() {
        val h = ComfortHistory.add(ComfortHistory.add(ComfortHistory.add(emptyList(), "a"), "b"), "a")
        assertEquals(listOf("a", "b"), h)
        val full = (1..40).fold(emptyList<String>()) { acc, n -> ComfortHistory.add(acc, "x$n") }
        assertEquals(ComfortHistory.KEEP, full.size)
        assertEquals("x40", full.first())
    }
}
