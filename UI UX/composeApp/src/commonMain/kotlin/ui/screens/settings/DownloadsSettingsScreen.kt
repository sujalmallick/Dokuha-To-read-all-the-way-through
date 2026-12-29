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
// 4. DOWNLOADS SETTINGS SCREEN
// ==========================================
class DownloadsSettingsScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repo: SettingsRepository = koinInject()

        val downloadOnlyOnWifi by repo.downloadOnlyOnWifi.collectAsState()
        val deleteAfterReading by repo.deleteAfterReading.collectAsState()
        val concurrentDownloads by repo.concurrentDownloads.collectAsState()
        val downloadLocation by repo.downloadLocation.collectAsState()

        val scrollState = rememberLazyListState()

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
                contentPadding = PaddingValues(top = 64.dp, bottom = 48.dp)
            ) {
                item {
                    Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                        SectionHeader(text = "Network & Storage Rules")
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            SettingsGroup {
                                SettingsRow.Toggle(
                                    title = "Download only on Wi-Fi",
                                    checked = downloadOnlyOnWifi,
                                    onCheckedChange = { repo.setDownloadOnlyOnWifi(it) }
                                )
                                SettingsSeparator()
                                SettingsRow.Toggle(
                                    title = "Delete after reading",
                                    subtitle = "Automatically removes chapter files upon finishing",
                                    checked = deleteAfterReading,
                                    onCheckedChange = { repo.setDeleteAfterReading(it) }
                                )
                                SettingsSeparator()
                                SettingsRow.Slider(
                                    title = "Concurrency Limit",
                                    value = concurrentDownloads.toFloat(),
                                    valueRange = 1f..5f,
                                    onValueChange = { repo.setConcurrentDownloads(it.roundToInt().coerceIn(1, 5)) },
                                    valueDisplay = "$concurrentDownloads"
                                )
                                SettingsSeparator()
                                SettingsRow.Navigation(
                                    title = "Download location",
                                    value = downloadLocation,
                                    onClick = {
                                        val presets = core.download.DownloadLocationPresets.forPlatform(!core.platform.PlatformInfo.isAndroid)
                                        val normalized = if (downloadLocation == "Internal storage / Dokuha / Downloads") {
                                            core.download.DownloadLocationPresets.INTERNAL
                                        } else {
                                            downloadLocation
                                        }
                                        val currentIdx = presets.indexOf(normalized)
                                        val nextIdx = if (currentIdx >= 0) (currentIdx + 1) % presets.size else 1.coerceAtMost(presets.lastIndex)
                                        repo.setDownloadLocation(presets[nextIdx])
                                    }
                                )
                            }
                        }
                    }
                }
            }

            GlassCollapsingTopBar(
                title = "Downloads",
                onBack = { navigator.pop() },
                scrollOffset = scrollState.collapsingScrollOffset()
            )
        }
    }
}

