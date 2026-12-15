package com.adhamelgendy.nixura.presentation.screen

import kotlin.test.Test
import kotlin.test.assertEquals

class CoachRevealTest {

    @Test
    fun wordEndsMarkTheIndexAfterEachWord() {
        assertEquals(listOf(5, 11), wordEnds("Hello world"))
        assertEquals(listOf(5, 12), wordEnds("  two  words \n"), "spaces and new lines around words are skipped")
        assertEquals(emptyList(), wordEnds("   "))
        assertEquals(listOf(2, 8), wordEnds("52 hours"))
    }

    @Test
    fun arabicIsSplitOnSpacesToo() {
        assertEquals(listOf(4, 9), wordEnds("أحسن صنعا"))
    }

    @Test
    fun revealTimeIsShortAndCapped() {
        assertEquals(300, revealMillis(2), "a short reply still takes a moment")
        assertEquals(800, revealMillis(20))
        assertEquals(1_600, revealMillis(200), "a long reply never takes more than 1.6 s")
    }
}
