package ui.screens.debug

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.download.DownloadManager
import core.extensions.ExtensionManager
import core.logging.AppLogger
import core.platform.BuildEnvironment
import core.platform.DebugCrashStore
import core.platform.PlatformBackHandler
import org.koin.compose.koinInject
import ui.components.glass.GlassButton
import ui.components.glass.GlassButtonVariant
import ui.components.glass.GlassCard
import ui.components.glass.GlassChip
import ui.components.glass.GlassIconButton
import ui.components.glass.GlassSegmentedControl
import ui.components.glass.rememberResolvedGlassQuality
import ui.debug.DebugUiTunerState
import ui.debug.DebugUiTuning
import ui.theme.LocalGlassTokens
import kotlin.math.roundToInt

private enum class DebugTab(val label: String) {
    TUNER("UI Tuner"),
    ENV("Env"),
    NETWORK("Network"),
    CRASH("Crash")
}

class DebugToolsScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        if (!BuildEnvironment.isDebug) {
            LaunchedEffect(Unit) { navigator.pop() }
            return
        }

        PlatformBackHandler(enabled = true) { navigator.pop() }

        val downloadManager: DownloadManager = koinInject()
        val extensionManager: ExtensionManager = koinInject()
        val queue by downloadManager.queue.collectAsState()
        val completed by downloadManager.completedDownloads.collectAsState()
        val installedExtensions by extensionManager.installedExtensions.collectAsState()
        val logs by AppLogger.logs.collectAsState()
        val tuning by DebugUiTunerState.tuning.collectAsState()

        var selectedTab by remember { mutableStateOf(DebugTab.TUNER) }
        var statusMessage by remember { mutableStateOf<String?>(null) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            DebugTopBar(
                statusMessage = statusMessage,
                onBack = { navigator.pop() }
            )

            Box(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                GlassSegmentedControl(
                    options = DebugTab.entries,
                    selected = selectedTab,
                    onSelect = { selectedTab = it },
                    labelOf = { it.label }
                )
            }

            when (selectedTab) {
                DebugTab.TUNER -> DebugUiTunerTab(
                    tuning = tuning,
                    onStatus = { statusMessage = it }
                )
                DebugTab.ENV -> DebugEnvironmentTab(
                    queueCount = queue.size,
                    completedCount = completed.size,
                    installedExtensionCount = installedExtensions.size,
                    totalLogCount = logs.size
                )
                DebugTab.NETWORK -> DebugNetworkLogsTab(
                    logs = logs,
                    onStatus = { statusMessage = it }
                )
                DebugTab.CRASH -> DebugCrashTab(
                    onStatus = { statusMessage = it }
                )
            }
        }
    }
}

@Composable
private fun DebugTopBar(
    statusMessage: String?,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassIconButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            onClick = onBack
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Debug Tools",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (statusMessage != null) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun DebugUiTunerTab(
    tuning: DebugUiTuning,
    onStatus: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "preview") {
            DebugTunerPreviewCard()
        }
        item(key = "fps_toggle") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FPS / Frame-Time Overlay",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Show live frame rate pill in top-right corner",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = tuning.showFpsOverlay,
                        onCheckedChange = { checked ->
                            DebugUiTunerState.update { it.copy(showFpsOverlay = checked) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
        item(key = "sliders") {
            DebugTunerSlidersCard(tuning = tuning)
        }
        item(key = "actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassButton(
                    text = "Reset",
                    icon = Icons.Default.Refresh,
                    variant = GlassButtonVariant.OUTLINE,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        DebugUiTunerState.reset()
                        onStatus("Reset tuning to defaults")
                    }
                )
                GlassButton(
                    text = "Copy Values",
                    icon = Icons.Default.ContentCopy,
                    variant = GlassButtonVariant.PRIMARY,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        clipboard.setText(AnnotatedString(DebugUiTunerState.exportSummary(tuning)))
                        onStatus("Copied tuned values to clipboard")
                    }
                )
            }
        }
    }
}

@Composable
private fun DebugTunerPreviewCard() {
    var previewChipSelected by remember { mutableStateOf(true) }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Live Component Preview",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton(
                    text = "Primary",
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {}
                )
                GlassButton(
                    text = "Glass",
                    variant = GlassButtonVariant.GLASS,
                    onClick = {}
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassChip(
                    label = "All",
                    selected = previewChipSelected,
                    onClick = { previewChipSelected = !previewChipSelected }
                )
                GlassChip(
                    label = "Reading",
                    selected = !previewChipSelected,
                    onClick = { previewChipSelected = !previewChipSelected }
                )
            }
        }
    }
}

