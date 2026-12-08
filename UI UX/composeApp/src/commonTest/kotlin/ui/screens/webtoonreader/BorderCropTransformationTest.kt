package ui.screens.webtoonreader

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class BorderCropTransformationTest {

    @Test
    fun computeBorderTrimBounds_trimsUniformWhiteMargins() {
        val width = 20
        val height = 20
        val white = 0xFFFFFFFF.toInt()
        val ink = 0xFF222222.toInt()

        val bounds = computeBorderTrimBounds(width, height) { x, y ->
            if (x in 3 until 17 && y in 2 until 18) ink else white
        }

        assertNotNull(bounds)
        assertEquals(3, bounds.left)
        assertEquals(2, bounds.top)
        assertEquals(17, bounds.right)
        assertEquals(18, bounds.bottom)
    }

    @Test
    fun computeBorderTrimBounds_trimsUniformBlackAndTransparentMargins() {
        val width = 20
        val height = 20
        val black = 0xFF050505.toInt()
        val transparent = 0x00000000
        val content = 0xFF888888.toInt()

        val blackBounds = computeBorderTrimBounds(width, height) { x, y ->
            if (x in 2 until 18 && y in 4 until 16) content else black
        }
        assertNotNull(blackBounds)
        assertEquals(BorderCropBounds(left = 2, top = 4, right = 18, bottom = 16), blackBounds)

        val transparentBounds = computeBorderTrimBounds(width, height) { x, y ->
            if (x in 1 until 19 && y in 1 until 19) content else transparent
        }
        assertNotNull(transparentBounds)
        assertEquals(BorderCropBounds(left = 1, top = 1, right = 19, bottom = 19), transparentBounds)
    }

    @Test
    fun computeBorderTrimBounds_doesNotCollapseSolidBlankPage() {
        val width = 20
        val height = 20
        val white = 0xFFFFFFFF.toInt()

        val bounds = computeBorderTrimBounds(width, height) { _, _ -> white }
        assertNull(bounds)
    }

    @Test
    fun computeBorderTrimBounds_abortsWhenRemainingContentBelowHalfDimension() {
        val width = 20
        val height = 20
        val white = 0xFFFFFFFF.toInt()
        val ink = 0xFF222222.toInt()

        // Remaining width is 6 (< 20 / 2) with no vertical margins, so cropping should abort
        val bounds = computeBorderTrimBounds(width, height) { x, y ->
            if (x in 7 until 13 && y in 0 until 20) ink else white
        }
        assertNull(bounds)
    }

    @Test
    fun computeBorderTrimBounds_returnsNullWhenNoMarginsExist() {
        val width = 20
        val height = 20
        val ink = 0xFF222222.toInt()

        val bounds = computeBorderTrimBounds(width, height) { _, _ -> ink }
        assertNull(bounds)
    }

    @Test
    fun computeBorderTrimBounds_preservesBlackInkAndFramesInsideWhiteMargins() {
        val width = 40
        val height = 40
        val white = 0xFFFFFFFF.toInt()
        val pureBlack = 0xFF000000.toInt()

        // 4px white margin surrounding a 2px pure-black frame and pure-black line art on white paper
        val bounds = computeBorderTrimBounds(width, height) { x, y ->
            val inOuterFrame = x in 4 until 36 && y in 4 until 36
            val onFrameBorder = inOuterFrame && (x < 6 || x >= 34 || y < 6 || y >= 34)
            val onInnerInkLine = x in 10 until 30 && y == 15
            if (onFrameBorder || onInnerInkLine) pureBlack else white
        }

        assertEquals(BorderCropBounds(left = 4, top = 4, right = 36, bottom = 36), bounds)
    }

    @Test
    fun computeBorderTrimBounds_doesNotTrimMixedBlackAndWhiteEdge() {
        val width = 20
        val height = 20
        val white = 0xFFFFFFFF.toInt()
        val pureBlack = 0xFF000000.toInt()

        val bounds = computeBorderTrimBounds(width, height) { x, y ->
            if ((x + y) % 2 == 0) pureBlack else white
        }

        assertNull(bounds)
    }

    @Test
    fun computeBorderTrimBounds_ignoresSemiTransparentEdgePixels() {
        val width = 20
        val height = 20
        val shadow = 0x20000000
        val content = 0xFF444444.toInt()

        val bounds = computeBorderTrimBounds(width, height) { x, y ->
            if (x in 3 until 17 && y in 3 until 17) content else shadow
        }

        assertNull(bounds)
    }

    @Test
    fun computeBorderTrimBounds_preservesThinFeaturesOnLargeCanvas() {
        val width = 2048
        val height = 4096
        val white = 0xFFFFFFFF.toInt()
        val ink = 0xFF101010.toInt()

        // 20px outer margin, then 1px-thin horizontal and vertical features at non-power-of-two offsets
        val bounds = computeBorderTrimBounds(width, height) { x, y ->
            val inMainContent = x in 100 until 1948 && y in 200 until 3896
            val inThinTopFeature = x == 1025 && y in 20 until 200
            val inThinSideFeature = y == 2049 && x in 20 until 100
            if (inMainContent || inThinTopFeature || inThinSideFeature) ink else white
        }

        assertEquals(BorderCropBounds(left = 20, top = 20, right = 1948, bottom = 3896), bounds)
    }

    @Test
    fun computeBorderTrimBounds_abortsOddDimensionWhenOverHalfTrimmed() {
        val width = 5
        val height = 5
        val white = 0xFFFFFFFF.toInt()
        val ink = 0xFF222222.toInt()

        // Remaining height is 2 (3 of 5 rows = 60% trimmed), so vertical trim must reset to full height
        val bounds = computeBorderTrimBounds(width, height) { x, y ->
            if (x in 1 until 4 && y in 2 until 4) ink else white
        }

        assertEquals(BorderCropBounds(left = 1, top = 0, right = 4, bottom = 5), bounds)
    }

    @Test
    fun computeBorderTrimBounds_trimsDistinctTopAndBottomEdgeClasses() {
        val width = 20
        val height = 20
        val black = 0xFF000000.toInt()
        val white = 0xFFFFFFFF.toInt()
        val content = 0xFF777777.toInt()

        val bounds = computeBorderTrimBounds(width, height) { x, y ->
            when {
                y < 3 -> black
                y >= 17 -> white
                x in 2 until 18 -> content
                else -> white
            }
        }

        assertEquals(BorderCropBounds(left = 2, top = 3, right = 18, bottom = 17), bounds)
    }

    @Test
    fun computeBorderTrimBounds_decouplesVerticalAndHorizontalHalfGuards() {
        val width = 40
        val height = 40
        val white = 0xFFFFFFFF.toInt()
        val ink = 0xFF222222.toInt()

        // Vertical remaining height is 12 (< 20) so vertical trim resets, while horizontal (30 >= 20) still trims
        val bounds = computeBorderTrimBounds(width, height) { x, y ->
            if (x in 5 until 35 && y in 14 until 26) ink else white
        }

        assertEquals(BorderCropBounds(left = 5, top = 0, right = 35, bottom = 40), bounds)
    }

    @Test
    fun computeBorderTrimBounds_horizontalOnlyPreservesVerticalPacing() {
        val width = 40
        val height = 40
        val white = 0xFFFFFFFF.toInt()
        val ink = 0xFF222222.toInt()

        val bounds = computeBorderTrimBounds(width, height, cropVertical = false) { x, y ->
            if (x in 6 until 34 && y in 8 until 32) ink else white
        }

        assertEquals(BorderCropBounds(left = 6, top = 0, right = 34, bottom = 40), bounds)
    }

    @Test
    fun borderCropTransformation_hasDistinctCacheKeysAndStructuralEquality() {
        val fullCrop = BorderCropTransformation(cropVertical = true)
        val fullCropDuplicate = BorderCropTransformation(cropVertical = true)
        val horizontalOnly = BorderCropTransformation(cropVertical = false)

        assertEquals(fullCrop, fullCropDuplicate)
        assertNotEquals(fullCrop, horizontalOnly)
        assertNotEquals(fullCrop.cacheKey, horizontalOnly.cacheKey)
    }
}
