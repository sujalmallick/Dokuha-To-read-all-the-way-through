package io.panel.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import core.download.DownloadStatus
import core.extensions.js.AntiBotChallengeRequest
import core.source.SourceChapter
import core.source.SourceManga
import data.settings.ReaderSettingsScope
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.components.AdaptiveReaderOptionSelector
import ui.components.AntiBotChallengeSheetContent
import ui.components.ButtonVariant
import ui.components.CategoryPillRow
import ui.components.ChapterRowItem
import ui.components.ContinueReadingCompactCard
import ui.components.DownloadQueueCard
import ui.components.ExtensionItemCard
import ui.components.GlassCollapsingTopBar
import ui.components.GlassSegmentedControl
import ui.components.GlassSwitch
import ui.components.HistoryItemCard
import ui.components.PanelBottomNavBar
import ui.components.PanelButton
import ui.components.PanelCircleIconButton
import ui.components.PanelTab
import ui.components.ReaderMaskedOverridesNotice
import ui.components.ReaderModeTile
import ui.components.ReaderResetOverridesControl
import ui.components.ReaderScopeToggle
import ui.components.SectionHeader
import ui.components.SettingLabelWithCustomBadge
import ui.components.SettingsGroup
import ui.components.SettingsRow
import ui.components.SettingsSeparator
import ui.components.SourceCard
import ui.components.StorageDonutChart
import ui.components.UpdateItemCard
import ui.components.glass.GlassDesignSystemGallery
import ui.components.glass.GlassDialog
import ui.theme.PanelTheme
import ui.theme.ThemeMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w420dp-h920dp-xhdpi")
class SharedComponentsScreenshotsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    private fun CommonComponentsGallery() {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassCollapsingTopBar(
                title = "Shared Components",
                onBack = {},
                scrollOffset = 60f
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelButton(
                    text = "Read Now",
                    trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                    variant = ButtonVariant.PRIMARY,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
                PanelCircleIconButton(
                    icon = Icons.Default.Bookmark,
                    contentDescription = "Bookmark",
                    onClick = {}
                )
            }

            CategoryPillRow(
                categories = listOf("All", "Manga", "Manhwa", "Novels"),
                selectedCategory = "Manga",
                onCategorySelected = {},
                onEditCategoriesClick = {}
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderModeTile(
                    title = "Webtoon",
                    icon = Icons.Default.ViewAgenda,
                    isSelected = true,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
                ReaderModeTile(
                    title = "Paged",
                    icon = Icons.Default.ViewColumn,
                    isSelected = false,
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
            }

            ChapterRowItem(
                title = "Chapter 42: Awakening",
                date = "Today",
                isDownloaded = true,
                onClick = {}
            )

            SourceCard(
                name = "MangaDex",
                type = "Manga",
                languages = listOf("EN", "JP", "ES"),
                onClick = {}
            )

            ExtensionItemCard(
                name = "Asura Scans",
                version = "v1.4.12",
                isInstalled = true,
                hasUpdate = true,
                lang = "EN",
                onActionClick = {},
                onDeleteClick = {}
            )

            UpdateItemCard(
                title = "Solo Leveling: Ragnarok",
                chapter = "Chapter 180",
                gradientIndex = 0,
                onResume = {},
                onClick = {},
                onDownloadClick = {}
            )

            HistoryItemCard(
                title = "Omniscient Reader's Viewpoint",
                chapter = "Chapter 214",
                timeText = "12m ago",
                progressText = "Page 8/24",
                gradientIndex = 1,
                onResume = {},
                onClick = {},
                onDelete = {}
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ContinueReadingCompactCard(
                    manga = SourceManga(url = "m/1", title = "Tower of God"),
                    chapter = SourceChapter(url = "c/1", name = "Ep. 590", chapterNumber = 590f),
                    progressText = "62%",
                    onResume = {},
                    onClick = {}
                )
                StorageDonutChart(
                    usedGb = 42.5f,
                    totalGb = 128f,
                    mangaMb = 14500f,
                    manhwaMb = 8200f,
                    novelsMb = 1950f,
                    othersMb = 17850f,
                    showLegend = true
                )
            }

            DownloadQueueCard(
                title = "The Beginning After The End",
                chapter = "Chapter 175",
                progress = 0.64f,
                downloadedMb = 16L,
                totalMb = 25L,
                etaMinutes = 2,
                isPaused = false,
                gradientIndex = 3,
                onPauseToggle = {},
                onClick = {},
                onCancel = {}
            )

            SectionHeader(text = "Settings & Reader Controls")
            SettingsGroup {
                SettingsRow.Navigation(
                    title = "Default Reading Mode",
                    value = "Webtoon",
                    onClick = {}
                )
                SettingsSeparator()
                SettingsRow.Toggle(
                    title = "Reduce Glass Effects",
                    checked = true,
                    onCheckedChange = {}
                )
                SettingsSeparator()
                SettingsRow.Slider(
                    title = "Brightness",
                    value = 0.72f,
                    onValueChange = {},
                    valueRange = 0f..1f
                )
                SettingsSeparator()
                SettingsRow.Action(
                    text = "Check for Updates",
                    secondaryText = "Just now",
                    onClick = {}
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassSwitch(checked = false, onCheckedChange = {})
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    GlassSegmentedControl(
                        items = listOf("Auto", "Balanced", "Reduced"),
                        selectedIndex = 1,
                        onItemSelected = {}
                    )
                }
            }

            ReaderScopeToggle(
                scope = ReaderSettingsScope.ALL_TITLES,
                overrideCount = 2,
                onScopeSelected = {}
            )
            AdaptiveReaderOptionSelector(
                items = listOf("Webtoon", "Left to Right", "Right to Left"),
                selectedIndex = 0,
                onItemSelected = {},
                labelProvider = { it }
            )
            SettingLabelWithCustomBadge(
                label = "Side Padding",
                isCustom = true,
                onReset = {}
            )
            ReaderMaskedOverridesNotice(
                visible = true,
                overrideCount = 2,
                onSwitchToThisTitle = {}
            )
            ReaderResetOverridesControl(
                pendingConfirm = true,
                onRequestReset = {},
                onCancelReset = {},
                onConfirmReset = {}
            )

            PanelBottomNavBar(
                selectedTab = PanelTab.LIBRARY,
                onTabSelected = {}
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    private fun captureGallery(
        widthDp: Dp,
        heightDp: Dp,
        fontScale: Float,
        isDark: Boolean,
        path: String,
        content: @Composable () -> Unit
    ) {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = fontScale)) {
                PanelTheme(
                    themeMode = if (isDark) ThemeMode.DARK else ThemeMode.SYSTEM,
                    darkTheme = isDark
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = widthDp, height = heightDp)
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        content()
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(path)
    }

    @Test
    fun commonAndGlass_320dp_1x_darkAndLight() {
        captureGallery(320.dp, 1900.dp, 1.0f, true, "screenshots/pr1_common_320dp_1x_dark.png") {
            CommonComponentsGallery()
        }
    }

    @Test
    fun commonAndGlass_320dp_1x_light() {
        captureGallery(320.dp, 1900.dp, 1.0f, false, "screenshots/pr1_common_320dp_1x_light.png") {
            CommonComponentsGallery()
        }
    }

    @Test
    fun commonAndGlass_320dp_1_3x_dark() {
        captureGallery(320.dp, 2100.dp, 1.3f, true, "screenshots/pr1_common_320dp_1_3x_dark.png") {
            CommonComponentsGallery()
        }
    }

    @Test
    fun commonAndGlass_320dp_1_3x_light() {
        captureGallery(320.dp, 2100.dp, 1.3f, false, "screenshots/pr1_common_320dp_1_3x_light.png") {
            CommonComponentsGallery()
        }
    }

    @Test
    fun commonAndGlass_320dp_2_0x_dark() {
        captureGallery(320.dp, 2500.dp, 2.0f, true, "screenshots/pr1_common_320dp_2_0x_dark.png") {
            CommonComponentsGallery()
        }
    }

    @Test
    fun commonAndGlass_320dp_2_0x_light() {
        captureGallery(320.dp, 2500.dp, 2.0f, false, "screenshots/pr1_common_320dp_2_0x_light.png") {
            CommonComponentsGallery()
        }
    }

    @Test
    fun glassGallery_320dp_2_0x_light() {
        captureGallery(320.dp, 920.dp, 2.0f, false, "screenshots/pr1_glass_320dp_2_0x_light.png") {
            GlassDesignSystemGallery(modifier = Modifier.fillMaxWidth())
        }
    }

    @Test
    @Config(qualifiers = "w840dp-h1100dp-xhdpi")
    fun glassGallery_ipad_dark() {
        captureGallery(840.dp, 920.dp, 1.0f, true, "screenshots/pr1_glass_ipad_dark.png") {
            GlassDesignSystemGallery(modifier = Modifier.fillMaxWidth())
        }
    }

    @Test
    @Config(qualifiers = "w840dp-h1100dp-xhdpi")
    fun glassGallery_ipad_light() {
        captureGallery(840.dp, 920.dp, 1.0f, false, "screenshots/pr1_glass_ipad_light.png") {
            GlassDesignSystemGallery(modifier = Modifier.fillMaxWidth())
        }
    }

    @Test
    @Config(qualifiers = "w852dp-h393dp-xhdpi")
    fun glassGallery_landscape_dark() {
        captureGallery(852.dp, 393.dp, 1.0f, true, "screenshots/pr1_glass_landscape_dark.png") {
            Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                GlassDesignSystemGallery(modifier = Modifier.fillMaxWidth())
            }
        }
    }

    @Test
    @Config(qualifiers = "w852dp-h393dp-xhdpi")
    fun glassGallery_landscape_light() {
        captureGallery(852.dp, 393.dp, 1.0f, false, "screenshots/pr1_glass_landscape_light.png") {
            Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                GlassDesignSystemGallery(modifier = Modifier.fillMaxWidth())
            }
        }
    }

    @Test
    @Config(qualifiers = "w840dp-h1100dp-xhdpi")
    fun commonAndGlass_ipad_dark() {
        captureGallery(840.dp, 1400.dp, 1.0f, true, "screenshots/pr1_common_ipad_dark.png") {
            CommonComponentsGallery()
        }
    }

    @Test
    @Config(qualifiers = "w840dp-h1100dp-xhdpi")
    fun commonAndGlass_ipad_light() {
        captureGallery(840.dp, 1400.dp, 1.0f, false, "screenshots/pr1_common_ipad_light.png") {
            CommonComponentsGallery()
        }
    }

    @Test
    @Config(qualifiers = "w852dp-h393dp-xhdpi")
    fun landscape_glassDialogAndBottomNav_dark() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK, darkTheme = true) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    PanelBottomNavBar(
                        selectedTab = PanelTab.UPDATES,
                        onTabSelected = {},
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(12.dp)
                    )
                    GlassDialog(
                        title = "Clear Reading History?",
                        onDismissRequest = {},
                        confirmText = "Clear All",
                        dismissText = "Cancel",
                        isDestructive = true,
                        onConfirm = {}
                    ) {
                        Text("All local chapter progress entries will be removed from this device.")
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(isDialog()).captureRoboImage("screenshots/pr1_glass_dialog_landscape_dark.png")
    }

