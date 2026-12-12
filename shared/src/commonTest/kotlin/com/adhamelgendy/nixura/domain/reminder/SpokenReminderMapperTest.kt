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

    private fun times(vararg m: Int) = HabitReminderSettings(enabled = true, timesMinutes = m.toList())

    @Test
    fun nTimesADayBecomesSetTimesSpreadOverTheDay() {
        // "Medicine, remind me 4 times a day": 9 AM, 1 PM, 5 PM, 9 PM.
        assertEquals(times(h(9), h(13), h(17), h(21)), map(SpokenReminder(timesADay = 4)))
        assertEquals(times(h(9), h(12), h(15), h(18), h(21)), map(SpokenReminder(timesADay = 5)))
        // Uneven spacing rounds to 5 minutes: 8 in 12 h is every 1 h 42 m 51 s.
        assertEquals(8, map(SpokenReminder(timesADay = 8))!!.timesMinutes.size)
        assertEquals(listOf(h(9)), map(SpokenReminder(timesADay = 1))!!.timesMinutes)
        // More than 12 a day is kept to 12, never dropped to the defaults.
        assertEquals(12, map(SpokenReminder(timesADay = 30))!!.timesMinutes.size)
    }

    @Test
    fun nTimesADayUsesTheHoursSaid() {
        assertEquals(times(h(8), h(11, 20), h(14, 40), h(18)), map(SpokenReminder(timesADay = 4, fromMinutes = h(8), untilMinutes = h(18))))
        // Across midnight: 20:00 to 02:00, 3 times = 20:00, 23:00 and 02:00.
        assertEquals(times(h(2), h(20), h(23)), map(SpokenReminder(timesADay = 3, fromMinutes = h(20), untilMinutes = h(2))))
    }

    @Test
    fun anIntervalWithACountStaysAnInterval() {
        // "Every 3 hours, 4 times a day": the interval was said, so it wins.
        assertEquals(180, map(SpokenReminder(everyHours = 3, timesADay = 4))!!.intervalMinutes)
    }

    @Test
    fun timesSaidBecomeExactlyThoseSetTimes() {
        // "At 3, 6 and 8" (the AI reads bare hours as PM): 3 PM, 6 PM, 8 PM, none lost.
        assertEquals(times(h(15), h(18), h(20)), map(SpokenReminder(atMinutes = listOf(h(20), h(15), h(18)))))
        assertEquals(times(h(7, 30)), map(SpokenReminder(atMinutes = listOf(h(7, 30)))))
        // Times win over a count or an interval said with them; repeats and impossible times are dropped.
        assertEquals(times(h(8), h(20)), map(SpokenReminder(everyHours = 2, timesADay = 5, atMinutes = listOf(h(8), h(8), 5000, h(20)))))
    }

    @Test
    fun setTimesDriveTheHabitAndSkipTheTooFewHint() {
        val habit = GoodHabit(1, "Medicine", dailyTarget = 4, createdAtEpochMillis = 0, reminder = map(SpokenReminder(timesADay = 4))!!)
        assertEquals(listOf(h(9), h(13), h(17), h(21)), HabitReminderRules.setTimesOf(habit))
        assertNull(HabitReminderRules.tooFewFit(habit))
        // Water with set times follows them; without, it keeps its pacing.
        val water = habit.copy(theme = com.adhamelgendy.nixura.domain.theme.HabitTheme.WATER)
        assertEquals(ReminderStrategy.DAILY_TIME, HabitReminderRules.strategyOf(water))
        assertEquals(4, HabitReminderRules.setTimesOf(water).size)
        assertEquals(ReminderStrategy.WATER, HabitReminderRules.strategyOf(water.copy(reminder = HabitReminderSettings())))
        // Prayer follows the prayers: set times never apply.
        val prayer = habit.copy(theme = com.adhamelgendy.nixura.domain.theme.HabitTheme.PRAYER, dailyTarget = 5)
        assertEquals(emptyList(), HabitReminderRules.setTimesOf(prayer))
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
