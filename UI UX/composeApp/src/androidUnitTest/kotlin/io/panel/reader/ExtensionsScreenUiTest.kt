package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import core.extensions.js.ExtensionCatalogItem
import core.extensions.js.ExtensionType
import data.extension.DefaultExtensionRepository
import data.extension.ExtensionItem
import data.extension.ExtensionRepo
import data.extension.ExtensionStatus
import data.extension.ExtensionTrustLevel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ui.screens.extensions.AddRepoDialog
import ui.screens.extensions.ExtensionDetailSheet
import ui.screens.extensions.ExtensionsScreenContent
import ui.screens.extensions.RepoPickerDialog
import ui.theme.PanelTheme
import ui.theme.ThemeMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h800dp-xhdpi")
class ExtensionsScreenUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleExtensions(): List<ExtensionItem> = listOf(
        ExtensionItem(
            id = "ext-1",
            name = "MangaDex",
            pkgName = "io.panel.ext.mangadex",
            versionName = "1.4.2",
            versionCode = 142L,
            lang = "EN",
            repoUrl = "https://extensions.dokuha.app/repo.json",
            status = ExtensionStatus.INSTALLED,
            trustLevel = ExtensionTrustLevel.OFFICIAL,
            iconColorHex = 0xFFFF6740,
            description = "Official MangaDex reader extension.",
            cachedBytes = 4 * 1024 * 1024L
        ),
        ExtensionItem(
            id = "ext-2",
            name = "Asura Scans",
            pkgName = "io.panel.ext.asura",
            versionName = "1.1.0",
            versionCode = 110L,
            updateVersion = "1.2.0",
            lang = "EN",
            repoUrl = "https://extensions.dokuha.app/repo.json",
            status = ExtensionStatus.UPDATE_AVAILABLE,
            trustLevel = ExtensionTrustLevel.COMMUNITY,
            iconColorHex = 0xFFA855F7
        ),
        ExtensionItem(
            id = "ext-3",
            name = "ComicK",
            pkgName = "io.panel.ext.comick",
            versionName = "1.0.0",
            versionCode = 100L,
            lang = "EN",
            repoUrl = "https://extensions.dokuha.app/repo.json",
            status = ExtensionStatus.AVAILABLE,
            trustLevel = ExtensionTrustLevel.OFFICIAL,
            iconColorHex = 0xFF38BDF8
        )
    )

    @Test
    fun extensionsScreen_320dp_2xFont_light_48dpTargets_andScreenshots() {
        val repo = DefaultExtensionRepository()
        composeTestRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                    Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                        ExtensionsScreenContent(
                            extensions = sampleExtensions(),
                            extensionRepository = repo,
                            onTabSelected = {}
                        )
                    }
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Refresh Catalog")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithText("Sideload").assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithText("Repo").assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithContentDescription("Settings")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.onRoot().captureRoboImage("screenshots/pr7_extensions_320dp_2_0x_light.png")
    }

    @Test
    @Config(qualifiers = "w840dp-h700dp-xhdpi")
    fun extensionsScreen_ipadDark_screenshots() {
        val repo = DefaultExtensionRepository()
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.DARK) {
                ExtensionsScreenContent(
                    extensions = sampleExtensions(),
                    extensionRepository = repo,
                    onTabSelected = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Extensions").assertIsDisplayed()
        composeTestRule.onRoot().captureRoboImage("screenshots/pr7_extensions_ipad_dark.png")
    }

    @Test
    fun extensionDetailSheet_installingDisabled_subValueVisible_48dpClose_andScreenshots() {
        val ext = ExtensionItem(
            id = "ext-1",
            name = "MangaDex",
            pkgName = "io.panel.ext.mangadex",
            versionName = "1.4.2",
            versionCode = 142L,
            lang = "EN",
            repoUrl = "https://extensions.dokuha.app/repo.json",
            status = ExtensionStatus.INSTALLING,
            installProgress = 0.42f,
            trustLevel = ExtensionTrustLevel.OFFICIAL,
            iconColorHex = 0xFFFF6740,
            description = "Official MangaDex reader extension.",
            cachedBytes = 4 * 1024 * 1024L
        )
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                    ExtensionDetailSheet(
                        extension = ext,
                        isVisible = true,
                        onDismiss = {},
                        onInstall = {},
                        onUpdate = {},
                        onUninstall = {},
                        onClearCache = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("io.panel.ext.mangadex").assertIsDisplayed()
        composeTestRule.onNodeWithText("Installing 42%...").assertIsNotEnabled()
        composeTestRule.onNodeWithContentDescription("Close")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)

        composeTestRule.onRoot().captureRoboImage("screenshots/pr7_extension_detail_320dp_light.png")
    }

    @Test
    fun addRepoDialog_320dpLight_48dpTargets_andScreenshots() {
        val repos = listOf(
            ExtensionRepo(
                id = "official",
                name = "Dokuha Official",
                url = "https://extensions.dokuha.app/repo.json",
                fingerprint = "SHA256:DEMO1234",
                isOfficial = true
            )
        )
        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.SYSTEM, darkTheme = false) {
                Box(modifier = Modifier.size(width = 320.dp, height = 640.dp)) {
                    AddRepoDialog(
                        isVisible = true,
                        onDismiss = {},
                        onAddRepo = { _, _ -> },
                        repositories = repos
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Close")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithText("Cancel").assertHeightIsAtLeast(48.dp)
        composeTestRule.onNodeWithText("Add Repository").assertHeightIsAtLeast(48.dp)

        composeTestRule.onRoot().captureRoboImage("screenshots/pr7_add_repo_dialog_320dp_light.png")
    }

    @Test
    fun repoPickerDialog_lightMode_rendersVariantsAndInstallCta() {
        val variants = listOf(
            ExtensionCatalogItem(
                id = "ext-official",
                name = "MangaDex",
                version = "1.4.2",
                lang = "en",
                baseUrl = "https://mangadex.org",
                type = ExtensionType.COMIC,
                pkg = "io.panel.ext.mangadex",
                repoBaseUrl = "https://extensions.dokuha.app/official/"
            ),
            ExtensionCatalogItem(
                id = "ext-mirror",
                name = "MangaDex",
                version = "1.4.0",
                lang = "en",
                baseUrl = "https://mangadex.org",
                type = ExtensionType.COMIC,
                pkg = "io.panel.ext.mangadex",
                repoBaseUrl = "https://mirror.example.org/repo/"
            )
        )
        var selected: ExtensionCatalogItem? = null

        composeTestRule.setContent {
            PanelTheme(themeMode = ThemeMode.LIGHT) {
                Box(modifier = Modifier.size(width = 360.dp, height = 640.dp)) {
                    RepoPickerDialog(
                        extensionName = "MangaDex",
                        variants = variants,
                        onSelect = { selected = it },
                        onDismiss = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Choose Repository").assertIsDisplayed()
        composeTestRule.onNodeWithText("extensions.dokuha.app/official").assertIsDisplayed()
        composeTestRule.onNodeWithText("mirror.example.org/repo").performClick()
        assertEquals("ext-mirror", selected?.id)
        composeTestRule.onNode(isDialog()).captureRoboImage("screenshots/pr7_repo_picker_360dp_light.png")
    }
}
