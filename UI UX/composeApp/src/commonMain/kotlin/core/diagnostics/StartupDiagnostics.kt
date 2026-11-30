package core.diagnostics

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import core.logging.AppLogger
import core.logging.PlatformLogger
import core.platform.currentTimeMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okio.FileSystem
import okio.Path
import okio.SYSTEM
import okio.buffer

/**
 * Build-time gated startup & input diagnostics for isolating iOS splash/input hangs.
 * Writes buffered logs to Documents/dokuha_startup_diag.log every 2s and mirrors to AppLogger.
 */
object StartupDiagnostics {
    const val ENABLED: Boolean = true
    const val FORCE_REDUCED_GLASS: Boolean = false

    private const val TAG = "StartupDiag"
    private const val DIAG_FILE_NAME = "dokuha_startup_diag.log"
    private const val FLUSH_INTERVAL_MS = 2_000L
    private const val HEARTBEAT_INTERVAL_MS = 250L
    private const val WATCHDOG_STALE_MS = 1_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lineChannel = Channel<String>(capacity = Channel.UNLIMITED)
    private var started = false
    private var processStartMs: Long = currentTimeMillis()

    var lastMilestone by mutableStateOf("init")
        private set
    var lastTouchInfo by mutableStateOf("none")
        private set
    var lastHeartbeatMs by mutableLongStateOf(processStartMs)
        private set
    var glassDrawsPerSec by mutableIntStateOf(0)
        private set

    // Plain counter incremented inside draw(); sampled once per second by heartbeat/watchdog.
    private var pendingGlassDraws = 0
    private var lastGlassSampleMs = processStartMs

    fun elapsedMs(): Long = (currentTimeMillis() - processStartMs).coerceAtLeast(0L)

    fun startIfNeeded(mainScope: CoroutineScope) {
        if (!ENABLED || started) return
        started = true
        val now = currentTimeMillis()
        lastHeartbeatMs = now
        lastGlassSampleMs = now

        logLine("DIAG_START variant=${if (FORCE_REDUCED_GLASS) "BuildB_ReducedGlass" else "BuildA_DiagnosticsOnly"}")

        // Background buffered file flusher (every 2s, never on Main)
        scope.launch {
            val batch = ArrayList<String>(64)
            while (isActive) {
                delay(FLUSH_INTERVAL_MS)
                while (true) {
                    val next = lineChannel.tryReceive().getOrNull() ?: break
                    batch.add(next)
                }
                if (batch.isNotEmpty()) {
                    writeBatchToDocuments(batch)
                    batch.clear()
                }
            }
        }

        // Main-thread 250ms heartbeat + glass draw/s sampler
        mainScope.launch(Dispatchers.Main) {
            while (isActive) {
                val tickNow = currentTimeMillis()
                lastHeartbeatMs = tickNow
                if (tickNow - lastGlassSampleMs >= 1_000L) {
                    val count = pendingGlassDraws
                    pendingGlassDraws = 0
                    lastGlassSampleMs = tickNow
                    glassDrawsPerSec = count
                }
                delay(HEARTBEAT_INTERVAL_MS)
            }
        }

        // Background watchdog logging when Main heartbeat is stale > 1s
        scope.launch {
            var staleLoggedForTick = false
            while (isActive) {
                delay(500L)
                val staleMs = currentTimeMillis() - lastHeartbeatMs
                if (staleMs > WATCHDOG_STALE_MS) {
                    if (!staleLoggedForTick) {
                        staleLoggedForTick = true
                        logLine("WATCHDOG_STALE staleMs=$staleMs milestone=$lastMilestone glassPerSec=$glassDrawsPerSec")
                    }
                } else {
                    staleLoggedForTick = false
                }
            }
        }
    }

    fun markMilestone(name: String, detail: String = "") {
        if (!ENABLED) return
        lastMilestone = name
        val suffix = if (detail.isNotEmpty()) " ($detail)" else ""
        logLine("MILESTONE +${elapsedMs()}ms: $name$suffix")
    }

    fun recordTouch(x: Float, y: Float) {
        if (!ENABLED) return
        val t = elapsedMs()
        val msg = "${x.toInt()},${y.toInt()} @${t}ms"
        lastTouchInfo = msg
        logLine("TOUCH_DOWN +${t}ms x=${x.toInt()} y=${y.toInt()}")
    }

    fun logButtonTap(name: String, blockedBy: String? = null) {
        if (!ENABLED) return
        val t = elapsedMs()
        if (blockedBy != null) {
            logLine("TAP_BLOCKED +${t}ms button=$name reason=$blockedBy")
        } else {
            logLine("TAP_OK +${t}ms button=$name")
        }
    }

    fun recordGlassDraw() {
        if (!ENABLED) return
        pendingGlassDraws++
    }

    private fun logLine(message: String) {
        AppLogger.i(TAG, message)
        lineChannel.trySend("[+${elapsedMs()}ms] $message")
    }

    private fun resolveDiagFilePath(): Path {
        val logDir = PlatformLogger.getLogDirectory()
        val docsDir = logDir.parent ?: logDir
        return docsDir / DIAG_FILE_NAME
    }

    private fun writeBatchToDocuments(lines: List<String>) {
        val fs = FileSystem.SYSTEM
        val target = runCatching { resolveDiagFilePath() }.getOrNull() ?: return
        runCatching {
            target.parent?.let { parent ->
                if (!fs.exists(parent)) fs.createDirectories(parent)
            }
            val sink = fs.appendingSink(target).buffer()
            try {
                for (line in lines) {
                    sink.writeUtf8(line)
                    sink.writeUtf8("\n")
                }
            } finally {
                runCatching { sink.close() }
            }
        }
    }
}
