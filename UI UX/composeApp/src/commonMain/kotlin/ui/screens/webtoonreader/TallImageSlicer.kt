package ui.screens.webtoonreader

import androidx.compose.ui.graphics.ImageBitmap
import coil3.Image
import kotlin.math.ceil

internal const val MAX_RENDER_SLICE_HEIGHT_PX = 3072
internal const val TALL_IMAGE_MIN_ASPECT_RATIO = 2.5f
internal const val MAX_SLICES_PER_IMAGE = 16

internal data class ImageSliceRegion(
    val index: Int,
    val topPx: Int,
    val heightPx: Int,
    val topFraction: Float,
    val heightFraction: Float
)

/**
 * Computes evenly distributed vertical render slices for ultra-tall webtoon strips so GPU texture
 * limits and OOM spikes are avoided without touching downloaded files on disk.
 *
 * Returns an empty list when the image fits safely within [maxSliceHeightPx], is not unusually
 * tall relative to its width, or has invalid dimensions.
 */
internal fun computeTallImageSlices(
    widthPx: Int,
    heightPx: Int,
    maxSliceHeightPx: Int = MAX_RENDER_SLICE_HEIGHT_PX,
    minAspectRatio: Float = TALL_IMAGE_MIN_ASPECT_RATIO,
    maxSlices: Int = MAX_SLICES_PER_IMAGE
): List<ImageSliceRegion> {
    val safeMaxHeight = maxSliceHeightPx.coerceAtLeast(256)
    val safeMaxSlices = maxSlices.coerceAtLeast(2)
    val validInputs = widthPx > 0 && heightPx > safeMaxHeight && minAspectRatio.isFinite() && minAspectRatio > 0f
    val aspectRatio = if (validInputs) heightPx.toFloat() / widthPx.toFloat() else 0f
    if (!validInputs || aspectRatio < minAspectRatio) return emptyList()

    val rawCount = ceil(heightPx.toDouble() / safeMaxHeight.toDouble()).toInt()
    val sliceCount = rawCount.coerceIn(2, safeMaxSlices)
    val baseHeight = heightPx / sliceCount
    val remainder = heightPx % sliceCount

    var currentTop = 0
    return List(sliceCount) { index ->
        val sliceHeight = baseHeight + if (index < remainder) 1 else 0
        val region = ImageSliceRegion(
            index = index,
            topPx = currentTop,
            heightPx = sliceHeight,
            topFraction = currentTop.toFloat() / heightPx.toFloat(),
            heightFraction = sliceHeight.toFloat() / heightPx.toFloat()
        )
        currentTop += sliceHeight
        region
    }
}

/**
 * Splits an oversized vertical [Image] into safe render-time [ImageBitmap] tiles on Android/iOS.
 * Returns an empty list when no splitting is needed or if the image cannot be safely sliced.
 */
internal expect fun sliceTallImageForRender(
    image: Image,
    maxSliceHeightPx: Int = MAX_RENDER_SLICE_HEIGHT_PX
): List<ImageBitmap>
