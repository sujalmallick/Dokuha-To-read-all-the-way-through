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
// 1. APPEARANCE SETTINGS SCREEN
// ==========================================
class AppearanceSettingsScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repo: SettingsRepository = koinInject()

        val themeMode by repo.themeMode.collectAsState()
        val accentIndex by repo.accentColorIndex.collectAsState()
        val reduceGlass by repo.reduceGlass.collectAsState()
        val glassQuality by repo.glassQuality.collectAsState()
        val reduceMotion by repo.reduceMotion.collectAsState()
        val hapticsEnabled by repo.hapticsEnabled.collectAsState()
        val appLogoStyle by repo.appLogoStyle.collectAsState()

        AppearanceSettingsScreenContent(
            themeMode = themeMode,
            accentIndex = accentIndex,
            reduceGlass = reduceGlass,
            glassQuality = glassQuality,
            reduceMotion = reduceMotion,
            hapticsEnabled = hapticsEnabled,
            appLogoStyle = appLogoStyle,
            onBack = { navigator.pop() },
            onNavigateAppLogo = {
                if (navigator.lastItem::class != AppLogoSettingsScreen::class) {
                    navigator.push(AppLogoSettingsScreen())
                }
            },
            onSelectThemeMode = { repo.setThemeMode(it) },
            onSelectAccentIndex = { repo.setAccentColorIndex(it) },
            onToggleReduceGlass = { repo.setReduceGlass(it) },
            onSelectGlassQuality = { repo.setGlassQuality(it) },
            onToggleReduceMotion = { repo.setReduceMotion(it) },
            onToggleHapticsEnabled = { repo.setHapticsEnabled(it) }
        )
    }
}

@Composable
fun AppearanceSettingsScreenContent(
    themeMode: ThemeMode,
    accentIndex: Int,
    reduceGlass: Boolean,
    reduceMotion: Boolean,
    onBack: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectAccentIndex: (Int) -> Unit,
    onToggleReduceGlass: (Boolean) -> Unit,
    onToggleReduceMotion: (Boolean) -> Unit,
    glassQuality: GlassQualitySetting = GlassQualitySetting.AUTO,
    onSelectGlassQuality: (GlassQualitySetting) -> Unit = {},
    appLogoStyle: AppLogoStyle = AppLogoStyle.GLASSMORPHIC,
    onNavigateAppLogo: () -> Unit = {},
    hapticsEnabled: Boolean = true,
    onToggleHapticsEnabled: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberLazyListState()
    val tokens = LocalGlassTokens.current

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
            // Theme Selection: Segmented (System / Dark / White)
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SectionHeader(text = "Theme Mode")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        GlassSegmentedControl(
                            items = ThemeMode.entries,
                            selectedIndex = themeMode.ordinal,
                            onItemSelected = { onSelectThemeMode(ThemeMode.entries[it]) },
                            labelProvider = { it.displayLabel }
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // Accent Color Row (5 circles inside 48dp touch targets)
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SectionHeader(text = "Accent Color")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SettingsGroup {
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PanelAccentColors.forEachIndexed { index, color ->
                                    val isSelected = accentIndex == index
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .semantics { contentDescription = "Accent color ${index + 1}" }
                                            .clickable(role = Role.Button) { onSelectAccentIndex(index) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                                .border(
                                                    width = if (isSelected) 3.5.dp else 1.dp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onBackground else tokens.borderMid,
                                                    shape = CircleShape
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // App Logo Section
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SectionHeader(text = "App Logo & Splash Screen")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SettingsGroup {
                            SettingsRow.Navigation(
                                title = "App Logo & Splash Motion",
                                value = appLogoStyle.displayName,
                                onClick = onNavigateAppLogo
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // Accessibility & Motion Toggles
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SectionHeader(text = "Accessibility & Motion")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SettingsGroup {
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Text(
                                    text = "Glass quality",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = glassQuality.description,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                ui.components.glass.GlassSegmentedControl(
                                    options = GlassQualitySetting.entries,
                                    selected = glassQuality,
                                    onSelect = onSelectGlassQuality,
                                    labelOf = { it.label }
                                )
                            }
                            SettingsSeparator()
                            SettingsRow.Toggle(
                                title = "Reduce glass",
                                subtitle = "Replaces lens reflections with subtle opaque fills",
                                checked = reduceGlass,
                                onCheckedChange = onToggleReduceGlass
                            )
                            SettingsSeparator()
                            SettingsRow.Toggle(
                                title = "Reduce motion",
                                subtitle = "Disables spring physics and sliding transitions",
                                checked = reduceMotion,
                                onCheckedChange = onToggleReduceMotion
                            )
                            SettingsSeparator()
                            SettingsRow.Toggle(
                                title = stringResource(Res.string.appearance_haptics_title),
                                subtitle = stringResource(Res.string.appearance_haptics_subtitle),
                                checked = hapticsEnabled,
                                onCheckedChange = onToggleHapticsEnabled
                            )
                        }
                    }
                }
            }
        }

        GlassCollapsingTopBar(
            title = "Appearance",
            onBack = onBack,
            scrollOffset = scrollState.collapsingScrollOffset()
        )
    }
}

