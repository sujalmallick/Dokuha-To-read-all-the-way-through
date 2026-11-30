package ui.glass.internal

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastFilter
import androidx.compose.ui.util.fastForEach
import ui.glass.internal.LiquidScopeImpl.Companion.Float4Zero

internal fun ContentDrawScope.recordLiquefiablesIntoLayer(
  layer: GraphicsLayer,
  reusableScope: InternalLiquidScope,
): Boolean = with(reusableScope) {
  if (positionOnScreen.isUnspecified) return false
  if (intSize.width <= 0 || intSize.height <= 0) return false
  val liquefiables = liquefiables.fastFilter { !it.isRecording && boundsInRoot.overlaps(it.boundsOnScreen) }
  if (liquefiables.isEmpty()) return false

  return try {
    layer.record(intSize) {
      liquefiables.fastForEach { liquefiable ->
        liquefiable.layer
          ?.takeUnless { it.isReleased }
          ?.let { liquefiableLayer ->
            val (x, y) = liquefiable.boundsOnScreen.topLeft - positionOnScreen
            withTransform(
              {
                rotate(degrees = inverseRotationZ, pivot = Offset.Zero)
                scale(scaleX = inverseScaleX, scaleY = inverseScaleY, pivot = Offset.Zero)
                translate(left = x, top = y)
              },
            ) {
              drawLayer(liquefiableLayer)
            }
          }
      }
    }
    true
  } catch (_: Throwable) {
    false
  }
}

@androidx.annotation.Size(value = 4)
internal fun Shape.normalizedCornerRadii(
  size: Size,
  density: Density,
  layoutDirection: LayoutDirection = LayoutDirection.Ltr,
): FloatArray = when (this) {
  CircleShape -> {
    floatArrayOf(0.5f, 0.5f, 0.5f, 0.5f)
  }

  is RoundedCornerShape -> {
    when {
      size.minDimension <= 0 -> Float4Zero

      else -> {
        var topStart = topStart.toPx(size, density)
        var topEnd = topEnd.toPx(size, density)
        var bottomEnd = bottomEnd.toPx(size, density)
        var bottomStart = bottomStart.toPx(size, density)
        val minDimension = size.minDimension

        if (topStart + bottomStart > minDimension) {
          val scale = 1f / (topStart + bottomStart)
          topStart *= scale
          bottomStart *= scale
        } else {
          topStart /= minDimension
          bottomStart /= minDimension
        }

        if (topEnd + bottomEnd > minDimension) {
          val scale = 1f / (topEnd + bottomEnd)
          topEnd *= scale
          bottomEnd *= scale
        } else {
          topEnd /= minDimension
          bottomEnd /= minDimension
        }

        when (layoutDirection) {
          LayoutDirection.Ltr -> floatArrayOf(
            bottomEnd.fastCoerceAtMost(0.5f),
            topEnd.fastCoerceAtMost(0.5f),
            bottomStart.fastCoerceAtMost(0.5f),
            topStart.fastCoerceAtMost(0.5f),
          )

          LayoutDirection.Rtl -> floatArrayOf(
            bottomStart.fastCoerceAtMost(0.5f),
            topStart.fastCoerceAtMost(0.5f),
            bottomEnd.fastCoerceAtMost(0.5f),
            topEnd.fastCoerceAtMost(0.5f),
          )
        }
      }
    }
  }

  else -> Float4Zero
}

@Suppress("NOTHING_TO_INLINE")
internal inline infix fun Int.has(flag: Int): Boolean = (this and flag) != 0
