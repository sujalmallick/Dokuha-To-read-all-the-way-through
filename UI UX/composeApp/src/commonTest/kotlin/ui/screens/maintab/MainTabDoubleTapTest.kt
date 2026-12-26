package ui.screens.maintab

import ui.components.PanelTab
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MainTabDoubleTapTest {

    @Test
    fun isDoubleTapTab_matchesSameTabWithinWindowOnly() {
        assertTrue(
            isDoubleTapTab(
                previousTab = PanelTab.UPDATES,
                newTab = PanelTab.UPDATES,
                previousTapMs = 1_000L,
                nowMs = 1_300L
            )
        )
        assertFalse(
            isDoubleTapTab(
                previousTab = PanelTab.UPDATES,
                newTab = PanelTab.UPDATES,
                previousTapMs = 1_000L,
                nowMs = 1_600L
            )
        )
        assertFalse(
            isDoubleTapTab(
                previousTab = PanelTab.LIBRARY,
                newTab = PanelTab.UPDATES,
                previousTapMs = 1_000L,
                nowMs = 1_200L
            )
        )
        assertFalse(
            isDoubleTapTab(
                previousTab = PanelTab.UPDATES,
                newTab = PanelTab.UPDATES,
                previousTapMs = 0L,
                nowMs = 200L
            )
        )
    }
}
