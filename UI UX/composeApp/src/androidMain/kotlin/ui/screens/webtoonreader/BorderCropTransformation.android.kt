package ui.screens.webtoonreader

import android.graphics.Bitmap
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation

private class AndroidBorderCropTransformation(
    private val cropVertical: Boolean = true
) : Transformation() {
    override val cacheKey: String = BorderCropConfig(cropVertical).cacheKey

    override suspend fun transform(input: coil3.Bitmap, size: Size): coil3.Bitmap =
        cropBitmapBorders(input, cropVertical = cropVertical)
}

internal actual fun ImageRequest.Builder.configureBorderCropRequest(
    imageUrl: String,
    cropVertical: Boolean
): ImageRequest.Builder =
    allowHardware(false).transformations(AndroidBorderCropTransformation(cropVertical))

internal actual fun cropBitmapBorders(input: coil3.Bitmap, cropVertical: Boolean): coil3.Bitmap {
    if (input.isRecycled || input.width < 4 || input.height < 4) return input
    return runCatching {
        cropBitmapBordersInternal(input, cropVertical)
    }.getOrDefault(input)
}

private fun toReadableSoftwareBitmap(input: Bitmap): Bitmap? {
    val config = input.config
    val isDirectReadable = config == Bitmap.Config.ARGB_8888 || config == Bitmap.Config.RGB_565
    return if (isDirectReadable) input else input.copy(Bitmap.Config.ARGB_8888, false)
}

private fun cropBitmapBordersInternal(input: Bitmap, cropVertical: Boolean): Bitmap {
    val working = toReadableSoftwareBitmap(input) ?: return input
    return try {
        val bounds = findAndroidTrimBounds(working, cropVertical)
        if (bounds == null) {
            input
        } else {
            Bitmap.createBitmap(working, bounds.left, bounds.top, bounds.width, bounds.height)
        }
    } finally {
        if (working !== input && !working.isRecycled) {
            working.recycle()
        }
    }
}

private fun findAndroidTrimBounds(working: Bitmap, cropVertical: Boolean): BorderCropBounds? {
    val width = working.width
    val height = working.height
    val rowBuffer = IntArray(width)
    var colBuffer: IntArray? = null
    var cachedRowY = -1

    return computeBorderTrimBounds(
        width = width,
        height = height,
        cropVertical = cropVertical,
        getSingleArgb = { x, y ->
            if (y == cachedRowY) rowBuffer[x] else working.getPixel(x, y)
        },
        isRowUniform = { y, expectedKind ->
            if (y != cachedRowY) {
                working.getPixels(rowBuffer, 0, width, 0, y, width, 1)
                cachedRowY = y
            }
            isLineUniformBorder(width, expectedKind) { x -> rowBuffer[x] }
        },
        isColUniform = { top, bottom, x, expectedKind ->
            val count = bottom - top
            val buffer = colBuffer ?: IntArray(height).also { colBuffer = it }
            working.getPixels(buffer, 0, 1, x, top, 1, count)
            isLineUniformBorder(count, expectedKind) { i -> buffer[i] }
        }
    )
}
