package ui.screens.more

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.platform.BuildEnvironment
import data.profile.ProfileRepository
import data.profile.UserProfile
import data.settings.SettingsRepository
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ui.components.PanelBottomNavBar
import ui.components.PanelTab
import ui.components.SectionHeader
import ui.components.SettingsGroup
import ui.components.SettingsRow
import ui.components.SettingsSeparator
import ui.glass.glassSource
import ui.glass.rememberPanelGlassState
import ui.theme.LocalGlassTokens
import ui.screens.browse.BrowseScreen
import ui.screens.glasslab.GlassLabScreen
import ui.screens.library.LibraryScreen
import ui.screens.maintab.MainTabScreen
import ui.screens.profile.ProfileScreen
import ui.screens.settings.AboutSettingsScreen
import ui.screens.settings.AppearanceSettingsScreen
import ui.screens.settings.BackupSettingsScreen
import ui.screens.settings.DownloadsSettingsScreen
import ui.screens.settings.LibrarySettingsScreen
import ui.screens.settings.GlobalReaderSettingsScreen
import ui.screens.settings.SourcesSettingsScreen
import ui.screens.settings.StorageSettingsScreen
import ui.screens.updates.UpdatesScreen
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import ui.theme.PanelBackground
import ui.theme.PanelSurfaceGlassHigh
import ui.theme.PanelTheme
import ui.theme.TextMuted
import ui.theme.TextPrimary
import ui.theme.TextSecondary

class MoreScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val profileRepository: ProfileRepository = koinInject()
        val settingsRepository: SettingsRepository = koinInject()

        val profile by profileRepository.profile.collectAsState()
        val themeMode by settingsRepository.themeMode.collectAsState()
        val cacheSize by settingsRepository.cacheSize.collectAsState()
        val isIncognito by settingsRepository.incognitoMode.collectAsState()

        val pushUnique: (Screen) -> Unit = { target ->
            if (navigator.lastItem::class != target::class) {
                navigator.push(target)
            }
        }

        MoreScreenContent(
            profile = profile,
            themeModeName = when (themeMode) {
                ui.theme.ThemeMode.SYSTEM -> "System"
                ui.theme.ThemeMode.DARK -> "Dark Navy"
                ui.theme.ThemeMode.OLED_BLACK -> "OLED Black"
            },
            cacheSize = cacheSize,
            isIncognito = isIncognito,
            showGlassLab = BuildEnvironment.isDebug,
            onToggleIncognito = { settingsRepository.setIncognitoMode(it) },
            onOpenProfile = { pushUnique(ProfileScreen()) },
            onNavigateAppearance = { pushUnique(AppearanceSettingsScreen()) },
            onNavigateReader = { pushUnique(GlobalReaderSettingsScreen()) },
            onNavigateLibrary = { pushUnique(LibrarySettingsScreen()) },
            onNavigateDownloads = { pushUnique(DownloadsSettingsScreen()) },
            onNavigateSources = { pushUnique(SourcesSettingsScreen()) },
            onNavigateBackup = { pushUnique(BackupSettingsScreen()) },
            onNavigateStorage = { pushUnique(StorageSettingsScreen()) },
            onNavigateAbout = { pushUnique(AboutSettingsScreen()) },
            onNavigateGlassLab = { if (BuildEnvironment.isDebug) pushUnique(GlassLabScreen()) },
            onNavigateDebugTools = { if (BuildEnvironment.isDebug) pushUnique(ui.screens.debug.DebugToolsScreen()) },
            onTabSelected = { tab ->
                when (tab) {
                    PanelTab.LIBRARY -> navigator.replaceAll(MainTabScreen(PanelTab.LIBRARY))
                    PanelTab.UPDATES -> navigator.replaceAll(MainTabScreen(PanelTab.UPDATES))
                    PanelTab.BROWSE -> navigator.replaceAll(MainTabScreen(PanelTab.BROWSE))
                    PanelTab.MORE -> {} // Current
                }
            }
        )
    }
}

