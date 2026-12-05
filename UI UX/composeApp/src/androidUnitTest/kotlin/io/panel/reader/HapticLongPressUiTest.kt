package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import core.platform.LocalPlatformHaptics
import core.platform.PlatformHaptics
import core.platform.hapticLongClickable
import core.source.SourceManga
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ui.screens.library.LibraryV2ListRow
import ui.theme.PanelTheme
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class HapticLongPressUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun hapticLongClickable_firesSingleHapticWhenEnabled() {
        var hapticCount = 0
        var longClickCount = 0
        val recordingHaptics = object : PlatformHaptics {
            override fun performLongPress() {
                hapticCount++
            }
        }

        composeRule.setContent {
            PanelTheme(hapticsEnabled = true) {
                CompositionLocalProvider(LocalPlatformHaptics provides recordingHaptics) {
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .testTag("target")
                            .hapticLongClickable(
                                onClick = {},
                                onLongClick = { longClickCount++ }
                            )
                    ) {
                        Text("Hold me")
                    }
                }
            }
        }

        composeRule.onNodeWithTag("target").performTouchInput { longClick() }
        composeRule.waitForIdle()
        assertEquals(1, longClickCount)
        assertEquals(1, hapticCount)
    }

    @Test
    fun hapticLongClickable_skipsHapticWhenDisabledOnLibraryRow() {
        var hapticCount = 0
        var longClickCount = 0
        val recordingHaptics = object : PlatformHaptics {
            override fun performLongPress() {
                hapticCount++
            }
        }

        composeRule.setContent {
            PanelTheme(hapticsEnabled = false) {
                CompositionLocalProvider(LocalPlatformHaptics provides recordingHaptics) {
                    LibraryV2ListRow(
                        manga = SourceManga(url = "manga/test", title = "Test Title", sourceId = 1L),
                        stats = null,
                        isSelected = false,
                        isSelectionMode = false,
                        showUnreadBadge = true,
                        isIncognito = false,
                        onClick = {},
                        onLongClick = { longClickCount++ },
                        onOpen = {},
                        onMoveToCategory = {},
                        onMarkRead = {},
                        onRemove = {},
                        modifier = Modifier.testTag("library_row")
                    )
                }
            }
        }

        composeRule.onNodeWithTag("library_row").performTouchInput { longClick() }
        composeRule.waitForIdle()
        assertEquals(1, longClickCount)
        assertEquals(0, hapticCount)
    }
}
