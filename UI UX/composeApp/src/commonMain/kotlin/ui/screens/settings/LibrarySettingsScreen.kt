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
// 3. LIBRARY SETTINGS SCREEN
// ==========================================
class LibrarySettingsScreen : Screen {
    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repo: SettingsRepository = koinInject()
        val categoryRepo: data.library.CategoryRepository = koinInject()

        val defaultCategory by repo.defaultCategory.collectAsState()
        val categories by categoryRepo.categories.collectAsState()
        val showUnreadCount by repo.showUnreadCount.collectAsState()
        val detailFabOnLeft by repo.detailFabOnLeft.collectAsState()
        val showChapterThumbnails by repo.showChapterThumbnails.collectAsState()
        val updateOnAppLaunch by repo.updateOnAppLaunch.collectAsState()
        val updateInterval by repo.updateInterval.collectAsState()

        var isIntervalSheetVisible by rememberSaveable { mutableStateOf(false) }
        var isDefaultCategorySheetVisible by rememberSaveable { mutableStateOf(false) }
        val scrollState = rememberLazyListState()

        PlatformBackHandler(enabled = isIntervalSheetVisible) {
            isIntervalSheetVisible = false
        }
        PlatformBackHandler(enabled = isDefaultCategorySheetVisible) {
            isDefaultCategorySheetVisible = false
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
                contentPadding = PaddingValues(top = 64.dp, bottom = 48.dp)
            ) {
                item {
                    Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                        SectionHeader(text = "Shelves & Badges")
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            SettingsGroup {
                                SettingsRow.Navigation(
                                    title = "Default category",
                                    value = defaultCategory,
                                    onClick = { isDefaultCategorySheetVisible = true }
                                )
                                SettingsSeparator()
                                SettingsRow.Toggle(
                                    title = "Show unread count",
                                    subtitle = "Displays numeric unread chapter count on covers",
                                    checked = showUnreadCount,
                                    onCheckedChange = { repo.setShowUnreadCount(it) }
                                )
                                SettingsRow.Toggle(
                                    title = "Dock Read button on left",
                                    subtitle = "Places the floating Resume/Read button on the left side for one-handed use",
                                    checked = detailFabOnLeft,
                                    onCheckedChange = { repo.setDetailFabOnLeft(it) }
                                )
                                SettingsRow.Toggle(
                                    title = "Show chapter thumbnails",
                                    subtitle = "Previews the first page on downloaded comic chapters",
                                    checked = showChapterThumbnails,
                                    onCheckedChange = { repo.setShowChapterThumbnails(it) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                item {
                    Column(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                        SectionHeader(text = "Automated Updates")
                        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                            SettingsGroup {
                                SettingsRow.Toggle(
                                    title = "Update on app launch",
                                    checked = updateOnAppLaunch,
                                    onCheckedChange = { repo.setUpdateOnAppLaunch(it) }
                                )
                                SettingsSeparator()
                                SettingsRow.Navigation(
                                    title = "Update interval",
                                    value = updateInterval.label,
                                    onClick = { isIntervalSheetVisible = true }
                                )
                            }
                        }
                    }
                }
            }

            GlassCollapsingTopBar(
                title = "Library Settings",
                onBack = { navigator.pop() },
                scrollOffset = scrollState.collapsingScrollOffset()
            )

            if (isIntervalSheetVisible) {
                ModalBottomSheet(
                    onDismissRequest = { isIntervalSheetVisible = false },
                    sheetState = rememberModalBottomSheetState(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = BottomSheetShape
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Update Interval",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        UpdateInterval.entries.forEach { interval ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable(role = Role.Button) {
                                        repo.setUpdateInterval(interval)
                                        when (interval) {
                                            UpdateInterval.MANUAL -> core.updates.LibraryUpdateScheduler.cancel()
                                            UpdateInterval.EVERY_12_HOURS -> core.updates.LibraryUpdateScheduler.schedulePeriodicUpdates(12L)
                                            UpdateInterval.DAILY -> core.updates.LibraryUpdateScheduler.schedulePeriodicUpdates(24L)
                                            UpdateInterval.EVERY_2_DAYS -> core.updates.LibraryUpdateScheduler.schedulePeriodicUpdates(48L)
                                            UpdateInterval.WEEKLY -> core.updates.LibraryUpdateScheduler.schedulePeriodicUpdates(168L)
                                        }
                                        isIntervalSheetVisible = false
                                    }
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val primaryColor = MaterialTheme.colorScheme.primary
                                Text(
                                    text = interval.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (interval == updateInterval) primaryColor else MaterialTheme.colorScheme.onSurface
                                )
                                if (interval == updateInterval) {
                                    Text("✓", color = primaryColor, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (isDefaultCategorySheetVisible) {
                val categoryOptions = remember(categories) {
                    (listOf("Default") + categories.map { it.name }).distinct()
                }
                ModalBottomSheet(
                    onDismissRequest = { isDefaultCategorySheetVisible = false },
                    sheetState = rememberModalBottomSheetState(),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = BottomSheetShape
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Default Category",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        categoryOptions.forEach { categoryName ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable(role = Role.Button) {
                                        repo.setDefaultCategory(categoryName)
                                        isDefaultCategorySheetVisible = false
                                    }
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val primaryColor = MaterialTheme.colorScheme.primary
                                Text(
                                    text = categoryName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (categoryName == defaultCategory) primaryColor else MaterialTheme.colorScheme.onSurface
                                )
                                if (categoryName == defaultCategory) {
                                    Text("✓", color = primaryColor, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

