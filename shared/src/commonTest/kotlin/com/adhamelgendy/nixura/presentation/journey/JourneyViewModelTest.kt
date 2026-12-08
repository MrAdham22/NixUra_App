package com.adhamelgendy.nixura.presentation.journey

import androidx.lifecycle.viewModelScope
import com.adhamelgendy.nixura.domain.clock.Clock
import com.adhamelgendy.nixura.domain.model.Habit
import com.adhamelgendy.nixura.domain.model.HabitEvent
import com.adhamelgendy.nixura.domain.model.HabitEventType
import com.adhamelgendy.nixura.domain.model.HabitTracking
import com.adhamelgendy.nixura.domain.model.TrackingSnapshot
import com.adhamelgendy.nixura.domain.notification.NotificationKind
import com.adhamelgendy.nixura.domain.notification.NotificationScheduler
import com.adhamelgendy.nixura.domain.notification.PlannedNotification
import com.adhamelgendy.nixura.domain.reward.FakeQuitHabits
import com.adhamelgendy.nixura.domain.reward.FakeSeenRewards
import com.adhamelgendy.nixura.domain.reward.MomentScreen
import com.adhamelgendy.nixura.domain.reward.ObserveJourneysUseCase
import com.adhamelgendy.nixura.domain.usecase.ObserveActiveHabitTrackingUseCase
import com.adhamelgendy.nixura.domain.usecase.ObserveGoodHabitsUseCase
import com.adhamelgendy.nixura.domain.widget.DAY
import com.adhamelgendy.nixura.domain.widget.FakeGoodHabitRepository
import com.adhamelgendy.nixura.domain.widget.utcDays
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The moments the app plays: since the last visit once, Skip all, and no flood on the first run after the update. */
@OptIn(ExperimentalCoroutinesApi::class)
class JourneyViewModelTest {
    private val days = utcDays()
    private val now = days.epochMillisOf(2026, 12, 7, 10, 0)
    private val clock = object : Clock { override fun nowEpochMillis() = now }

    private class Scheduler : NotificationScheduler {
        val dismissed = mutableListOf<NotificationKind>()
        override fun replaceAll(planned: List<PlannedNotification>) = Unit
        override fun dismissShown(kind: NotificationKind) { dismissed += kind }
    }

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    /** Main (the view model's scope) and the collector run at once on the test's clock. */
    private fun kotlinx.coroutines.test.TestScope.eager() = UnconfinedTestDispatcher(testScheduler).also { Dispatchers.setMain(it) }

    private fun quit(id: Long, start: Long, added: Long = start) = HabitTracking(
        Habit(id, "Smoking", added),
        listOf(HabitEvent(id * 100, id, HabitEventType.TRACKING_START, start)),
        TrackingSnapshot(start, 0, 0),
    )

    private fun viewModel(habits: List<HabitTracking>, seen: FakeSeenRewards, scheduler: Scheduler = Scheduler()): JourneyViewModel {
        val observe = ObserveJourneysUseCase(
            ObserveActiveHabitTrackingUseCase(FakeQuitHabits(habits)),
            ObserveGoodHabitsUseCase(FakeGoodHabitRepository(emptyList())),
            clock, days,
        )
        return JourneyViewModel(observe, seen, days, scheduler)
    }

    @Test fun rewardsSinceTheLastVisitPlayOnceThenSkipAllKeepsThemAll() = runTest {
        val eager = eager()
        // Two habits earned rewards while the app was closed; the user had opened the app before (seen is known).
        val habits = listOf(quit(1, now - 3 * DAY - 3_600_000L), quit(2, now - DAY - 2 * 3_600_000L))
        val seen = FakeSeenRewards(emptySet())
        val scheduler = Scheduler()
        val vm = viewModel(habits, seen, scheduler)
        val collecting = backgroundScope.launch(eager) { vm.uiState.collect {} }
        val screens = vm.uiState.value.screens
        assertEquals(listOf("q1:coin:HILAL", "q2:coin:HILAL", "q1:coin:GHURAR"), screens.flatMap { it.keys })
        assertTrue(screens.all { it is MomentScreen.Single })

        vm.keep(screens.first())
        assertEquals(2, vm.uiState.value.screens.size)
        vm.skipAll()
        assertEquals(emptyList(), vm.uiState.value.screens)
        assertEquals(setOf("q1:coin:HILAL", "q2:coin:HILAL", "q1:coin:GHURAR"), seen.keys)
        assertEquals(listOf(NotificationKind.REWARD), scheduler.dismissed, "played in the app: the shade is cleared")
        collecting.cancel()
        vm.viewModelScope.cancel()

        // Opening the app again (a new instance, as after a restart): nothing plays twice.
        val again = viewModel(habits, seen)
        backgroundScope.launch(eager) { again.uiState.collect {} }
        assertEquals(emptyList(), again.uiState.value.screens)
        again.viewModelScope.cancel()
    }

    @Test fun theFirstRunAfterTheUpdateTakesEverythingEarnedAsSeen() = runTest {
        val eager = eager()
        val seen = FakeSeenRewards(null) // an existing user who never had the rewards screen
        val vm = viewModel(listOf(quit(1, now - 40 * DAY)), seen)
        backgroundScope.launch(eager) { vm.uiState.collect {} }
        assertEquals(emptyList(), vm.uiState.value.screens, "no flood of old moments")
        assertEquals(5, seen.keys!!.size, "the 1, 3, 7, 14 and 30 day coins are remembered as seen")
        vm.viewModelScope.cancel()
    }

    @Test fun addingABackdatedHabitPlaysOneSummary() = runTest {
        val eager = eager()
        val seen = FakeSeenRewards(emptySet())
        val vm = viewModel(listOf(quit(1, now - 7 * DAY, added = now)), seen)
        backgroundScope.launch(eager) { vm.uiState.collect {} }
        val summary = assertIs<MomentScreen.Summary>(vm.uiState.value.screens.single())
        vm.keep(summary)
        assertEquals(3, seen.keys!!.size, "keeping the summary keeps all three")
        vm.viewModelScope.cancel()
    }
}
