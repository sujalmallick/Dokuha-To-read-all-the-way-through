package core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSThread
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

private class IosPlatformHaptics : PlatformHaptics {
    private val generator: UIImpactFeedbackGenerator by lazy {
        UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
    }

    init {
        if (NSThread.isMainThread) {
            generator.prepare()
        } else {
            dispatch_async(dispatch_get_main_queue()) {
                generator.prepare()
            }
        }
    }

    override fun performLongPress() {
        val trigger = {
            generator.prepare()
            generator.impactOccurred()
        }
        if (NSThread.isMainThread) {
            trigger()
        } else {
            dispatch_async(dispatch_get_main_queue()) {
                trigger()
            }
        }
    }
}

@Composable
actual fun rememberPlatformHaptics(): PlatformHaptics = remember { IosPlatformHaptics() }
