package core.platform

import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

private class AndroidPlatformHaptics(private val view: View) : PlatformHaptics {
    override fun performLongPress() {
        val systemEnabled = runCatching {
            Settings.System.getInt(
                view.context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1
            ) != 0
        }.getOrDefault(true)
        if (!systemEnabled) return

        runCatching {
            if (!view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)) {
                @Suppress("DEPRECATION")
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
        }
    }
}

@Composable
actual fun rememberPlatformHaptics(): PlatformHaptics {
    val view = LocalView.current
    return remember(view) { AndroidPlatformHaptics(view) }
}
