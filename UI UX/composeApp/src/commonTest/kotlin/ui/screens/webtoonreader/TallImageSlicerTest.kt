package ui.screens.webtoonreader

import data.settings.FakeSettingsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TallImageSlicerTest {

    @Test
    fun computeTallImageSlices_skipsNormalAndBoundaryImages() {
        assertTrue(computeTallImageSlices(widthPx = 1080, heightPx = 1920).isEmpty())
        assertTrue(computeTallImageSlices(widthPx = 1080, heightPx = 3072).isEmpty())
        // Tall height, but wide banner / near-square aspect ratio (< 2.5x) should not be split
        assertTrue(computeTallImageSlices(widthPx = 2000, heightPx = 4000).isEmpty())
    }

    @Test
    fun computeTallImageSlices_splitsTallStripEvenlyWithZeroGaps() {
        val slices = computeTallImageSlices(
            widthPx = 720,
            heightPx = 10_000,
            maxSliceHeightPx = 3072
        )
        assertEquals(4, slices.size)
        assertEquals(0, slices.first().topPx)
        assertEquals(10_000, slices.sumOf { it.heightPx })
        assertTrue(slices.all { it.heightPx <= 3072 && it.heightPx > 0 })
        for (i in 1 until slices.size) {
            assertEquals(slices[i - 1].topPx + slices[i - 1].heightPx, slices[i].topPx)
        }
        assertEquals(1f, slices.sumOf { it.heightFraction.toDouble() }.toFloat(), 0.0001f)
    }

    @Test
    fun computeTallImageSlices_handlesInvalidAndUltraTallInputsSafely() {
        assertTrue(computeTallImageSlices(widthPx = 0, heightPx = 10_000).isEmpty())
        assertTrue(computeTallImageSlices(widthPx = -10, heightPx = 10_000).isEmpty())
        assertTrue(computeTallImageSlices(widthPx = 720, heightPx = -500).isEmpty())
        assertTrue(computeTallImageSlices(widthPx = 720, heightPx = 10_000, minAspectRatio = Float.NaN).isEmpty())

        val capped = computeTallImageSlices(
            widthPx = 720,
            heightPx = 200_000,
            maxSliceHeightPx = 3072,
            maxSlices = 8
        )
        assertEquals(8, capped.size)
        assertEquals(200_000, capped.sumOf { it.heightPx })
    }

    @Test
    fun settingsRepository_showChapterThumbnailsDefaultsTrueAndToggles() {
        val repo = FakeSettingsRepository()
        assertTrue(repo.showChapterThumbnails.value)
        repo.setShowChapterThumbnails(false)
        assertFalse(repo.showChapterThumbnails.value)
    }
}
