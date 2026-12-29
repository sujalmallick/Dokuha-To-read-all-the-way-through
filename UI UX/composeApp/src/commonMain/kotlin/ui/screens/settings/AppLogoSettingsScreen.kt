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
// 1b. APP LOGO SETTINGS SCREEN
// ==========================================
class AppLogoSettingsScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repo: SettingsRepository = koinInject()
        val currentStyle by repo.appLogoStyle.collectAsState()
        val currentMotion by repo.splashMotionStyle.collectAsState()

        AppLogoSettingsScreenContent(
            selectedStyle = currentStyle,
            selectedMotion = currentMotion,
            onBack = { navigator.pop() },
            onSelectStyle = { repo.setAppLogoStyle(it) },
            onSelectMotion = { repo.setSplashMotionStyle(it) },
            onPreviewSplash = {
                if (navigator.lastItem::class != SplashScreen::class) {
                    navigator.push(SplashScreen(motionStyle = currentMotion, logoStyle = currentStyle, isPreview = true))
                }
            }
        )
    }
}

@Composable
fun AppLogoSettingsScreenContent(
    selectedStyle: AppLogoStyle,
    selectedMotion: SplashMotionStyle = SplashMotionStyle.LUNAR_SILVER_GLOW,
    onBack: () -> Unit,
    onSelectStyle: (AppLogoStyle) -> Unit,
    onSelectMotion: (SplashMotionStyle) -> Unit = {},
    onPreviewSplash: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberLazyListState()
    var replayKey by remember { mutableStateOf(0) }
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
            contentPadding = PaddingValues(top = 74.dp, bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // SECTION 1: LIVE MOTION PREVIEW HERO CARD
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SectionHeader(text = "Live Motion Preview")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(220.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF080808))
                            .border(1.dp, tokens.borderMid, RoundedCornerShape(20.dp))
                    ) {
                        key(replayKey, selectedStyle, selectedMotion) {
                            SplashScreenContent(
                                onFinished = {},
                                autoFinish = false,
                                logoStyle = selectedStyle,
                                motionStyle = selectedMotion,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Floating replay pill in top-right (48dp touch target)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(100.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = selectedMotion.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    .clickable(role = Role.Button) { replayKey++ },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Replay Motion",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // SECTION 2: LOGO EDITIONS
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SectionHeader(text = "Logo Edition")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AppLogoStyle.entries.forEach { style ->
                            val isSelected = style == selectedStyle
                            MinimalLogoCard(
                                style = style,
                                isSelected = isSelected,
                                onClick = { onSelectStyle(style) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }

            // SECTION 3: SPLASH SCREEN MOTION (6 CONCEPTS)
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    SectionHeader(text = "Splash Screen Motion (6 Concepts)")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SettingsGroup {
                            SplashMotionStyle.entries.forEachIndexed { index, motion ->
                                val isSelected = motion == selectedMotion
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable(role = Role.Button) { onSelectMotion(motion) }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        @OptIn(ExperimentalLayoutApi::class)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = motion.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (motion.isMobileOnly) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(100.dp))
                                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                                                        .border(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.40f), RoundedCornerShape(100.dp))
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "Android & iOS Only",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = motion.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isSelected) {
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                                if (index < SplashMotionStyle.entries.size - 1) {
                                    SettingsSeparator()
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // SECTION 4: PREVIEW FULLSCREEN SPLASH BUTTON
            item {
                Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(role = Role.Button, onClick = onPreviewSplash)
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Preview Fullscreen Splash",
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "The selected logo and motion style trigger automatically upon launch or preview.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    )
                }
            }
        }

        GlassCollapsingTopBar(
            title = "App Logo & Splash",
            onBack = onBack,
            scrollOffset = scrollState.collapsingScrollOffset()
        )
    }
}

@Composable
private fun MinimalLogoCard(
    style: AppLogoStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val borderColor = if (isSelected) primaryColor else tokens.borderMid
    val borderWidth = if (isSelected) 2.dp else 1.dp
    val bgColor = if (isSelected) tokens.regularTint else tokens.clearTint

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(bgColor)
            .border(borderWidth, borderColor, RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 24.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Prominent Logo preview
            DokuhaLogo(
                style = style,
                modifier = Modifier.size(88.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Edition Title
            Text(
                text = style.displayName.replace(" Edition", ""),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Active Pill or Subtle Status
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(primaryColor.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        letterSpacing = 0.5.sp
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