@Composable
private fun DebugTunerSlidersCard(tuning: DebugUiTuning) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TunerSliderRow("Button Min Height", "${tuning.buttonMinHeightDp.roundToInt()} dp", tuning.buttonMinHeightDp, 40f..56f) { v ->
                DebugUiTunerState.update { it.copy(buttonMinHeightDp = v) }
            }
            TunerSliderRow("Button H Padding", "${tuning.buttonHorizontalPaddingDp.roundToInt()} dp", tuning.buttonHorizontalPaddingDp, 12f..32f) { v ->
                DebugUiTunerState.update { it.copy(buttonHorizontalPaddingDp = v) }
            }
            TunerSliderRow("Button V Padding", "${tuning.buttonVerticalPaddingDp.roundToInt()} dp", tuning.buttonVerticalPaddingDp, 6f..20f) { v ->
                DebugUiTunerState.update { it.copy(buttonVerticalPaddingDp = v) }
            }
            TunerSliderRow("Chip H Padding", "${tuning.chipHorizontalPaddingDp.roundToInt()} dp", tuning.chipHorizontalPaddingDp, 8f..24f) { v ->
                DebugUiTunerState.update { it.copy(chipHorizontalPaddingDp = v) }
            }
            TunerSliderRow("Chip V Padding", "${tuning.chipVerticalPaddingDp.roundToInt()} dp", tuning.chipVerticalPaddingDp, 4f..16f) { v ->
                DebugUiTunerState.update { it.copy(chipVerticalPaddingDp = v) }
            }
            TunerSliderRow("Corner Radius Scale", "${fmtTwoDecimals(tuning.cornerRadiusScale)}x", tuning.cornerRadiusScale, 0.5f..1.5f) { v ->
                DebugUiTunerState.update { it.copy(cornerRadiusScale = v) }
            }
            TunerSliderRow("Spacing Scale", "${fmtTwoDecimals(tuning.spacingScale)}x", tuning.spacingScale, 0.75f..1.25f) { v ->
                DebugUiTunerState.update { it.copy(spacingScale = v) }
            }
            TunerSliderRow("Glass Tint Scale", "${fmtTwoDecimals(tuning.glassTintScale)}x", tuning.glassTintScale, 0.5f..1.5f) { v ->
                DebugUiTunerState.update { it.copy(glassTintScale = v) }
            }
            TunerSliderRow("Glass Border Scale", "${fmtTwoDecimals(tuning.glassBorderScale)}x", tuning.glassBorderScale, 0.5f..1.5f) { v ->
                DebugUiTunerState.update { it.copy(glassBorderScale = v) }
            }
        }
    }
}

@Composable
private fun TunerSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun DebugEnvironmentTab(
    queueCount: Int,
    completedCount: Int,
    installedExtensionCount: Int,
    totalLogCount: Int
) {
    val density = LocalDensity.current
    val glassQuality = rememberResolvedGlassQuality()
    val tokens = LocalGlassTokens.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val rows = listOf(
            "Viewport" to "${maxWidth.value.roundToInt()} x ${maxHeight.value.roundToInt()} dp",
            "Density / FontScale" to "${fmtTwoDecimals(density.density)} / ${fmtTwoDecimals(density.fontScale)}x",
            "Resolved GlassQuality" to glassQuality.name,
            "Theme Dark Mode" to tokens.isDark.toString(),
            "Installed Extensions" to installedExtensionCount.toString(),
            "Download Queue / Completed" to "$queueCount / $completedCount",
            "In-Memory Log Entries" to totalLogCount.toString()
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(rows, key = { it.first }) { (k, v) ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = v,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugNetworkLogsTab(
    logs: List<core.logging.LogEntry>,
    onStatus: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val networkTags = setOf("JsBridge", "ExtensionManager", "DownloadManager", "AntiBotChallengeManager")
    val filtered = remember(logs) {
        logs.asReversed()
            .filter { it.tag in networkTags || it.message.contains("HTTP", ignoreCase = true) }
            .take(80)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassButton(
            text = "Copy Network Logs (${filtered.size})",
            icon = Icons.Default.ContentCopy,
            variant = GlassButtonVariant.GLASS,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val text = filtered.joinToString("\n") { "[${it.level}] ${it.tag}: ${it.message}" }
                clipboard.setText(AnnotatedString(text))
                onStatus("Copied ${filtered.size} log entries")
            }
        )

        if (filtered.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "No network or extension logs captured yet.",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { "${it.timestamp}_${it.tag}_${it.message.hashCode()}" }) { entry ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "${entry.level.name} · ${entry.tag}",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = entry.message,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugCrashTab(onStatus: (String) -> Unit) {
    val clipboard = LocalClipboardManager.current
    var crashTrace by remember { mutableStateOf(DebugCrashStore.getLastCrash()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "crash_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassButton(
                    text = "Copy Trace",
                    icon = Icons.Default.ContentCopy,
                    enabled = crashTrace != null,
                    variant = GlassButtonVariant.GLASS,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        crashTrace?.let {
                            clipboard.setText(AnnotatedString(it))
                            onStatus("Copied crash trace")
                        }
                    }
                )
                GlassButton(
                    text = "Clear",
                    icon = Icons.Default.Delete,
                    enabled = crashTrace != null,
                    variant = GlassButtonVariant.DESTRUCTIVE,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        DebugCrashStore.clearLastCrash()
                        crashTrace = null
                        onStatus("Cleared saved crash trace")
                    }
                )
            }
        }
        item(key = "crash_body") {
            val tokens = LocalGlassTokens.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(tokens.sheetTint, tokens.shapeMd)
                    .border(tokens.borderWidth, tokens.borderMid, tokens.shapeMd)
                    .padding(16.dp)
            ) {
                Text(
                    text = crashTrace ?: "No saved uncaught crash trace found.",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private fun fmtTwoDecimals(value: Float): String = ((value * 100f).roundToInt() / 100f).toString()