@Composable
fun MoreScreenContent(
    profile: UserProfile,
    themeModeName: String,
    cacheSize: String,
    isIncognito: Boolean = false,
    showGlassLab: Boolean = BuildEnvironment.isDebug,
    onToggleIncognito: (Boolean) -> Unit = {},
    onOpenProfile: () -> Unit,
    onNavigateAppearance: () -> Unit,
    onNavigateReader: () -> Unit,
    onNavigateLibrary: () -> Unit,
    onNavigateDownloads: () -> Unit,
    onNavigateSources: () -> Unit,
    onNavigateBackup: () -> Unit,
    onNavigateStorage: () -> Unit,
    onNavigateAbout: () -> Unit,
    onNavigateGlassLab: () -> Unit = {},
    onNavigateDebugTools: () -> Unit = {},
    onTabSelected: (PanelTab) -> Unit,
    showBottomBar: Boolean = true,
    sharedGlassState: ui.glass.PanelGlassState? = null,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberLazyListState()
    val glassState = sharedGlassState ?: rememberPanelGlassState()
    val bgGlassState = rememberPanelGlassState()
    val tokens = LocalGlassTokens.current
    ui.glass.BindGlassScrollState(glassState, scrollState)
    ui.glass.BindGlassScrollState(bgGlassState, scrollState)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Sibling background layer as glass source (never an ancestor of glassSurface)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .glassSource(bgGlassState)
        )
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .fillMaxSize()
                .let { if (sharedGlassState == null) it.glassSource(glassState) else it },
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = 16.dp, bottom = 124.dp)
        ) {
            // Screen Header Title
            item {
                Box(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "More",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Profile Header Row (avatar + name + chevron, whole row tappable)
            item {
                Box(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    SettingsGroup(glassState = bgGlassState) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                                    role = Role.Button,
                                    onClick = onOpenProfile
                                )
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ui.components.ProfileAvatarContent(
                                    profile = profile,
                                    initialsFontSize = 20.sp,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, tokens.borderMid, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile.name,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = profile.memberSince,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "View Profile",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            // Experience Settings Group
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                ) {
                    SectionHeader(text = "Preferences")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SettingsGroup(glassState = bgGlassState) {
                            SettingsRow.Toggle(
                                title = "Incognito Mode",
                                subtitle = "Pauses reading history and chapter progress",
                                checked = isIncognito,
                                onCheckedChange = onToggleIncognito
                            )
                            SettingsSeparator()
                            SettingsRow.Navigation(
                                title = "Appearance",
                                subtitle = "Theme, accent colors, glass & motion",
                                value = themeModeName,
                                icon = Icons.Default.Palette,
                                onClick = onNavigateAppearance
                            )
                            SettingsSeparator()
                            SettingsRow.Navigation(
                                title = "Reader",
                                subtitle = "Modes, padding, typography & novel",
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                onClick = onNavigateReader
                            )
                            SettingsSeparator()
                            SettingsRow.Navigation(
                                title = "Library",
                                subtitle = "Categories, unread counts & intervals",
                                icon = Icons.Default.ViewCarousel,
                                onClick = onNavigateLibrary
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isIncognito,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Incognito active — history and reading progress are paused.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            // Content & Storage Group
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                ) {
                    SectionHeader(text = "Data & Connectivity")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SettingsGroup(glassState = bgGlassState) {
                            SettingsRow.Navigation(
                                title = "Downloads",
                                subtitle = "Queue concurrency & storage rules",
                                icon = Icons.Default.CloudDownload,
                                onClick = onNavigateDownloads
                            )
                            SettingsSeparator()
                            SettingsRow.Navigation(
                                title = "Sources & Extensions",
                                subtitle = "Repositories, languages & filters",
                                icon = Icons.Default.Extension,
                                onClick = onNavigateSources
                            )
                            SettingsSeparator()
                            SettingsRow.Navigation(
                                title = "Backup & Restore",
                                subtitle = "Import and export reading archives",
                                icon = Icons.Default.Save,
                                onClick = onNavigateBackup
                            )
                            SettingsSeparator()
                            SettingsRow.Navigation(
                                title = "Storage",
                                subtitle = "Cache cleanup and database management",
                                value = cacheSize,
                                icon = Icons.Default.Storage,
                                onClick = onNavigateStorage
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            // Application
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                ) {
                    SectionHeader(text = "About")
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        SettingsGroup(glassState = bgGlassState) {
                            SettingsRow.Navigation(
                                title = "About Dokuha",
                                value = "v1.0.0",
                                icon = Icons.Default.Info,
                                onClick = onNavigateAbout
                            )
                            if (showGlassLab) {
                                SettingsSeparator()
                                SettingsRow.Navigation(
                                    title = "Liquid Glass Lab",
                                    subtitle = "iOS 26 optical lens parameter tuner",
                                    value = "Debug",
                                    icon = Icons.Default.Science,
                                    onClick = onNavigateGlassLab
                                )
                                SettingsSeparator()
                                SettingsRow.Navigation(
                                    title = "Debug Tools & UI Tuner",
                                    subtitle = "Button sizes, padding, FPS, network & crash logs",
                                    value = "Debug",
                                    icon = Icons.Default.Science,
                                    onClick = onNavigateDebugTools
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Navigation Bar
        if (showBottomBar) {
            PanelBottomNavBar(
                selectedTab = PanelTab.MORE,
                onTabSelected = onTabSelected,
                glassState = glassState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            )
        }
    }
}

@Preview
@Composable
fun MoreScreenPreview() {
    PanelTheme {
        MoreScreenContent(
            profile = UserProfile(),
            themeModeName = "Dark Navy",
            cacheSize = "324 MB",
            onOpenProfile = {},
            onNavigateAppearance = {},
            onNavigateReader = {},
            onNavigateLibrary = {},
            onNavigateDownloads = {},
            onNavigateSources = {},
            onNavigateBackup = {},
            onNavigateStorage = {},
            onNavigateAbout = {},
            onTabSelected = {}
        )
    }
}
