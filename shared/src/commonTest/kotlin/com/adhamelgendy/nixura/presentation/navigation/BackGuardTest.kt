package com.adhamelgendy.nixura.presentation.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BackGuardTest {
    private fun onForm(): Navigator = Navigator().apply { selectTab(Route.Events); push(Route.EventForm(7)) }

    @Test
    fun guardThatHandlesBackKeepsTheScreen() {
        val nav = onForm()
        var asked = 0
        nav.guardBack(Route.EventForm(7)) { asked++; true }
        assertTrue(nav.back())
        assertEquals(1, asked)
        assertEquals(Route.EventForm(7), nav.current)
    }

    @Test
    fun guardThatLetsGoLeaves() {
        val nav = onForm()
        nav.guardBack(Route.EventForm(7)) { false }
        assertTrue(nav.back())
        assertEquals(Route.Events, nav.current)
    }

    @Test
    fun backPastGuardNeverAsks() {
        val nav = onForm()
        var asked = false
        nav.guardBack(Route.EventForm(7)) { asked = true; true }
        assertTrue(nav.backPastGuard())
        assertEquals(Route.Events, nav.current)
        assertEquals(false, asked)
    }

    @Test
    fun guardOfAScreenNotOnTopIsIgnored() {
        val nav = onForm()
        var asked = false
        nav.guardBack(Route.EventForm(7)) { asked = true; true }
        nav.push(Route.Settings)
        nav.back()
        assertEquals(false, asked)
        assertEquals(Route.EventForm(7), nav.current)
    }

    @Test
    fun releasedGuardIsGoneButOnlyForItsOwnRoute() {
        val nav = onForm()
        nav.guardBack(Route.EventForm(7)) { true }
        nav.releaseBack(Route.EventForm(8)) // someone else's release keeps this guard
        assertTrue(nav.back())
        assertEquals(Route.EventForm(7), nav.current)
        nav.releaseBack(Route.EventForm(7))
        nav.back()
        assertEquals(Route.Events, nav.current)
    }
}
