package com.adhamelgendy.nixura.presentation.journey

import kotlin.test.Test
import kotlin.test.assertEquals

class RewardArtBitmapsTest {
    @Test
    fun decodesNeverSmallerThanDrawn() {
        // 1024 px pictures: the 168 dp earned moment at 2.75x (462 px) needs 512, a 60 dp coin (165 px) 256.
        assertEquals(2, sampleSizeFor(1024, 462))
        assertEquals(4, sampleSizeFor(1024, 165))
        assertEquals(8, sampleSizeFor(1024, 99)) // 36 dp at 2.75x
        assertEquals(4, sampleSizeFor(1024, 256)) // exactly a step: 256 px is enough
        assertEquals(2, sampleSizeFor(1024, 257))
    }

    @Test
    fun fullSizeWhenDrawnLargeOrUnknown() {
        assertEquals(1, sampleSizeFor(1024, 588)) // 168 dp at 3.5x
        assertEquals(1, sampleSizeFor(1024, 2000))
        assertEquals(1, sampleSizeFor(1024, 0))
    }
}
