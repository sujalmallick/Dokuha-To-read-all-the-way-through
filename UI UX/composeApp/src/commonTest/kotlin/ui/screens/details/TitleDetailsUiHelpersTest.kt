package ui.screens.details

import androidx.compose.ui.Alignment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TitleDetailsUiHelpersTest {

    @Test
    fun shouldDismissPanoramaCover_respectsVerticalThresholdInBothDirections() {
        assertFalse(shouldDismissPanoramaCover(0f))
        assertFalse(shouldDismissPanoramaCover(120f))
        assertFalse(shouldDismissPanoramaCover(-179f))
        assertTrue(shouldDismissPanoramaCover(PANORAMA_DISMISS_THRESHOLD_PX))
        assertTrue(shouldDismissPanoramaCover(-PANORAMA_DISMISS_THRESHOLD_PX))
        assertTrue(shouldDismissPanoramaCover(320f))
    }

    @Test
    fun resolveDetailFabAlignment_docksLeftOrRight() {
        assertEquals(Alignment.BottomStart, resolveDetailFabAlignment(dockOnLeft = true))
        assertEquals(Alignment.BottomEnd, resolveDetailFabAlignment(dockOnLeft = false))
    }
}
