package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import core.extensions.ExtensionManager
import core.extensions.js.ExtensionCatalogItem
import core.extensions.js.ExtensionType
import core.source.matchesSourceContentFilters
import core.storage.InMemoryKeyValueStorage
import data.mock.FakePanelRepository
import data.settings.DefaultReadingMode
import data.settings.FakeSettingsRepository
import data.settings.NovelFont
import data.settings.NovelReaderTheme
import data.settings.PersistentSettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ui.screens.maintab.triggerLaunchUpdateIfEnabled
import ui.screens.settings.GlobalReaderSettingsScreenContent
import ui.screens.settings.formatExtensionStorageBytes
import ui.theme.PanelTheme
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class SettingsFilteringAndStorageRowsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun matchesSourceContentFilters_respectsLanguageAndNsfwSettings() {
        assertTrue(matchesSourceContentFilters(listOf("EN"), isNsfw = false, languageFilters = setOf("en"), showNsfw = false))
        assertFalse(matchesSourceContentFilters(listOf("JA"), isNsfw = false, languageFilters = setOf("en"), showNsfw = false))
        assertTrue(matchesSourceContentFilters(listOf("MULTI"), isNsfw = false, languageFilters = setOf("en"), showNsfw = false))
        assertTrue(matchesSourceContentFilters(listOf("JA"), isNsfw = false, languageFilters = emptySet(), showNsfw = false))

        assertFalse(matchesSourceContentFilters(listOf("EN"), isNsfw = true, languageFilters = setOf("en"), showNsfw = false))
        assertTrue(matchesSourceContentFilters(listOf("EN"), isNsfw = true, languageFilters = setOf("en"), showNsfw = true))
    }

    @Test
    fun triggerLaunchUpdateIfEnabled_onlyRunsWhenSettingEnabled() = runBlocking {
        val settings = FakeSettingsRepository()
        var refreshCalls = 0
        val repo = object : data.mock.PanelRepository by FakePanelRepository() {
            override suspend fun refreshLibraryUpdates(): Int {
                refreshCalls++
                return 0
            }
        }

        settings.setUpdateOnAppLaunch(false)
        assertFalse(triggerLaunchUpdateIfEnabled(settings, repo))
        assertEquals(0, refreshCalls)

        settings.setUpdateOnAppLaunch(true)
        assertTrue(triggerLaunchUpdateIfEnabled(settings, repo))
        assertEquals(1, refreshCalls)
    }

    @Test
    fun persistentSettingsRepository_persistsAllReenabledSettings() {
        val storage = InMemoryKeyValueStorage()
        val repo1 = PersistentSettingsRepository(storage)

        repo1.setCropBorders(true)
        repo1.setUpdateOnAppLaunch(false)
        repo1.setShowNsfw(true)
        repo1.toggleLanguageFilter("zh")
        repo1.setDefaultCategory("Action")

        val repo2 = PersistentSettingsRepository(storage)
        assertTrue(repo2.cropBorders.value)
        assertFalse(repo2.updateOnAppLaunch.value)
        assertTrue(repo2.showNsfw.value)
        assertTrue(repo2.languageFilters.value.contains("zh"))
        assertEquals("Action", repo2.defaultCategory.value)
    }

    @Test
    fun extensionManager_measuresInstalledExtensionsStorageBytes() = runBlocking {
        val storage = InMemoryKeyValueStorage()
        val scriptBody = "var manifest = { id: 'test-ext', name: 'Test Ext', version: '1.0.0', lang: 'en', baseUrl: 'https://example.com' };"
        val mockEngine = MockEngine {
            respond(content = scriptBody, status = HttpStatusCode.OK)
        }
        val manager = ExtensionManager(
            storage = storage,
            httpClient = HttpClient(mockEngine)
        )

        assertEquals(0L, manager.getInstalledExtensionsStorageBytes())
        assertEquals("0 KB", formatExtensionStorageBytes(0L))

        val installed = manager.installExtension(
            ExtensionCatalogItem(
                id = "test-ext",
                name = "Test Ext",
                version = "1.0.0",
                lang = "en",
                baseUrl = "https://example.com",
                type = ExtensionType.COMIC,
                pkg = "https://example.com/test-ext.js",
                sha256 = core.extensions.Sha256.hashHex(scriptBody)
            ),
            repoBaseUrl = "https://example.com"
        )
        assertTrue(installed)

        val bytes = manager.getInstalledExtensionsStorageBytes()
        assertTrue(bytes >= scriptBody.encodeToByteArray().size.toLong())
        assertTrue(formatExtensionStorageBytes(bytes).endsWith("KB"))
    }

    @Test
    fun globalReaderSettingsContent_cropBordersToggleIsEnabledAndInteractive() {
        var cropBorders = false

        composeRule.setContent {
            PanelTheme {
                Box(modifier = Modifier.size(width = 400.dp, height = 900.dp)) {
                    GlobalReaderSettingsScreenContent(
                        defaultReadingMode = DefaultReadingMode.WEBTOON,
                        sidePadding = 0.05f,
                        brightness = 0.8f,
                        cropBorders = cropBorders,
                        keepScreenOn = true,
                        novelFont = NovelFont.entries.first(),
                        novelFontSize = 18f,
                        novelLineHeight = 1.5f,
                        novelTheme = NovelReaderTheme.LIGHT,
                        onBack = {},
                        onSelectReadingMode = {},
                        onChangeSidePadding = {},
                        onChangeBrightness = {},
                        onToggleCropBorders = { cropBorders = it },
                        onToggleKeepScreenOn = {},
                        onSelectNovelTheme = {},
                        onChangeNovelFontSize = {},
                        onChangeNovelLineHeight = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("Crop borders")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        assertTrue(cropBorders)
    }
}
