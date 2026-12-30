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
// 2. READER SETTINGS SCREEN (GLOBAL)
// ==========================================
typealias ReaderSettingsScreen = GlobalReaderSettingsScreen

class GlobalReaderSettingsScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repo: SettingsRepository = koinInject()

        val defaultReadingMode by repo.defaultReadingMode.collectAsState()
        val sidePadding by repo.sidePadding.collectAsState()
        val brightness by repo.brightness.collectAsState()
        val cropBorders by repo.cropBorders.collectAsState()
        val keepScreenOn by repo.keepScreenOn.collectAsState()
        val autoMarkReadOnFinish by repo.autoMarkReadOnFinish.collectAsState()

        val novelFont by repo.novelFont.collectAsState()
        val novelFontSize by repo.novelFontSize.collectAsState()
        val novelLineHeight by repo.novelLineHeight.collectAsState()
        val novelTheme by repo.novelTheme.collectAsState()

        GlobalReaderSettingsScreenContent(
            defaultReadingMode = defaultReadingMode,
            sidePadding = sidePadding,
            brightness = brightness,
            cropBorders = cropBorders,
            keepScreenOn = keepScreenOn,
            autoMarkReadOnFinish = autoMarkReadOnFinish,
            novelFont = novelFont,
            novelFontSize = novelFontSize,
            novelLineHeight = novelLineHeight,
            novelTheme = novelTheme,
            onBack = { navigator.pop() },
            onSelectReadingMode = { repo.setDefaultReadingMode(it) },
            onChangeSidePadding = { repo.setSidePadding(it) },
            onChangeBrightness = { repo.setBrightness(it) },
            onToggleCropBorders = { repo.setCropBorders(it) },
            onToggleKeepScreenOn = { repo.setKeepScreenOn(it) },
            onToggleAutoMarkReadOnFinish = { repo.setAutoMarkReadOnFinish(it) },
            onSelectNovelTheme = { repo.setNovelTheme(it) },
            onChangeNovelFontSize = { repo.setNovelFontSize(it) },
            onChangeNovelLineHeight = { repo.setNovelLineHeight(it) }
        )
    }
}

