package com.adhamelgendy.nixura.domain.recognition

import com.adhamelgendy.nixura.domain.coach.catalog.SubstanceCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class HabitMatcherCacheTest {
    private val matcher = HabitMatcher(SubstanceCatalog.categories)

    @Test
    fun sameTextIsMatchedOnce() {
        val first = matcher.outcome("Smoking cigarettes")
        assertSame(first, matcher.outcome("Smoking cigarettes"))
    }

    @Test
    fun resultsStayRightAfterTheCacheFillsUp() {
        val before = matcher.outcome("vaping")
        repeat(600) { matcher.outcome("habit number $it") } // more texts than the cache keeps
        val after = matcher.outcome("vaping")
        assertEquals(before.category?.category?.id, after.category?.category?.id)
        assertEquals(before.category?.confidence, after.category?.confidence)
    }
}
