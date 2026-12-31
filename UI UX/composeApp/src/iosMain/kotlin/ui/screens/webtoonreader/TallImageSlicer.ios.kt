package ui.screens.webtoonreader

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import coil3.BitmapImage
import coil3.Image
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.IRect

internal actual fun sliceTallImageForRender(
    image: Image,
    maxSliceHeightPx: Int
): List<ImageBitmap> {
    val source = (image as? BitmapImage)?.bitmap?.takeUnless { it.isNull || it.isEmpty }
    val regions = if (source != null) {
        computeTallImageSlices(
            widthPx = source.width,
            heightPx = source.height,
            maxSliceHeightPx = maxSliceHeightPx
        )
    } else {
        emptyList()
    }
    return if (source == null || regions.isEmpty()) {
        emptyList()
    } else {
        runCatching { createSkiaSlices(source, regions) }.getOrDefault(emptyList())
    }
}

private fun createSkiaSlices(source: Bitmap, regions: List<ImageSliceRegion>): List<ImageBitmap> {
    val tiles = regions.mapNotNull { region -> extractSkiaSlice(source, region)?.asComposeImageBitmap() }
    return if (tiles.size == regions.size) tiles else emptyList()
}

private fun extractSkiaSlice(source: Bitmap, region: ImageSliceRegion): Bitmap? {
    val dstInfo = source.imageInfo.withWidthHeight(source.width, region.heightPx)
    val rowBytes = dstInfo.minRowBytes
    val pixels = if (rowBytes > 0) {
        source.readPixels(dstInfo, rowBytes, 0, region.topPx)
    } else {
        null
    }
    val copied = if (pixels != null) {
        Bitmap().takeIf { it.installPixels(dstInfo, pixels, rowBytes) }
            ?.apply { setImmutable() }
    } else {
        null
    }
    return copied ?: run {
        val subset = Bitmap()
        val rect = IRect.makeXYWH(0, region.topPx, source.width, region.heightPx)
        if (source.extractSubset(subset, rect)) {
            subset.apply { setImmutable() }
        } else {
            null
        }
    }
}
