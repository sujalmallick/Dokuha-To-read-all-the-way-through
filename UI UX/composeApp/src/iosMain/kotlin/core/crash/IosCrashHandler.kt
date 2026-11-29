package core.crash

import kotlinx.cinterop.ExperimentalForeignApi
import okio.Buffer
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.buffer
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIPasteboard
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.setUnhandledExceptionHook

/**
 * Installs a Kotlin/Native unhandled exception hook that persists crash traces
 * (exception type, message, stack trace — no personal data) to NSDocumentDirectory
 * so the next launch can surface a diagnostic screen.
 */
@OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)
object IosCrashHandler {
    private const val CRASH_FILE_NAME = "dokuha_last_crash.txt"
    private const val MAX_CRASH_BYTES = 64L * 1024L
    private val fs = FileSystem.SYSTEM
    private var hookInstalled = false
    private var cachedCrashPath: Path? = null

    private fun resolveCrashFilePath(): Path {
        cachedCrashPath?.let { return it }
        val docsUrl = NSFileManager.defaultManager.URLsForDirectory(
            NSDocumentDirectory,
            NSUserDomainMask
        ).firstOrNull() as? NSURL
        val basePath = docsUrl?.path ?: "/tmp"
        return "$basePath/$CRASH_FILE_NAME".toPath().also { cachedCrashPath = it }
    }

    fun install() {
        if (hookInstalled) return
        hookInstalled = true
        val targetPath = runCatching { resolveCrashFilePath() }.getOrNull()
        var previousHook: ((Throwable) -> Unit)? = null
        previousHook = setUnhandledExceptionHook { throwable ->
            try {
                if (targetPath != null) {
                    val trace = buildString {
                        append(throwable::class.simpleName ?: "Throwable")
                        append(": ")
                        appendLine(throwable.message ?: "")
                        append(throwable.stackTraceToString())
                    }
                    fs.write(targetPath) { writeUtf8(trace) }
                }
            } catch (_: Throwable) {
                // Swallow all errors inside crash hook
            }
            try {
                previousHook?.invoke(throwable)
            } catch (_: Throwable) {
            }
        }
    }

    fun readLastCrash(): String? {
        val path = runCatching { resolveCrashFilePath() }.getOrNull() ?: return null
        if (!fs.exists(path)) return null
        return runCatching {
            val buffer = Buffer()
            val source = fs.source(path).buffer()
            try {
                var remaining = MAX_CRASH_BYTES
                while (remaining > 0L) {
                    val read = source.read(buffer, remaining)
                    if (read <= 0L) break
                    remaining -= read
                }
            } finally {
                runCatching { source.close() }
            }
            buffer.readUtf8().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    fun clearLastCrash() {
        val path = runCatching { resolveCrashFilePath() }.getOrNull() ?: return
        runCatching {
            if (fs.exists(path)) fs.delete(path)
        }
    }

    fun copyToClipboard(text: String) {
        UIPasteboard.generalPasteboard.string = text
    }

    private fun resolveActiveRootViewController(): UIViewController? {
        val scenes = UIApplication.sharedApplication.connectedScenes
        val activeScene = scenes.firstOrNull { scene ->
            scene is UIWindowScene && scene.activationState == UISceneActivationStateForegroundActive
        } as? UIWindowScene
            ?: scenes.firstOrNull { it is UIWindowScene } as? UIWindowScene

        val windows = activeScene?.windows.orEmpty()
        val keyWin = windows.firstOrNull { (it as? UIWindow)?.keyWindow == true } as? UIWindow
            ?: windows.firstOrNull() as? UIWindow
        @Suppress("DEPRECATION")
        return keyWin?.rootViewController ?: UIApplication.sharedApplication.keyWindow?.rootViewController
    }

    fun shareCrashTrace(text: String) {
        val rootViewController = resolveActiveRootViewController() ?: return
        val activityViewController = UIActivityViewController(listOf(text), null)
        activityViewController.popoverPresentationController?.let { popover ->
            popover.sourceView = rootViewController.view
            popover.sourceRect = rootViewController.view?.bounds ?: CGRectMake(0.0, 0.0, 0.0, 0.0)
        }
        rootViewController.presentViewController(activityViewController, animated = true, completion = null)
    }
}
