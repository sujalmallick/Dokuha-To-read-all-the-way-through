package ui.screens.extensions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BrandColorCrashTest {

    @Test
    fun brandColorFor_intMinValueHashCode_doesNotThrowIndexOutOfBounds() {
        val minValueInput = "polygenelubricants"
        assertEquals(Int.MIN_VALUE, minValueInput.hashCode())

        val color = brandColorFor(minValueInput)
        assertTrue(color != 0L)
    }
}
