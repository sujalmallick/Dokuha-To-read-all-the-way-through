package ui.screens.webtoonreader

import coil3.Bitmap
import coil3.request.ImageRequest
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorInfo
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.IRect
import org.jetbrains.skia.ImageInfo

internal actual fun ImageRequest.Builder.configureBorderCropPlatformOptions(): ImageRequest.Builder = this

internal actual fun cropBitmapBorders(input: Bitmap, cropVertical: Boolean): Bitmap {
    val hasValidBuffer = !input.isNull && !input.isEmpty
    if (!hasValidBuffer || input.width < 4 || input.height < 4) return input

    return runCatching {
        val bounds = findSkiaTrimBounds(input, cropVertical)
        if (bounds == null) input else copyOrExtractSubset(input, bounds)
    }.getOrDefault(input)
}

private fun findSkiaTrimBounds(input: Bitmap, cropVertical: Boolean): BorderCropBounds? {
    val width = input.width
    val height = input.height
    val rgbaInfo = ColorInfo(ColorType.RGBA_8888, ColorAlphaType.UNPREMUL, input.imageInfo.colorSpace)
    val rowInfo = ImageInfo(rgbaInfo, width, 1)

    return computeBorderTrimBounds(
        width = width,
        height = height,
        cropVertical = cropVertical,
        getSingleArgb = { x, y -> input.getColor(x, y) },
        isRowUniform = { y, expectedKind ->
            isSkiaRowUniform(input, rowInfo, width, y, expectedKind)
        },
        isColUniform = { top, bottom, x, expectedKind ->
            isSkiaColUniform(input, rgbaInfo, top, bottom, x, expectedKind)
        }
    )
}

private fun isSkiaRowUniform(
    input: Bitmap,
    rowInfo: ImageInfo,
    width: Int,
    y: Int,
    expectedKind: Int
): Boolean {
    val rowBytes = input.readPixels(rowInfo, width * 4, 0, y)
    return if (rowBytes != null) {
        isLineUniformBorder(width, expectedKind) { x -> unpackRgbaToArgb(rowBytes, x * 4) }
    } else {
        isLineUniformBorder(width, expectedKind) { x -> input.getColor(x, y) }
    }
}

private fun isSkiaColUniform(
    input: Bitmap,
    rgbaInfo: ColorInfo,
    top: Int,
    bottom: Int,
    x: Int,
    expectedKind: Int
): Boolean {
    val count = bottom - top
    val colInfo = ImageInfo(rgbaInfo, 1, count)
    val colBytes = input.readPixels(colInfo, 4, x, top)
    return if (colBytes != null) {
        isLineUniformBorder(count, expectedKind) { i -> unpackRgbaToArgb(colBytes, i * 4) }
    } else {
        isLineUniformBorder(count, expectedKind) { i -> input.getColor(x, top + i) }
    }
}

private fun unpackRgbaToArgb(bytes: ByteArray, offset: Int): Int {
    val r = bytes[offset].toInt() and 0xFF
    val g = bytes[offset + 1].toInt() and 0xFF
    val b = bytes[offset + 2].toInt() and 0xFF
    val a = bytes[offset + 3].toInt() and 0xFF
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

private fun copyOrExtractSubset(input: Bitmap, bounds: BorderCropBounds): Bitmap {
    val dstInfo = input.imageInfo.withWidthHeight(bounds.width, bounds.height)
    val rowBytes = dstInfo.minRowBytes
    val pixels = if (rowBytes > 0) {
        input.readPixels(dstInfo, rowBytes, bounds.left, bounds.top)
    } else {
        null
    }
    val copied = if (pixels != null) {
        org.jetbrains.skia.Bitmap().takeIf { it.installPixels(dstInfo, pixels, rowBytes) }
            ?.apply { setImmutable() }
    } else {
        null
    }
    return copied ?: run {
        val subset = org.jetbrains.skia.Bitmap()
        val rect = IRect.makeLTRB(bounds.left, bounds.top, bounds.right, bounds.bottom)
        if (input.extractSubset(subset, rect)) {
            subset.apply { setImmutable() }
        } else {
            input
        }
    }
}
