package com.adhamelgendy.nixura.domain.reminder

import com.adhamelgendy.nixura.domain.model.GoodHabit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What a voice note says about reminders becomes the closest setting the reminders sheet has. */
class SpokenReminderMapperTest {
    private fun map(r: SpokenReminder) = SpokenReminderMapper.settingsFor(r)
    private fun h(hour: Int, minute: Int = 0) = hour * 60 + minute

    @Test
    fun everyThreeHoursDuringTheDayRemindsFiveTimesFromNineToNine() {
        // "Kidney medicine 5 times a day, remind me every 3 hours during the day"
        val settings = map(SpokenReminder(everyHours = 3, fromMinutes = h(9), untilMinutes = h(21)))!!
        assertEquals(HabitReminderSettings(enabled = true, windowStartMinutes = h(9), windowEndMinutes = h(21), intervalMinutes = 180), settings)

        val habit = GoodHabit(1, "Kidney medicine", dailyTarget = 5, createdAtEpochMillis = 0, reminder = settings)
        val slots = HabitReminderRules.repeatingSlots(HabitReminderRules.windowOf(habit), HabitReminderRules.intervalOf(habit))
        assertEquals(listOf(h(9), h(12), h(15), h(18), h(21)), slots)
        assertNull(HabitReminderRules.tooFewFit(habit), "all 5 doses fit in the window")
    }

    @Test
    fun anIntervalAloneKeepsTheDefaultWindow() {
        assertEquals(HabitReminderSettings(enabled = true, intervalMinutes = 120), map(SpokenReminder(everyHours = 2)))
        assertEquals(720, map(SpokenReminder(everyHours = 30))!!.intervalMinutes, "kept to the sheet's 12 h at most")
    }

    @Test
    fun fiveTimesADaySplitsTheDayWindow() {
        // 9:00 to 21:00 is 12 h: 5 reminders fit every 3 h.
        assertEquals(HabitReminderSettings(enabled = true, intervalMinutes = 180), map(SpokenReminder(timesADay = 5)))
        // 4 reminders between 8:00 and 18:00 (10 h): every 3 h, rounded down so all 4 fit.
        assertEquals(180, map(SpokenReminder(timesADay = 4, fromMinutes = h(8), untilMinutes = h(18)))!!.intervalMinutes)
        assertEquals(720, map(SpokenReminder(timesADay = 1))!!.intervalMinutes)
    }

    @Test
    fun specificTimesBecomeAWindowFromTheFirstToTheLast() {
        // "at 8am and 8pm": from 8:00 to 20:00, every 12 h, so 8:00 and 20:00.
        assertEquals(
            HabitReminderSettings(enabled = true, windowStartMinutes = h(8), windowEndMinutes = h(20), intervalMinutes = 720),
            map(SpokenReminder(atMinutes = listOf(h(20), h(8)))),
        )
        // Uneven times: the closest even spacing (8, 13, 20 -> every 6 h).
        assertEquals(360, map(SpokenReminder(atMinutes = listOf(h(8), h(13), h(20))))!!.intervalMinutes)
        // One time: a 2 h window starting then, once a day.
        assertEquals(
            HabitReminderSettings(enabled = true, windowStartMinutes = h(7, 30), windowEndMinutes = h(9, 30), intervalMinutes = 720),
            map(SpokenReminder(atMinutes = listOf(h(7, 30)))),
        )
    }

    @Test
    fun windowsAreKeptValid() {
        // "From 8 to 9" is shorter than the sheet allows: it grows to 2 h.
        assertEquals(h(10), map(SpokenReminder(fromMinutes = h(8), untilMinutes = h(9)))!!.windowEndMinutes)
        // Only an end: the start stays the default 9:00.
        assertEquals(HabitReminderSettings(enabled = true, windowStartMinutes = h(9), windowEndMinutes = h(17)), map(SpokenReminder(untilMinutes = h(17))))
        // Evening across midnight is fine.
        assertEquals(h(1), map(SpokenReminder(fromMinutes = h(20), untilMinutes = h(1)))!!.windowEndMinutes)
    }

    @Test
    fun nothingSaidKeepsTheDefaults() {
        assertNull(map(SpokenReminder()))
        assertNull(map(SpokenReminder(fromMinutes = -5, atMinutes = listOf(5000), timesADay = 0)))
    }
}
