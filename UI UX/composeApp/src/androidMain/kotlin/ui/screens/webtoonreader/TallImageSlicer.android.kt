package ui.screens.webtoonreader

import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import coil3.BitmapImage
import coil3.Image

internal actual fun sliceTallImageForRender(
    image: Image,
    maxSliceHeightPx: Int
): List<ImageBitmap> {
    val source = (image as? BitmapImage)?.bitmap?.takeUnless { it.isRecycled }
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
        runCatching { createAndroidSlices(source, regions) }.getOrDefault(emptyList())
    }
}

private fun createAndroidSlices(source: Bitmap, regions: List<ImageSliceRegion>): List<ImageBitmap> {
    val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && source.config == Bitmap.Config.HARDWARE
    val working = if (isHardware) {
        source.copy(Bitmap.Config.ARGB_8888, false) ?: return emptyList()
    } else {
        source
    }
    return try {
        regions.map { region ->
            Bitmap.createBitmap(working, 0, region.topPx, working.width, region.heightPx)
                .asImageBitmap()
        }
    } finally {
        if (working !== source && !working.isRecycled) {
            working.recycle()
        }
    }
}