    @Test
    @Config(qualifiers = "w852dp-h393dp-xhdpi")
    fun landscape_antiBotChallengeSheet_light() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                AntiBotChallengeSheetContent(
                    challenge = AntiBotChallengeRequest(
                        id = "shot-light",
                        url = "https://mangadex.org/challenge",
                        domain = "mangadex.org",
                        userAgent = "TestAgent/1.0",
                        onCompleted = {},
                        onDismiss = {}
                    ),
                    webViewContent = { _, _, _, _, _ ->
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("WebView Challenge Content")
                        }
                    }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(isDialog()).captureRoboImage("screenshots/pr1_antibot_landscape_light.png")
    }

    @Test
    fun antiBotChallengeSheet_320dp_2_0x_dark() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.DARK, darkTheme = true) {
                    Box(modifier = Modifier.size(320.dp, 640.dp)) {
                        AntiBotChallengeSheetContent(
                            challenge = AntiBotChallengeRequest(
                                id = "shot-dark-320",
                                url = "https://asuracomic.net/challenge",
                                domain = "asuracomic.net",
                                userAgent = "TestAgent/1.0",
                                onCompleted = {},
                                onDismiss = {}
                            ),
                            webViewContent = { _, _, _, _, _ ->
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("WebView Challenge Content")
                                }
                            }
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(isDialog()).captureRoboImage("screenshots/pr1_antibot_320dp_2_0x_dark.png")
    }
}
