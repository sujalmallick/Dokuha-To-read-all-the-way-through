package ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import core.diagnostics.StartupDiagnostics
import core.platform.currentTimeMillis
import kotlinx.coroutines.delay

/**
 * Root-level non-consuming touch probe that logs pointer down coordinates without
 * ever intercepting or consuming input events.
 */
fun Modifier.diagnosticsTouchProbe(): Modifier {
    if (!StartupDiagnostics.ENABLED) return this
    return pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { change ->
                    if (change.pressed && !change.previousPressed) {
                        StartupDiagnostics.recordTouch(change.position.x, change.position.y)
                    }
                }
            }
        }
    }
}

/**
 * Non-interactive diagnostics HUD pinned at the top of the screen.
 * Has no clickable/pointerInput/focusable modifiers so touches always pass through.
 */
@Composable
fun StartupDiagnosticsHud(modifier: Modifier = Modifier) {
    if (!StartupDiagnostics.ENABLED) return

    var nowMs by remember { mutableLongStateOf(currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = currentTimeMillis()
            delay(250L)
        }
    }

    val hbAge = (nowMs - StartupDiagnostics.lastHeartbeatMs).coerceAtLeast(0L)
    val uptime = StartupDiagnostics.elapsedMs()
    val variantTag = if (StartupDiagnostics.FORCE_REDUCED_GLASS) "B:REDUCED_GLASS" else "A:DIAG_ONLY"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = "[$variantTag] hb:${hbAge}ms up:${uptime}ms glass/s:${StartupDiagnostics.glassDrawsPerSec}",
                color = if (hbAge > 1000L) Color(0xFFFF5252) else Color(0xFF4ADE80),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "ms:${StartupDiagnostics.lastMilestone} | tap:${StartupDiagnostics.lastTouchInfo}",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
