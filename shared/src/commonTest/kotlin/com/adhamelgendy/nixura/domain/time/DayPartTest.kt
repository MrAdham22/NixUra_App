package com.adhamelgendy.nixura.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals

class DayPartTest {

    @Test fun eachHourFallsInItsPart() {
        assertEquals(DayPart.NIGHT, DayPart.ofHour(0))
        assertEquals(DayPart.NIGHT, DayPart.ofHour(1))
        assertEquals(DayPart.NIGHT, DayPart.ofHour(4))
        assertEquals(DayPart.MORNING, DayPart.ofHour(5))
        assertEquals(DayPart.MORNING, DayPart.ofHour(11))
        assertEquals(DayPart.AFTERNOON, DayPart.ofHour(12))
        assertEquals(DayPart.AFTERNOON, DayPart.ofHour(17))
        assertEquals(DayPart.EVENING, DayPart.ofHour(18))
        assertEquals(DayPart.EVENING, DayPart.ofHour(23))
    }

    @Test fun hoursOutsideTheDayWrapAround() {
        assertEquals(DayPart.NIGHT, DayPart.ofHour(24))
        assertEquals(DayPart.EVENING, DayPart.ofHour(-1))
    }
}
