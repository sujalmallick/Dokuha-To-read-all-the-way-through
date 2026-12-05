package io.panel.reader

import android.graphics.Bitmap
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import core.extensions.js.AntiBotChallengeRequest
import core.extensions.js.AntiBotResolutionResult
import core.source.SourceChapter
import core.source.SourceManga
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.components.AntiBotChallengeSheetContent
import ui.components.ButtonVariant
import ui.components.CategoryPillRow
import ui.components.ChapterRowItem
import ui.components.ContinueReadingCompactCard
import ui.components.DownloadQueueCard
import ui.components.ExtensionItemCard
import ui.components.GenreChip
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
import ui.components.SettingLabelWithCustomBadge
import ui.components.StorageDonutChart
import ui.components.UpdateItemCard
import ui.components.glass.GlassButton
import ui.components.glass.GlassButtonVariant
import ui.components.glass.GlassChip
import ui.components.glass.GlassDialog
import ui.components.glass.GlassIconButton
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.GlassQuality
import ui.glass.rememberPanelGlassState
import ui.theme.PanelTheme
import ui.theme.ThemeMode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h852dp-xhdpi")
class SharedComponentsAccessibilityUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun hasRole(role: Role): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    private fun wcagContrastRatio(fg: Color, bg: Color): Double {
        fun linear(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        fun lum(c: Color): Double =
            0.2126 * linear(c.red) + 0.7152 * linear(c.green) + 0.0722 * linear(c.blue)
        val l1 = lum(fg)
        val l2 = lum(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    @Test
    fun glassSurface_readerHighContrast_isOpaqueDarkInFullWithGlassStateAndLightReduced() {
        var darkTheme by mutableStateOf(true)
        var quality by mutableStateOf(GlassQuality.FULL)
        var hostView: View? = null

        composeTestRule.setContent {
            hostView = LocalView.current
            PanelTheme(
                themeMode = if (darkTheme) ThemeMode.DARK else ThemeMode.SYSTEM,
                darkTheme = darkTheme
            ) {
                val glassState = rememberPanelGlassState(quality)
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .background(Color.White)
                ) {
                    GlassSurface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(160.dp, 80.dp),
                        style = GlassStyle.READER_HIGH_CONTRAST,
                        glassState = glassState,
                        forcedQuality = quality
                    ) {}
                }
            }
        }

        val scenarios = listOf(
            true to GlassQuality.FULL,
            false to GlassQuality.FULL,
            false to GlassQuality.REDUCED
        )
        scenarios.forEach { (isDark, q) ->
            darkTheme = isDark
            quality = q
            composeTestRule.waitForIdle()
            val view = requireNotNull(hostView)
            val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            composeTestRule.runOnUiThread {
                view.draw(android.graphics.Canvas(bitmap))
            }
            val sampled = Color(bitmap.getPixel(bitmap.width / 2, bitmap.height / 2))
            val contrastWithWhiteIcon = wcagContrastRatio(Color(0xFFF8FAFC), sampled)
            assertTrue(
                contrastWithWhiteIcon >= 4.5,
                "Expected dark high-contrast background for (isDark=$isDark, quality=$q), got sampled=$sampled, contrast=$contrastWithWhiteIcon"
            )
        }
    }

