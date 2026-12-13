package com.zulfiqaresports.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationStackTest {
    @Test fun pushAndPopPreserveThePreviousRoute() {
        val stack = NavigationStack.start("HOME").push("RECORDS").push("RECORD_EDITOR")
        assertEquals("RECORD_EDITOR", stack.current)
        assertEquals("RECORDS", stack.pop().current)
        assertEquals("HOME", stack.pop().pop().current)
    }

    @Test fun selectingBottomTabClearsChildHistory() {
        val stack = NavigationStack.start("HOME").push("RECORDS").push("RECORD_EDITOR")
        val selected = stack.selectRoot("PLAYERS")
        assertEquals(listOf("PLAYERS"), selected.destinations)
    }

    @Test fun replaceCurrentDoesNotAddAnExtraBackStep() {
        val stack = NavigationStack.start("RECORDS").push("NEW_RECORD").replaceCurrent("RECORD_EDITOR")
        assertEquals(listOf("RECORDS", "RECORD_EDITOR"), stack.destinations)
        assertEquals("RECORDS", stack.pop().current)
    }

    @Test fun rootSelectionFindsTheLastRootBehindDetailPages() {
        val stack = NavigationStack.start("HOME").push("RECORDS").push("RECORD_EDITOR")
        assertEquals("RECORDS", stack.rootSelection(setOf("HOME", "RECORDS", "PLAYERS", "RESULTS", "MORE")))
    }

    @Test fun returnToExistingDestinationTruncatesForwardHistory() {
        val stack = NavigationStack.start("HOME").push("RECORDS").push("RECORD_EDITOR").push("RECORD_REVIEW")
        assertEquals(listOf("HOME", "RECORDS"), stack.returnTo("RECORDS").destinations)
    }
}
