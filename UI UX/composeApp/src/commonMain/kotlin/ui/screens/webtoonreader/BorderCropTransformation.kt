package ui.screens.webtoonreader

import coil3.Bitmap
import coil3.request.ImageRequest
import coil3.size.Size
import coil3.transform.Transformation

internal data class BorderCropBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

private const val WHITE_THRESHOLD = 245
private const val BLACK_THRESHOLD = 15
private const val ALPHA_TRANSPARENT_THRESHOLD = 15
private const val ALPHA_OPAQUE_THRESHOLD = 240

internal const val BORDER_NONE = 0
internal const val BORDER_TRANSPARENT = 1
internal const val BORDER_WHITE = 2
internal const val BORDER_BLACK = 3

internal fun classifyBorderPixel(argb: Int): Int {
    val alpha = (argb ushr 24) and 0xFF
    val r = (argb ushr 16) and 0xFF
    val g = (argb ushr 8) and 0xFF
    val b = argb and 0xFF
    return when {
        alpha <= ALPHA_TRANSPARENT_THRESHOLD -> BORDER_TRANSPARENT
        alpha < ALPHA_OPAQUE_THRESHOLD -> BORDER_NONE
        r >= WHITE_THRESHOLD && g >= WHITE_THRESHOLD && b >= WHITE_THRESHOLD -> BORDER_WHITE
        r <= BLACK_THRESHOLD && g <= BLACK_THRESHOLD && b <= BLACK_THRESHOLD -> BORDER_BLACK
        else -> BORDER_NONE
    }
}

internal inline fun isLineUniformBorder(
    count: Int,
    expectedKind: Int,
    getArgbAt: (index: Int) -> Int
): Boolean {
    for (i in 0 until count) {
        if (classifyBorderPixel(getArgbAt(i)) != expectedKind) return false
    }
    return true
}

/**
 * Computes tight content bounds by trimming uniform near-white, near-black, or transparent
 * outer margins. Each trimmed edge must remain within a single border class so black ink on
 * white paper is never mistaken for a uniform margin. Returns `null` if no trimming is needed
 * or if trimming on an axis would remove more than 50% of that dimension (protecting
 * intentional solid/blank pages). Set [cropVertical] to `false` to preserve vertical pacing
 * in continuous webtoon slices while still trimming horizontal margins.
 */
internal inline fun computeBorderTrimBounds(
    width: Int,
    height: Int,
    cropVertical: Boolean = true,
    getArgb: (x: Int, y: Int) -> Int
): BorderCropBounds? = computeBorderTrimBounds(
    width = width,
    height = height,
    cropVertical = cropVertical,
    getSingleArgb = getArgb,
    isRowUniform = { y, expectedKind ->
        isLineUniformBorder(width, expectedKind) { x -> getArgb(x, y) }
    },
    isColUniform = { top, bottom, x, expectedKind ->
        isLineUniformBorder(bottom - top, expectedKind) { offset -> getArgb(x, top + offset) }
    }
)

internal inline fun computeBorderTrimBounds(
    width: Int,
    height: Int,
    cropVertical: Boolean = true,
    getSingleArgb: (x: Int, y: Int) -> Int,
    isRowUniform: (y: Int, expectedKind: Int) -> Boolean,
    isColUniform: (top: Int, bottom: Int, x: Int, expectedKind: Int) -> Boolean
): BorderCropBounds? {
    if (width < 4 || height < 4) return null

    var top = 0
    var bottom = height
    if (cropVertical) {
        val topKind = classifyBorderPixel(getSingleArgb(0, 0))
        if (topKind != BORDER_NONE) {
            while (top < height && isRowUniform(top, topKind)) {
                top++
            }
        }

        val bottomKind = classifyBorderPixel(getSingleArgb(0, height - 1))
        if (bottomKind != BORDER_NONE) {
            while (bottom > top && isRowUniform(bottom - 1, bottomKind)) {
                bottom--
            }
        }

        if (bottom - top < (height + 1) / 2) {
            top = 0
            bottom = height
        }
    }

    var left = 0
    val leftKind = classifyBorderPixel(getSingleArgb(0, top))
    if (leftKind != BORDER_NONE) {
        while (left < width && isColUniform(top, bottom, left, leftKind)) {
            left++
        }
    }

    var right = width
    val rightKind = classifyBorderPixel(getSingleArgb(width - 1, top))
    if (rightKind != BORDER_NONE) {
        while (right > left && isColUniform(top, bottom, right - 1, rightKind)) {
            right--
        }
    }

    if (right - left < (width + 1) / 2) {
        left = 0
        right = width
    }

    val hasTrim = left != 0 || top != 0 || right != width || bottom != height
    return if (hasTrim) BorderCropBounds(left = left, top = top, right = right, bottom = bottom) else null
}

internal expect fun ImageRequest.Builder.configureBorderCropPlatformOptions(): ImageRequest.Builder

internal expect fun cropBitmapBorders(input: Bitmap, cropVertical: Boolean = true): Bitmap

internal data class BorderCropTransformation(
    val cropVertical: Boolean = true
) : Transformation() {
    override val cacheKey: String = if (cropVertical) {
        "dokuha_border_crop_v1"
    } else {
        "dokuha_border_crop_horizontal_v1"
    }

    override suspend fun transform(input: Bitmap, size: Size): Bitmap =
        cropBitmapBorders(input, cropVertical = cropVertical)
}
