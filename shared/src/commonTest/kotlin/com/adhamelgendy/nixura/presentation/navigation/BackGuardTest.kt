package com.adhamelgendy.nixura.presentation.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BackGuardTest {
    private fun onForm(): Navigator = Navigator().apply { selectTab(Route.Events); push(Route.EventForm(7)) }

    @Test
    fun guardedUserBackKeepsTheScreen() {
        val nav = onForm()
        var asked = 0
        nav.setBackGuard { asked++ }
        assertTrue(nav.userBack())
        assertEquals(1, asked)
        assertEquals(Route.EventForm(7), nav.current)
    }

    @Test
    fun backNeverAsksTheGuard() {
        val nav = onForm()
        var asked = false
        nav.setBackGuard { asked = true }
        assertTrue(nav.back())
        assertEquals(false, asked)
        assertEquals(Route.Events, nav.current)
    }

    @Test
    fun clearingAnotherGuardKeepsThisOne() {
        val nav = onForm()
        var asked = 0
        val mine: () -> Unit = { asked++ }
        nav.setBackGuard(mine)
        nav.clearBackGuard { }
        nav.userBack()
        assertEquals(1, asked)
        nav.clearBackGuard(mine)
        assertTrue(nav.userBack())
        assertEquals(Route.Events, nav.current)
    }
}
