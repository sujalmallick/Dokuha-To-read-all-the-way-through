package ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SharedComponentsMathTest {

    @Test
    fun computeStorageDonutSweeps_includesOthersMbAndHandlesInvalidInputs() {
        assertEquals(
            StorageDonutSweeps(0f, 0f, 0f, 0f),
            computeStorageDonutSweeps(
                totalGb = 0f,
                mangaMb = 512f,
                manhwaMb = 256f,
                novelsMb = 128f,
                othersMb = 64f
            )
        )
        assertEquals(
            StorageDonutSweeps(0f, 0f, 0f, 0f),
            computeStorageDonutSweeps(
                totalGb = Float.NaN,
                mangaMb = Float.POSITIVE_INFINITY,
                manhwaMb = -10f,
                novelsMb = Float.NaN,
                othersMb = 100f
            )
        )

        val valid = computeStorageDonutSweeps(
            totalGb = 64f,
            mangaMb = 2000f,
            manhwaMb = 1000f,
            novelsMb = 500f,
            othersMb = 1500f
        )
        assertTrue(valid.mangaSweep > 0f)
        assertTrue(valid.manhwaSweep > 0f)
        assertTrue(valid.novelsSweep > 0f)
        assertTrue(valid.othersSweep > 0f)
        assertTrue(valid.mangaSweep + valid.manhwaSweep + valid.novelsSweep + valid.othersSweep <= 360.001f)
    }

    @Test
    fun computeStorageDonutSweeps_normalizesTotalExceeding360Degrees() {
        val saturated = computeStorageDonutSweeps(
            totalGb = 10f,
            mangaMb = 9000f,
            manhwaMb = 9000f,
            novelsMb = 9000f,
            othersMb = 9000f
        )
        val totalSweep = saturated.mangaSweep + saturated.manhwaSweep + saturated.novelsSweep + saturated.othersSweep
        assertTrue(totalSweep in 359.9f..360.01f, "Expected normalized total ~360f, got $totalSweep")
        assertTrue(saturated.mangaSweep > saturated.manhwaSweep)
        assertTrue(saturated.othersSweep > saturated.novelsSweep)
    }

    @Test
    fun computeCollapseProgress_guardsZeroNegativeAndNonFiniteThresholds() {
        assertEquals(0f, computeCollapseProgress(scrollOffset = 30f, collapseThreshold = 0f))
        assertEquals(0f, computeCollapseProgress(scrollOffset = 30f, collapseThreshold = -10f))
        assertEquals(0f, computeCollapseProgress(scrollOffset = Float.NaN, collapseThreshold = 60f))
        assertEquals(0f, computeCollapseProgress(scrollOffset = 30f, collapseThreshold = Float.POSITIVE_INFINITY))
        assertEquals(0f, computeCollapseProgress(scrollOffset = Float.NEGATIVE_INFINITY, collapseThreshold = 60f))

        assertEquals(0f, computeCollapseProgress(scrollOffset = -15f, collapseThreshold = 60f))
        assertEquals(0.5f, computeCollapseProgress(scrollOffset = 30f, collapseThreshold = 60f))
        assertEquals(1f, computeCollapseProgress(scrollOffset = 180f, collapseThreshold = 60f))
    }

    @Test
    fun computeCollapsedTitleAlpha_fadesInSmoothlyAfterScrollStart() {
        assertEquals(0f, computeCollapsedTitleAlpha(0f))
        assertEquals(0f, computeCollapsedTitleAlpha(0.15f))
        assertTrue(computeCollapsedTitleAlpha(0.5f) in 0.35f..0.45f)
        assertEquals(1f, computeCollapsedTitleAlpha(1f))
        assertEquals(1f, computeCollapsedTitleAlpha(2f))
        assertEquals(0f, computeCollapsedTitleAlpha(-1f))
    }
}
