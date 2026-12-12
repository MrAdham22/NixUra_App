package com.adhamelgendy.nixura.domain.time

/** The four parts of a local day, for greetings: night 00:00-04:59, morning 05:00-11:59, afternoon 12:00-17:59, evening 18:00-23:59. */
enum class DayPart {
    NIGHT, MORNING, AFTERNOON, EVENING;

    companion object {
        fun ofHour(hour: Int): DayPart = when (hour.mod(24)) {
            in 0..4 -> NIGHT
            in 5..11 -> MORNING
            in 12..17 -> AFTERNOON
            else -> EVENING
        }
    }
}