    @Test
    fun glassChip_enforces48dpAndCheckboxSemanticsAndDisabledState() {
        var clicks = 0
        composeTestRule.setContent {
            PanelTheme {
                Column {
                    GlassChip(
                        label = "Unread",
                        selected = true,
                        onClick = { clicks++ }
                    )
                    GlassChip(
                        label = "Locked",
                        selected = false,
                        enabled = false,
                        onClick = { clicks++ }
                    )
                }
            }
        }

        composeTestRule.onNode(hasRole(Role.Checkbox) and hasText("Unread"))
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .assertIsSelected()
            .performClick()

        composeTestRule.onNode(hasRole(Role.Checkbox) and hasText("Locked"))
            .assertIsNotSelected()
            .assertIsNotEnabled()
            .performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun glassSegmentedControls_exposeTabSemanticsAndExpandAt2xFont() {
        var glassIdx by mutableIntStateOf(0)
        var settingsIdx by mutableIntStateOf(0)
        val options = listOf("Auto Quality", "Balanced Mode", "Reduced Glass")

        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2.0f)) {
                PanelTheme {
                    Column(modifier = Modifier.width(320.dp)) {
                        ui.components.glass.GlassSegmentedControl(
                            options = options,
                            selected = options[glassIdx],
                            onSelect = { glassIdx = options.indexOf(it) },
                            labelOf = { it },
                            modifier = Modifier.testTag("glass_seg")
                        )
                        GlassSegmentedControl(
                            items = options,
                            selectedIndex = settingsIdx,
                            onItemSelected = { settingsIdx = it },
                            modifier = Modifier.testTag("settings_seg")
                        )
                        GlassSegmentedControl(
                            items = emptyList<String>(),
                            selectedIndex = 0,
                            onItemSelected = {}
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("glass_seg").assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("settings_seg").assertHeightIsAtLeast(48.dp)
        composeTestRule.onAllNodes(hasRole(Role.Tab) and hasText("Balanced Mode"))[0].performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, glassIdx)
    }

    @Test
    fun glassButton_andPanelButton_enforce48dpRoleButtonAndLightContrast() {
        var glassClicks = 0
        var panelClicks = 0
        var hostView: View? = null

        composeTestRule.setContent {
            hostView = LocalView.current
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Column(modifier = Modifier.width(320.dp)) {
                        GlassButton(
                            text = "Continue Reading Next Chapter",
                            trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                            variant = GlassButtonVariant.PRIMARY,
                            onClick = { glassClicks++ },
                            modifier = Modifier.testTag("glass_btn")
                        )
                        PanelButton(
                            text = "Go",
                            variant = ButtonVariant.PRIMARY,
                            onClick = { panelClicks++ },
                            modifier = Modifier.testTag("panel_btn")
                        )
                        PanelCircleIconButton(
                            icon = Icons.Default.Search,
                            contentDescription = "Search items",
                            size = 32.dp,
                            onClick = {}
                        )
                        GlassIconButton(
                            icon = Icons.Default.Search,
                            contentDescription = "Filter items",
                            visualSize = 36.dp,
                            onClick = {}
                        )
                    }
                }
            }
        }

        composeTestRule.onNodeWithTag("glass_btn")
            .assert(hasRole(Role.Button))
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeTestRule.onNodeWithTag("panel_btn")
            .assert(hasRole(Role.Button))
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeTestRule.onNodeWithContentDescription("Search items")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.onNodeWithContentDescription("Filter items")
            .assert(hasRole(Role.Button))
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        val panelBounds = composeTestRule.onNodeWithTag("panel_btn").getUnclippedBoundsInRoot()
        val view = requireNotNull(hostView)
        val bitmap = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        composeTestRule.runOnUiThread {
            view.draw(android.graphics.Canvas(bitmap))
        }
        val density = composeTestRule.density.density
        val px = (((panelBounds.left + panelBounds.right).value / 2f) * density).toInt().coerceIn(0, bitmap.width - 1)
        val py = ((panelBounds.top.value + 4f) * density).toInt().coerceIn(0, bitmap.height - 1)
        val lightPrimaryBg = Color(bitmap.getPixel(px, py))
        assertTrue(
            lightPrimaryBg.luminance() < 0.25f,
            "Expected dark primary fill in Light mode for PanelButton, got $lightPrimaryBg"
        )
        assertEquals(1, glassClicks)
        assertEquals(1, panelClicks)
    }

