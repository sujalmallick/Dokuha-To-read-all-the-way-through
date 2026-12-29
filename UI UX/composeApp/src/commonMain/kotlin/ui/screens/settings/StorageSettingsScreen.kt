package ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import core.logging.AppCoroutineExceptionHandler
import core.logging.launchSafe
import core.platform.PlatformBackHandler
import ui.theme.BadgeRed
import ui.glass.GlassQualitySetting
import ui.theme.LocalGlassTokens
import kotlin.math.roundToInt
import ui.theme.GlassBorder
import ui.theme.TextMuted
import ui.theme.TextPrimary
import ui.theme.TextSecondary
import ui.theme.TextTertiary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.extensions.ExtensionRepoValidator
import core.platform.PlatformInfo
import data.settings.AppLogoStyle
import data.settings.SplashMotionStyle
import ui.screens.splash.SplashScreen
import ui.screens.splash.SplashScreenContent
import androidx.compose.runtime.key
import ui.theme.CapsuleShape
import data.settings.ExtensionRepo
import data.settings.DefaultReadingMode
import data.settings.NovelFont
import data.settings.NovelReaderTheme
import data.settings.REPOSITORY_SECURITY_WARNING
import data.settings.SettingsRepository
import data.settings.UpdateInterval
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import panelreader.composeapp.generated.resources.Res
import panelreader.composeapp.generated.resources.appearance_haptics_subtitle
import panelreader.composeapp.generated.resources.appearance_haptics_title
import panelreader.composeapp.generated.resources.reader_auto_mark_read_subtitle
import panelreader.composeapp.generated.resources.reader_auto_mark_read_title
import ui.components.GlassCollapsingTopBar
import ui.components.GlassConfirmDialog
import ui.components.GlassSegmentedControl
import ui.components.DokuhaLogo
import ui.components.SectionHeader
import ui.components.SettingsGroup
import ui.components.SettingsRow
import ui.components.SettingsSeparator
import data.mock.PanelRepository
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import ui.theme.BottomSheetShape
import ui.theme.GlassBorder
import ui.theme.PanelAccentColors
import ui.theme.PanelBackground
import ui.theme.PanelSurface
import ui.theme.PanelSurfaceGlassHigh
import ui.theme.PanelTheme
import ui.theme.ReadingCreamBg
import ui.theme.ReadingCreamText
import ui.theme.ReadingDarkBg
import ui.theme.ReadingOledBg
import ui.theme.ReadingOledText
import ui.theme.ReadingSepiaBg
import ui.theme.ReadingSepiaText
import ui.theme.TextMuted
import ui.theme.TextPrimary
import ui.theme.TextSecondary
import ui.theme.ThemeMode


// ==========================================
// 7. STORAGE SETTINGS SCREEN (MINIMAL & MODERN)
// ==========================================
internal fun formatExtensionStorageBytes(bytes: Long): String {
    val kb = bytes / 1024.0
    return when {
        bytes <= 0L -> "0 KB"
        kb < 1024.0 -> "${kb.roundToInt().coerceAtLeast(1)} KB"
        else -> {
            val mbTenths = ((kb / 1024.0) * 10).roundToInt()
            "${mbTenths / 10}.${mbTenths % 10} MB"
        }
    }
}

class StorageSettingsScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repo: SettingsRepository = koinInject()
        val downloadManager: data.download.DownloadManager = koinInject()
        val storageStats by downloadManager.storageInfo.collectAsState()
        val primaryColor = MaterialTheme.colorScheme.primary

        val cacheSize by repo.cacheSize.collectAsState()
        val totalDownloadsMb = (storageStats.mangaMb + storageStats.manhwaMb + storageStats.novelsMb + storageStats.othersMb)
        val formattedDownloads = if (totalDownloadsMb >= 1024f) {
            val gbTenths = ((totalDownloadsMb / 1024f) * 10).toInt()
            "${gbTenths / 10}.${gbTenths % 10} GB"
        } else {
            "${totalDownloadsMb.toInt()} MB"
        }
        val freeGb = (storageStats.totalGb - storageStats.usedGb).coerceAtLeast(0f)
        val freeGbText = "${freeGb.toInt()} GB free of ${storageStats.totalGb.toInt()} GB"

        val koin = org.koin.compose.getKoin()
        val panelRepository: data.mock.PanelRepository? = remember(koin) { koin.getOrNull() }
        val extensionManager: core.extensions.ExtensionManager? = remember(koin) { koin.getOrNull() }
        val installedExtensions by (
            extensionManager?.installedExtensions
                ?: remember { kotlinx.coroutines.flow.flowOf(emptyList()) }
            ).collectAsState(initial = emptyList())
        val extensionStorageLabel = remember(installedExtensions, extensionManager) {
            formatExtensionStorageBytes(extensionManager?.getInstalledExtensionsStorageBytes() ?: 0L)
        }
        val coroutineScope = rememberCoroutineScope { AppCoroutineExceptionHandler }
        val scrollState = rememberLazyListState()
        val tokens = LocalGlassTokens.current
        var isClearCacheDialogVisible by rememberSaveable { mutableStateOf(false) }
        var isClearHistoryDialogVisible by rememberSaveable { mutableStateOf(false) }

        PlatformBackHandler(enabled = isClearCacheDialogVisible) {
            isClearCacheDialogVisible = false
        }
        PlatformBackHandler(enabled = isClearHistoryDialogVisible) {
            isClearHistoryDialogVisible = false
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            LazyColumn(
                state = scrollState,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(top = 74.dp, bottom = 48.dp)
            ) {
                // Storage Overview Hero Card
                item {
                    Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                        SectionHeader(text = "App Footprint")
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(tokens.regularTint)
                                    .border(1.dp, tokens.borderMid, RoundedCornerShape(20.dp))
                                    .padding(20.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "TOTAL ESTIMATED FOOTPRINT",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = formattedDownloads,
                                            style = MaterialTheme.typography.headlineLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "downloaded · $freeGbText",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.align(Alignment.Bottom).padding(bottom = 5.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))

                                    // Multi-segment Storage Bar
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(tokens.clearTint)
                                    ) {
                                        val isCacheEmpty = cacheSize == "0 MB" || cacheSize.isBlank()
                                        if (!isCacheEmpty) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(0.70f)
                                                    .fillMaxHeight()
                                                    .background(primaryColor)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(0.20f)
                                                .fillMaxHeight()
                                                .background(ui.theme.StatusOngoingGreen)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(0.10f)
                                                .fillMaxHeight()
                                                .background(Color(0xFF60A5FA))
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Legend Row
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StorageLegendItem(color = primaryColor, label = "Cache", value = cacheSize)
                                        StorageLegendItem(color = ui.theme.StatusOngoingGreen, label = "Downloads", value = formattedDownloads)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                // Itemized Detailed Storage Rows
                item {
                    Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                        SectionHeader(text = "Storage Breakdown")
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            SettingsGroup {
                                // Row 1: Image Cache
                                StorageActionRow(
                                    title = "Temporary Image Cache",
                                    subtitle = "Cached covers, chapter slices, and web reader pages",
                                    sizeLabel = cacheSize,
                                    actionLabel = "Clear",
                                    onAction = { isClearCacheDialogVisible = true }
                                )
                                SettingsSeparator()

                                // Row 2: Reading History
                                StorageActionRow(
                                    title = "Reading History & Progress",
                                    subtitle = "Chronological reading events and completion timestamps",
                                    sizeLabel = "Timeline",
                                    actionLabel = "Clear",
                                    onAction = { isClearHistoryDialogVisible = true }
                                )
                                SettingsSeparator()

                                // Row 3: Installed Extensions
                                StorageActionRow(
                                    title = "Installed Extensions",
                                    subtitle = "${installedExtensions.size} extension${if (installedExtensions.size == 1) "" else "s"} stored locally",
                                    sizeLabel = extensionStorageLabel,
                                    actionLabel = "Manage",
                                    onAction = { navigator.push(ui.screens.extensions.ExtensionsScreen()) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                // Advisory Note
                item {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.clearTint)
                                .border(0.5.dp, tokens.borderMid, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp).padding(top = 1.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Offline downloads and library bookmarks are protected in secure persistent storage and will not be lost when clearing cache.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }

            GlassCollapsingTopBar(
                title = "Storage Management",
                onBack = { navigator.pop() },
                scrollOffset = scrollState.collapsingScrollOffset()
            )

            if (isClearCacheDialogVisible) {
                GlassConfirmDialog(
                    title = "Clear Cache?",
                    message = "This will delete all temporary chapter slices and downloaded images from local cache. Bookmarks and downloads will remain intact.",
                    confirmText = "Clear",
                    isDestructive = true,
                    onConfirm = { repo.clearCache() },
                    onDismiss = { isClearCacheDialogVisible = false }
                )
            }

            if (isClearHistoryDialogVisible) {
                GlassConfirmDialog(
                    title = "Clear Reading History?",
                    message = "Are you sure you want to clear your entire reading timeline? This action cannot be undone.",
                    confirmText = "Clear History",
                    isDestructive = true,
                    onConfirm = {
                        coroutineScope.launchSafe(
                            tag = "StorageSettings",
                            onError = {}
                        ) {
                            panelRepository?.clearAllHistory()
                        }
                    },
                    onDismiss = { isClearHistoryDialogVisible = false }
                )
            }
        }
    }
}

@Composable
private fun StorageLegendItem(
    color: Color,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StorageActionRow(
    title: String,
    subtitle: String,
    sizeLabel: String,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    val tokens = LocalGlassTokens.current
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 15.sp
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = sizeLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (actionLabel != null && onAction != null) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .background(tokens.clearTint)
                        .border(0.75.dp, tokens.borderMid, RoundedCornerShape(100.dp))
                        .clickable(role = Role.Button, onClick = onAction)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = BadgeRed
                    )
                }
            }
        }
    }
}

