package ui.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ui.theme.LocalGlassTokens
import kotlin.math.roundToInt

/**
 * Lightweight Debug-only FPS & frame-time overlay pill.
 */
@Composable
fun DebugFpsOverlay(modifier: Modifier = Modifier) {
    var fps by remember { mutableIntStateOf(0) }
    var frameMs by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        var frameCount = 0
        var windowStartNs = 0L
        var lastFrameNs = 0L
        while (true) {
            withFrameNanos { frameTimeNs ->
                if (windowStartNs == 0L) {
                    windowStartNs = frameTimeNs
                    lastFrameNs = frameTimeNs
                    return@withFrameNanos
                }
                val dtNs = frameTimeNs - lastFrameNs
                lastFrameNs = frameTimeNs
                if (dtNs > 0L) {
                    frameMs = dtNs / 1_000_000f
                }
                frameCount++
                val elapsedNs = frameTimeNs - windowStartNs
                if (elapsedNs >= 500_000_000L) {
                    fps = ((frameCount * 1_000_000_000.0) / elapsedNs).roundToInt()
                    frameCount = 0
                    windowStartNs = frameTimeNs
                }
            }
        }
    }

    val tokens = LocalGlassTokens.current
    val badgeColor = when {
        fps >= 55 -> Color(0xFF22C55E)
        fps >= 35 -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }
    val roundedMs = (frameMs * 10f).roundToInt() / 10f

    Box(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 6.dp, end = 12.dp)
            .background(Color(0xCC0D0D0F), tokens.shapeXs)
            .border(1.dp, badgeColor.copy(alpha = 0.65f), tokens.shapeXs)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = "$fps FPS · ${roundedMs}ms",
            color = badgeColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace
        )
    }
}