@Composable
fun GlobalReaderSettingsScreenContent(
    defaultReadingMode: DefaultReadingMode,
    sidePadding: Float,
    brightness: Float,
    cropBorders: Boolean,
    keepScreenOn: Boolean,
    novelFont: NovelFont,
    novelFontSize: Float,
    novelLineHeight: Float,
    novelTheme: NovelReaderTheme,
    onBack: () -> Unit,
    onSelectReadingMode: (DefaultReadingMode) -> Unit,
    onChangeSidePadding: (Float) -> Unit,
    onChangeBrightness: (Float) -> Unit,
    onToggleCropBorders: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onSelectNovelTheme: (NovelReaderTheme) -> Unit,
    onChangeNovelFontSize: (Float) -> Unit,
    onChangeNovelLineHeight: (Float) -> Unit,
    modifier: Modifier = Modifier,
    autoMarkReadOnFinish: Boolean = true,
    onToggleAutoMarkReadOnFinish: (Boolean) -> Unit = {}
) {
    val scrollState = rememberLazyListState()

    Box(
        modifier = modifier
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
            // Reading Mode Segmented
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SectionHeader(text = "Default Reading Mode")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        GlassSegmentedControl(
                            items = DefaultReadingMode.entries,
                            selectedIndex = defaultReadingMode.ordinal,
                            onItemSelected = { onSelectReadingMode(DefaultReadingMode.entries[it]) },
                            labelProvider = { it.label }
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // Layout & Display Controls
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SectionHeader(text = "Viewer Adjustments")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SettingsGroup {
                            SettingsRow.Slider(
                                title = "Side Padding",
                                value = sidePadding,
                                valueRange = 0f..0.3f,
                                onValueChange = onChangeSidePadding,
                                valueDisplay = "${(sidePadding * 100).roundToInt()}%"
                            )
                            SettingsSeparator()
                            SettingsRow.Slider(
                                title = "Screen Brightness",
                                value = brightness,
                                valueRange = 0.1f..1.0f,
                                onValueChange = onChangeBrightness,
                                valueDisplay = "${(brightness * 100).roundToInt()}%"
                            )
                            SettingsSeparator()
                            SettingsRow.Toggle(
                                title = "Crop borders",
                                checked = cropBorders,
                                onCheckedChange = onToggleCropBorders
                            )
                            SettingsSeparator()
                            SettingsRow.Toggle(
                                title = "Keep screen on",
                                checked = keepScreenOn,
                                onCheckedChange = onToggleKeepScreenOn
                            )
                            SettingsSeparator()
                            SettingsRow.Toggle(
                                title = stringResource(Res.string.reader_auto_mark_read_title),
                                subtitle = stringResource(Res.string.reader_auto_mark_read_subtitle),
                                checked = autoMarkReadOnFinish,
                                onCheckedChange = onToggleAutoMarkReadOnFinish
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // Novel Reader Typography & Themes
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SectionHeader(text = "Novel Typography & Colorway")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SettingsGroup {
                            // Novel Theme Segmented (48dp touch targets + FlowRow for 320dp/2x font)
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Reading Theme",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    NovelReaderTheme.entries.forEach { theme ->
                                        val isSelected = novelTheme == theme
                                        val bg = when (theme) {
                                            NovelReaderTheme.LIGHT -> Color(0xFFF7F1DF)
                                            NovelReaderTheme.DARK -> Color(0xFF141926)
                                            NovelReaderTheme.SEPIA -> Color(0xFF261D17)
                                            NovelReaderTheme.OLED -> Color(0xFF000000)
                                        }
                                        val primaryColor = MaterialTheme.colorScheme.primary
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .semantics { contentDescription = "${theme.name} theme" }
                                                .clickable(role = Role.Button) { onSelectNovelTheme(theme) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(bg)
                                                    .border(
                                                        width = if (isSelected) 2.5.dp else 1.dp,
                                                        color = if (isSelected) primaryColor else LocalGlassTokens.current.borderMid,
                                                        shape = CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                            SettingsSeparator()
                            SettingsRow.Slider(
                                title = "Font Size",
                                value = novelFontSize,
                                valueRange = 12f..26f,
                                onValueChange = onChangeNovelFontSize,
                                valueDisplay = "${novelFontSize.roundToInt()} pt"
                            )
                            SettingsSeparator()
                            SettingsRow.Slider(
                                title = "Line Height",
                                value = novelLineHeight,
                                valueRange = 1.2f..2.2f,
                                onValueChange = onChangeNovelLineHeight,
                                valueDisplay = "${(novelLineHeight * 10f).roundToInt() / 10f}x"
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            // Novel Live Preview Box
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SectionHeader(text = "Novel Live Preview")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        val previewBg = when (novelTheme) {
                            NovelReaderTheme.LIGHT -> ReadingCreamBg
                            NovelReaderTheme.DARK -> ReadingDarkBg
                            NovelReaderTheme.SEPIA -> ReadingSepiaBg
                            NovelReaderTheme.OLED -> ReadingOledBg
                        }
                        val previewText = when (novelTheme) {
                            NovelReaderTheme.LIGHT -> ReadingCreamText
                            NovelReaderTheme.DARK -> Color(0xFFE2E8F0)
                            NovelReaderTheme.SEPIA -> ReadingSepiaText
                            NovelReaderTheme.OLED -> ReadingOledText
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(previewBg)
                                .border(1.dp, LocalGlassTokens.current.borderMid, RoundedCornerShape(16.dp))
                                .padding(20.dp)
                        ) {
                            Text(
                                text = "The silver airship drifted soundlessly beneath the fractured clouds. From this height, the ruins of the forgotten city looked like broken teeth against the midnight horizon. He adjusted his gloves and stared into the dark.",
                                fontSize = novelFontSize.sp,
                                lineHeight = (novelFontSize * novelLineHeight).sp,
                                color = previewText
                            )
                        }
                    }
                }
            }
        }

        GlassCollapsingTopBar(
            title = "Reader Settings",
            onBack = onBack,
            scrollOffset = scrollState.collapsingScrollOffset()
        )
    }
}

