package ui.debug

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DebugUiTunerTest {

    @AfterTest
    fun tearDown() {
        DebugUiTunerState.reset(isDebugEnabled = true)
    }

    @Test
    fun update_clampsValuesToSafeBounds() {
        DebugUiTunerState.update(isDebugEnabled = true) {
            it.copy(
                buttonMinHeightDp = 999f,
                buttonHorizontalPaddingDp = 1f,
                buttonVerticalPaddingDp = 99f,
                chipHorizontalPaddingDp = 2f,
                chipVerticalPaddingDp = 99f,
                cornerRadiusScale = 5f,
                spacingScale = 0.1f,
                glassTintScale = 9f,
                glassBorderScale = 0.01f,
                showFpsOverlay = true
            )
        }

        val current = DebugUiTunerState.tuning.value
        assertEquals(56f, current.buttonMinHeightDp)
        assertEquals(12f, current.buttonHorizontalPaddingDp)
        assertEquals(20f, current.buttonVerticalPaddingDp)
        assertEquals(8f, current.chipHorizontalPaddingDp)
        assertEquals(16f, current.chipVerticalPaddingDp)
        assertEquals(1.5f, current.cornerRadiusScale)
        assertEquals(0.75f, current.spacingScale)
        assertEquals(1.5f, current.glassTintScale)
        assertEquals(0.5f, current.glassBorderScale)
        assertTrue(current.showFpsOverlay)
    }

    @Test
    fun update_andReset_areNoOpsWhenNotDebug() {
        DebugUiTunerState.reset(isDebugEnabled = true)
        DebugUiTunerState.update(isDebugEnabled = false) {
            it.copy(buttonMinHeightDp = 52f, showFpsOverlay = true)
        }

        val afterBlockedUpdate = DebugUiTunerState.tuning.value
        assertEquals(DebugUiTuning.DEFAULT_BUTTON_MIN_HEIGHT_DP, afterBlockedUpdate.buttonMinHeightDp)
        assertFalse(afterBlockedUpdate.showFpsOverlay)

        DebugUiTunerState.update(isDebugEnabled = true) { it.copy(buttonMinHeightDp = 52f) }
        DebugUiTunerState.reset(isDebugEnabled = false)
        assertEquals(52f, DebugUiTunerState.tuning.value.buttonMinHeightDp)
    }

    @Test
    fun exportSummary_containsFormattedValues() {
        val summary = DebugUiTunerState.exportSummary(
            DebugUiTuning(
                buttonMinHeightDp = 50f,
                cornerRadiusScale = 1.25f
            )
        )
        assertTrue(summary.contains("buttonMinHeight = 50.0.dp"))
        assertTrue(summary.contains("cornerRadiusScale = 1.25f"))
    }
}