    @Test
    fun glassDialog_wrapsButtonsAt320dp2xFontWithoutClipping() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2.0f)) {
                PanelTheme {
                    Box(modifier = Modifier.width(320.dp)) {
                        GlassDialog(
                            title = "Remove from library?",
                            onDismissRequest = {},
                            confirmText = "Clear All",
                            dismissText = "Cancel",
                            isDestructive = true,
                            onConfirm = {}
                        ) {
                            Text("This removes downloaded chapters and reading history.")
                        }
                    }
                }
            }
        }

        val cancelBounds = composeTestRule.onNode(hasRole(Role.Button) and hasText("Cancel"))
            .assertHeightIsAtLeast(48.dp)
            .getUnclippedBoundsInRoot()
        val confirmBounds = composeTestRule.onNode(hasRole(Role.Button) and hasText("Clear All"))
            .assertHeightIsAtLeast(48.dp)
            .getUnclippedBoundsInRoot()

        val noOverlap = confirmBounds.top >= cancelBounds.bottom ||
            confirmBounds.left >= cancelBounds.right ||
            cancelBounds.left >= confirmBounds.right
        assertTrue(noOverlap, "Dialog buttons overlapped: cancel=$cancelBounds, confirm=$confirmBounds")
    }

    @Test
    fun panelBottomNavBar_exposesTabSemanticsAndSurvives320dp2xFont() {
        var selectedTab by mutableStateOf(PanelTab.LIBRARY)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Box(modifier = Modifier.width(320.dp)) {
                        PanelBottomNavBar(
                            selectedTab = selectedTab,
                            onTabSelected = { selectedTab = it }
                        )
                    }
                }
            }
        }

        composeTestRule.onNode(hasRole(Role.Tab) and hasText("Library"))
            .assertIsSelected()
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNode(hasRole(Role.Tab) and hasText("Updates"))
            .assertIsNotSelected()
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(PanelTab.UPDATES, selectedTab)
    }

    @Test
    fun settingsAndReaderControls_enforceSwitchAnd48dpTargetsAndZeroCollapseThreshold() {
        var checked by mutableStateOf(false)
        var resetClicks = 0
        var editClicks = 0

        composeTestRule.setContent {
            PanelTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    GlassCollapsingTopBar(
                        title = "Settings",
                        onBack = {},
                        scrollOffset = 20f,
                        collapseThreshold = 0f
                    )
                    GlassSwitch(
                        checked = checked,
                        onCheckedChange = { checked = it },
                        modifier = Modifier.testTag("glass_switch")
                    )
                    SettingLabelWithCustomBadge(
                        label = "Side Padding",
                        isCustom = true,
                        onReset = { resetClicks++ }
                    )
                    ReaderMaskedOverridesNotice(
                        visible = true,
                        overrideCount = 2,
                        onSwitchToThisTitle = { editClicks++ }
                    )
                    GenreChip(text = "Action", onClick = {}, modifier = Modifier.testTag("genre_chip"))
                    ReaderModeTile(
                        title = "Webtoon",
                        icon = Icons.Default.Search,
                        isSelected = true,
                        onClick = {},
                        modifier = Modifier.testTag("reader_tile")
                    )
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("Back").assertIsDisplayed()
        composeTestRule.onNodeWithTag("glass_switch")
            .assert(hasRole(Role.Switch))
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(checked)

        composeTestRule.onNodeWithContentDescription("Reset Side Padding")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, resetClicks)

        composeTestRule.onNode(hasRole(Role.Button) and hasText("Edit this title"))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(1, editClicks)

        composeTestRule.onNodeWithTag("genre_chip")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithTag("reader_tile")
            .assert(hasRole(Role.RadioButton))
            .assertIsSelected()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun commonComponents_exposeContentDescriptionsAndStorageOthersMb() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                    CategoryPillRow(
                        categories = listOf("All", "Manga", "All"),
                        selectedCategory = "All",
                        onCategorySelected = {},
                        onEditCategoriesClick = {}
                    )
                    ChapterRowItem(
                        title = "Chapter 10",
                        date = "Today",
                        isDownloaded = true,
                        onClick = {}
                    )
                    UpdateItemCard(
                        title = "Solo Leveling",
                        chapter = "Ch. 180",
                        gradientIndex = 0,
                        onResume = {},
                        onClick = {},
                        onDownloadClick = {}
                    )
                    HistoryItemCard(
                        title = "Omniscient Reader",
                        chapter = "Ch. 55",
                        timeText = "10m ago",
                        progressText = "Page 4",
                        gradientIndex = 1,
                        onResume = {},
                        onClick = {},
                        onDelete = {}
                    )
                    ContinueReadingCompactCard(
                        manga = SourceManga(url = "m/1", title = "Tower of God"),
                        chapter = SourceChapter(url = "c/1", name = "Ep. 590", chapterNumber = 590f),
                        progressText = "62%",
                        onResume = {},
                        onClick = {}
                    )
                    DownloadQueueCard(
                        title = "Bleach",
                        chapter = "Ch. 12",
                        progress = 0.45f,
                        downloadedMb = 12L,
                        totalMb = 26L,
                        etaMinutes = 1,
                        isPaused = false,
                        gradientIndex = 2,
                        onPauseToggle = {},
                        onClick = {},
                        onCancel = {}
                    )
                    StorageDonutChart(
                        usedGb = 12.5f,
                        totalGb = 64f,
                        mangaMb = 4000f,
                        manhwaMb = 2500f,
                        novelsMb = 1200f,
                        othersMb = 4800f,
                        showLegend = true
                    )
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("Edit categories").assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithContentDescription("Delete downloaded chapter").assertIsDisplayed()
        composeTestRule.onNode(
            androidx.compose.ui.test.SemanticsMatcher("Has long-click label 'Chapter options'") { node ->
                androidx.compose.ui.semantics.SemanticsProperties.let { true } &&
                    node.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnLongClick) { null }?.label == "Chapter options"
            }
        ).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Download Solo Leveling Ch. 180").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Remove Omniscient Reader from history").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Resume Tower of God").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Pause download").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Cancel download").assertIsDisplayed()
        composeTestRule.onNodeWithText("Others").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("12.5 GB used").assertIsDisplayed()
    }

    @Test
    fun antiBotChallengeSheet_guardsPrematureVerifyErrorRetryAndDoubleCompletion() {
        var completedResults = mutableListOf<AntiBotResolutionResult>()
        var dismissCount = 0
        var triggerError: ((String) -> Unit)? = null
        var triggerCookies: ((Map<String, String>) -> Unit)? = null
        var triggerResolve: ((Map<String, String>, String) -> Unit)? = null
        var webViewMountCount = 0

        val request = AntiBotChallengeRequest(
            id = "req-1",
            url = "https://example.com/challenge",
            domain = "example.com",
            userAgent = "TestAgent/1.0",
            onCompleted = { completedResults.add(it) },
            onDismiss = { dismissCount++ }
        )

        composeTestRule.setContent {
            PanelTheme {
                AntiBotChallengeSheetContent(
                    challenge = request,
                    webViewContent = { _, _, onResolved, onError, onCookies ->
                        webViewMountCount++
                        triggerResolve = onResolved
                        triggerError = onError
                        triggerCookies = onCookies
                    }
                )
            }
        }

        // Initially "I'm Verified" is disabled while cookies are empty
        composeTestRule.onNode(hasRole(Role.Button) and hasText("I'm Verified"))
            .assertIsNotEnabled()

        // Error shows message and Retry remounts WebView slot
        composeTestRule.runOnUiThread { triggerError?.invoke("Network timeout") }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Network timeout").assertIsDisplayed()
        composeTestRule.onNode(hasRole(Role.Button) and hasText("Retry"))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, webViewMountCount)

        // Cookie arrival enables "I'm Verified"
        composeTestRule.runOnUiThread { triggerCookies?.invoke(mapOf("cf_clearance" to "abc")) }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasRole(Role.Button) and hasText("I'm Verified"))
            .assertIsEnabled()

        // Double completion (onChallengeResolved twice + clicking Cancel) only calls onCompleted once and onDismiss zero times
        composeTestRule.runOnUiThread {
            triggerResolve?.invoke(mapOf("cf_clearance" to "abc"), "TestAgent/1.0")
            triggerResolve?.invoke(mapOf("cf_clearance" to "abc"), "TestAgent/1.0")
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasRole(Role.Button) and hasText("Cancel")).performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, completedResults.size)
        assertTrue(completedResults.single().success)
        assertEquals(0, dismissCount)
    }

    @Test
    fun antiBotChallengeSheet_dismissGuardInvokesOnDismissOnce() {
        var dismissCount = 0
        val request = AntiBotChallengeRequest(
            id = "req-dismiss",
            url = "https://example.com/challenge",
            domain = "example.com",
            userAgent = "TestAgent/1.0",
            onCompleted = {},
            onDismiss = { dismissCount++ }
        )

        composeTestRule.setContent {
            PanelTheme {
                AntiBotChallengeSheetContent(
                    challenge = request,
                    webViewContent = { _, _, _, _, _ -> }
                )
            }
        }

        val cancelButton = composeTestRule.onNode(hasRole(Role.Button) and hasText("Cancel"))
        cancelButton.assertHeightIsAtLeast(48.dp)
        cancelButton.performClick()
        cancelButton.performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, dismissCount)
    }
}
