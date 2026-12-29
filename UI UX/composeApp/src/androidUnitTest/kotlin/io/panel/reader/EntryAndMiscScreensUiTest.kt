package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import data.profile.LibrarySummary
import data.profile.ReadingStats
import data.profile.UserProfile
import data.settings.AppLogoStyle
import data.settings.SplashMotionStyle
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.screens.glasslab.GlassLabScreenContent
import ui.screens.profile.ProfileScreenContent
import ui.screens.splash.SplashScreenContent
import ui.screens.welcome.WelcomeScreenContent
import ui.theme.LocalReduceMotion
import ui.theme.PanelTheme
import ui.theme.ThemeMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class EntryAndMiscScreensUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    @Config(qualifiers = "w640dp-h360dp-xhdpi")
    fun splashScreen_landscape_reduceMotion_screenshots() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                PanelTheme(themeMode = ThemeMode.DARK) {
                    SplashScreenContent(
                        onFinished = {},
                        logoStyle = AppLogoStyle.GLASSMORPHIC,
                        motionStyle = SplashMotionStyle.LUNAR_SILVER_GLOW,
                        autoFinish = false
                    )
                }
            }
        }
        composeTestRule.mainClock.advanceTimeBy(200L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("DOKUHA").assertIsDisplayed()
        composeTestRule.onNodeWithText("not a single weak").assertIsDisplayed()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr9_splash_landscape_reduce_motion.png")
    }

    @Test
    fun welcomeScreen_320dp_2xFont_light_contrastAndScreenshots() {
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        WelcomeScreenContent(onGetStarted = {})
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Dokuha").assertIsDisplayed()
        composeTestRule.onNodeWithText("Get Started").assertIsDisplayed()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr9_welcome_320dp_2_0x_light.png")
    }

    @Test
    fun profileScreen_320dpLight_48dpEdit_statusCard_andScreenshots() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                    ProfileScreenContent(
                        profile = UserProfile(),
                        stats = ReadingStats(),
                        weeklyActivity = emptyList(),
                        trackers = emptyList(),
                        librarySummary = LibrarySummary(),
                        onBack = {},
                        onUpdateProfile = { _, _ -> },
                        onToggleTracker = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Reading Stats & Trackers").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Edit Profile")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr9_profile_320dp_light.png")
    }

    @Test
    fun glassLabScreen_320dpLight_48dpBack_andScreenshots() {
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                    GlassLabScreenContent(onBack = {})
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Liquid Glass Lab").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onRoot().captureRoboImage("screenshots/pr9_glass_lab_320dp_light.png")
    }
}
