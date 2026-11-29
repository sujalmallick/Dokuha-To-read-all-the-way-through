package ui.screens.splash

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import data.settings.AppLogoStyle
import data.settings.SplashMotionStyle
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.screens.welcome.WelcomeScreenContent
import ui.theme.LocalReduceMotion
import ui.theme.PanelTheme
import ui.theme.ThemeMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SplashTransitionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun splash_autoFinishes_andTransitionsToWelcome() {
        var finished = false
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                var showSplash by remember { mutableStateOf(true) }
                if (showSplash) {
                    SplashScreenContent(
                        logoStyle = AppLogoStyle.GLASSMORPHIC,
                        motionStyle = SplashMotionStyle.LUNAR_SILVER_GLOW,
                        autoFinish = true,
                        onFinished = {
                            finished = true
                            showSplash = false
                        }
                    )
                } else {
                    WelcomeScreenContent(onGetStarted = {})
                }
            }
        }

        composeTestRule.mainClock.advanceTimeBy(3500L)
        composeTestRule.waitForIdle()
        assertTrue("SplashScreenContent should invoke onFinished automatically", finished)
        composeTestRule.onNodeWithText("Get Started").assertIsDisplayed()
    }

    @Test
    fun splash_reduceMotion_autoFinishes_andTransitionsToWelcome() {
        var finished = false
        composeTestRule.setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                PanelTheme(themeMode = ThemeMode.DARK) {
                    var showSplash by remember { mutableStateOf(true) }
                    if (showSplash) {
                        SplashScreenContent(
                            logoStyle = AppLogoStyle.GLASSMORPHIC,
                            motionStyle = SplashMotionStyle.LUNAR_SILVER_GLOW,
                            autoFinish = true,
                            onFinished = {
                                finished = true
                                showSplash = false
                            }
                        )
                    } else {
                        WelcomeScreenContent(onGetStarted = {})
                    }
                }
            }
        }

        composeTestRule.mainClock.advanceTimeBy(2500L)
        composeTestRule.waitForIdle()
        assertTrue("SplashScreenContent with reduceMotion should invoke onFinished", finished)
        composeTestRule.onNodeWithText("Get Started").assertIsDisplayed()
    }
}
