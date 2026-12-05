package io.panel.glass

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import core.download.DownloadStatus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.components.ChapterRowItem
import ui.components.PanelBottomNavBar
import ui.components.PanelTab
import ui.glass.glassSource
import ui.glass.rememberPanelGlassState
import ui.theme.PanelTheme
import ui.theme.ThemeMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w820dp-h1000dp-xhdpi")
class DockAndChapterRowScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Composable
    private fun DockBackdropSample(
        label: String,
        selectedTab: PanelTab,
        backdropKind: Int
    ) {
        val glassState = rememberPanelGlassState()
        Box(
            modifier = Modifier
                .width(380.dp)
                .height(116.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .glassSource(glassState)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                when (backdropKind) {
                    0 -> Unit // Empty ambient background
                    1 -> Box(modifier = Modifier.fillMaxSize().background(Color.White)) // Bright cover
                    2 -> Box(modifier = Modifier.fillMaxSize().background(Color(0xFF05070C))) // Dark cover
                    3 -> Canvas(modifier = Modifier.fillMaxSize()) { // Busy high-contrast cover
                        val stripeW = 24f
                        var x = 0f
                        var idx = 0
                        while (x < size.width) {
                            val color = when (idx % 4) {
                                0 -> Color(0xFFF8FAFC)
                                1 -> Color(0xFF0F172A)
                                2 -> Color(0xFFEF4444)
                                else -> Color(0xFFF59E0B)
                            }
                            drawRect(color = color, topLeft = Offset(x, 0f), size = Size(stripeW, size.height))
                            x += stripeW
                            idx++
                        }
                    }
                }
                Text(
                    text = label,
                    color = if (backdropKind == 1) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                    modifier = Modifier.padding(8.dp)
                )
            }
            PanelBottomNavBar(
                selectedTab = selectedTab,
                onTabSelected = {},
                glassState = glassState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }

    private fun captureDockMatrix(themeMode: ThemeMode, darkTheme: Boolean, filename: String) {
        val tabs = listOf(PanelTab.LIBRARY, PanelTab.UPDATES, PanelTab.BROWSE, PanelTab.MORE)
        val labels = listOf("Empty (Tab 1)", "Bright Cover (Tab 2)", "Dark Cover (Tab 3)", "Busy Cover (Tab 4)")
        composeTestRule.setContent {
            PanelTheme(themeMode = themeMode, darkTheme = darkTheme) {
                Column(
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.background)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (i in 0..3) {
                        DockBackdropSample(
                            label = labels[i],
                            selectedTab = tabs[i],
                            backdropKind = i
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filename)
    }

    @Test
    fun bottomDock_allBackdropsAndTabs_dark() {
        captureDockMatrix(ThemeMode.DARK, true, "screenshots/issue4_dock_dark.png")
    }

    @Test
    fun bottomDock_allBackdropsAndTabs_oled() {
        captureDockMatrix(ThemeMode.OLED_BLACK, true, "screenshots/issue4_dock_oled.png")
    }

    @Test
    fun bottomDock_allBackdropsAndTabs_light() {
        captureDockMatrix(ThemeMode.SYSTEM, false, "screenshots/issue4_dock_light.png")
    }

    @Composable
    private fun ChapterRowsSampleList(widthDp: Int) {
        Column(
            modifier = Modifier
                .width(widthDp.dp)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ChapterRowItem(
                title = "Chapter 142.5 - The Incredibly Long Chapter Title That Must Ellipsize Cleanly Without Clipping Action Buttons",
                date = "2 days ago",
                isRead = false,
                isBookmarked = true,
                isDownloaded = false,
                downloadStatus = DownloadStatus.DOWNLOADING,
                downloadProgress = 0.65f,
                onClick = {},
                onBookmarkClick = {},
                onDownloadClick = {},
                onOptionsClick = {}
            )
            ChapterRowItem(
                title = "Chapter 141 - Downloaded & Read Chapter",
                date = "5 days ago",
                isRead = true,
                isBookmarked = false,
                isDownloaded = true,
                downloadStatus = DownloadStatus.COMPLETED,
                onClick = {},
                onBookmarkClick = {},
                onDownloadClick = {},
                onOptionsClick = {}
            )
            ChapterRowItem(
                title = "Chapter 140 - Queued Chapter With Long Subtitle Name",
                date = "1 week ago",
                isRead = false,
                isBookmarked = false,
                isDownloaded = false,
                downloadStatus = DownloadStatus.QUEUED,
                onClick = {},
                onBookmarkClick = {},
                onDownloadClick = {},
                onOptionsClick = {}
            )
            ChapterRowItem(
                title = "Chapter 139 - Default Chapter Row",
                date = "2 weeks ago",
                isRead = false,
                isBookmarked = false,
                isDownloaded = false,
                downloadStatus = null,
                onClick = {},
                onBookmarkClick = {},
                onDownloadClick = {},
                onOptionsClick = {}
            )
        }
    }

    @Test
    fun chapterRows_320dp_1_3x_dark_and48dpTouchTargets() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 1.3f)) {
                PanelTheme(themeMode = ThemeMode.DARK, darkTheme = true) {
                    ChapterRowsSampleList(widthDp = 320)
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithContentDescription("Bookmark chapter").onFirst()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onAllNodesWithContentDescription("Download chapter").onFirst()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onRoot().captureRoboImage("screenshots/issue5_chapters_320dp_1_3x_dark.png")
    }

    @Test
    fun chapterRows_320dp_2_0x_light() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    ChapterRowsSampleList(widthDp = 320)
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage("screenshots/issue5_chapters_320dp_2_0x_light.png")
    }

    @Test
    fun chapterRows_ipad768dp_darkAndLight() {
        composeTestRule.setContent {
            Column {
                PanelTheme(themeMode = ThemeMode.DARK, darkTheme = true) {
                    ChapterRowsSampleList(widthDp = 768)
                }
                Spacer(modifier = Modifier.height(8.dp))
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    ChapterRowsSampleList(widthDp = 768)
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage("screenshots/issue5_chapters_ipad_768dp.png")
    }
}
