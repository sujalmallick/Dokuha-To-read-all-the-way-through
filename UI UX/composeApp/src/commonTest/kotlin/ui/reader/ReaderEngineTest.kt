package ui.reader

import coil3.size.Size
import data.settings.DefaultReadingMode
import data.settings.FakeSettingsRepository
import data.settings.NovelFont
import data.settings.NovelReaderTheme
import ui.screens.novelreader.isNovelChapterFinished
import ui.screens.novelreader.toColors
import ui.screens.novelreader.toFontFamily
import ui.screens.webtoonreader.ReaderTapZone
import ui.screens.webtoonreader.ReaderTapZones
import ui.screens.webtoonreader.TapAction
import ui.screens.webtoonreader.computeReaderDecodeSize
import ui.screens.webtoonreader.computeWebtoonScrollTargetIndex
import ui.screens.webtoonreader.computeWebtoonScrollbarMetrics
import ui.screens.webtoonreader.formatImageLoadError
import ui.screens.webtoonreader.isReaderChapterFinished
import ui.screens.webtoonreader.mapReaderSliderFraction
import ui.screens.webtoonreader.resolveReaderBottomNav
import ui.screens.webtoonreader.shouldAutoAdvanceOnBottomScroll
import ui.screens.webtoonreader.shouldAutoHideReaderControls
import ui.screens.webtoonreader.shouldResetReaderScroll
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ReaderEngineTest {

    @Test
    fun testTapZoneCoordinateMapping_leftZone() {
        assertEquals(ReaderTapZone.LEFT, ReaderTapZones.resolveZone(0.0f))
        assertEquals(ReaderTapZone.LEFT, ReaderTapZones.resolveZone(0.12f))
        assertEquals(ReaderTapZone.LEFT, ReaderTapZones.resolveZone(0.249f))
        // Out-of-bounds negative clamped to left
        assertEquals(ReaderTapZone.LEFT, ReaderTapZones.resolveZone(-0.5f))
    }

    @Test
    fun testTapZoneCoordinateMapping_centerZone() {
        assertEquals(ReaderTapZone.CENTER, ReaderTapZones.resolveZone(0.25f))
        assertEquals(ReaderTapZone.CENTER, ReaderTapZones.resolveZone(0.50f))
        assertEquals(ReaderTapZone.CENTER, ReaderTapZones.resolveZone(0.75f))
    }

    @Test
    fun testTapZoneCoordinateMapping_rightZone() {
        assertEquals(ReaderTapZone.RIGHT, ReaderTapZones.resolveZone(0.751f))
        assertEquals(ReaderTapZone.RIGHT, ReaderTapZones.resolveZone(0.90f))
        assertEquals(ReaderTapZone.RIGHT, ReaderTapZones.resolveZone(1.0f))
        // Out-of-bounds positive clamped to right
        assertEquals(ReaderTapZone.RIGHT, ReaderTapZones.resolveZone(1.8f))
    }

    @Test
    fun testTapActionResolution_standardLtrAndContinuous() {
        // Center always toggles controls
        assertEquals(TapAction.TOGGLE_CONTROLS, ReaderTapZones.resolveAction(ReaderTapZone.CENTER, isRtl = false))

        // In LTR: Left = Previous, Right = Next
        assertEquals(TapAction.PREVIOUS, ReaderTapZones.resolveAction(ReaderTapZone.LEFT, isRtl = false))
        assertEquals(TapAction.NEXT, ReaderTapZones.resolveAction(ReaderTapZone.RIGHT, isRtl = false))
    }

    @Test
    fun testTapActionResolution_mangaRtlDirectionality() {
        // Center always toggles controls regardless of RTL
        assertEquals(TapAction.TOGGLE_CONTROLS, ReaderTapZones.resolveAction(ReaderTapZone.CENTER, isRtl = true))

        // In RTL manga: Left = Next (advances page in right-to-left layout), Right = Previous
        assertEquals(TapAction.NEXT, ReaderTapZones.resolveAction(ReaderTapZone.LEFT, isRtl = true))
        assertEquals(TapAction.PREVIOUS, ReaderTapZones.resolveAction(ReaderTapZone.RIGHT, isRtl = true))
    }

    @Test
    fun testTapZonesEdgeExclusionAndSwipeOnlyMode() {
        // Outer 6% edge exclusion prevents OS Back gesture collision
        assertEquals(null, ReaderTapZones.resolveActionForFraction(0.02f, isRtl = false, tapZonesEnabled = true))
        assertEquals(null, ReaderTapZones.resolveActionForFraction(0.98f, isRtl = false, tapZonesEnabled = true))
        // Valid inner tap zones still resolve normally
        assertEquals(TapAction.PREVIOUS, ReaderTapZones.resolveActionForFraction(0.15f, isRtl = false, tapZonesEnabled = true))
        assertEquals(TapAction.NEXT, ReaderTapZones.resolveActionForFraction(0.85f, isRtl = false, tapZonesEnabled = true))
        // Swipe-only mode: all taps toggle HUD instead of turning pages
        assertEquals(TapAction.TOGGLE_CONTROLS, ReaderTapZones.resolveActionForFraction(0.15f, isRtl = false, tapZonesEnabled = false))
        assertEquals(TapAction.TOGGLE_CONTROLS, ReaderTapZones.resolveActionForFraction(0.85f, isRtl = true, tapZonesEnabled = false))
    }

    @Test
    fun testSettingsRepository_tapZonesAndCutoutPaddingDefaults() {
        val repo = FakeSettingsRepository()
        assertTrue(repo.readerTapZonesEnabled.value)
        assertEquals(false, repo.readerCutoutPadding.value)
        repo.setReaderTapZonesEnabled(false)
        repo.setReaderCutoutPadding(true)
        assertEquals(false, repo.readerTapZonesEnabled.value)
        assertTrue(repo.readerCutoutPadding.value)
    }

    @Test
    fun testReadingModes_allModesAvailable() {
        val modes = DefaultReadingMode.entries
        assertEquals(4, modes.size)
        assertTrue(modes.contains(DefaultReadingMode.WEBTOON))
        assertTrue(modes.contains(DefaultReadingMode.RIGHT_TO_LEFT))
        assertTrue(modes.contains(DefaultReadingMode.LEFT_TO_RIGHT))
        assertTrue(modes.contains(DefaultReadingMode.VERTICAL))

        assertEquals("Webtoon", DefaultReadingMode.WEBTOON.label)
        assertEquals("Right to Left", DefaultReadingMode.RIGHT_TO_LEFT.label)
        assertEquals("Left to Right", DefaultReadingMode.LEFT_TO_RIGHT.label)
        assertEquals("Vertical", DefaultReadingMode.VERTICAL.label)
    }

    @Test
    fun testSettingsRepository_readerSettingsPersistenceAndClamping() {
        val repo = FakeSettingsRepository()

        // Default reading mode
        assertEquals(DefaultReadingMode.WEBTOON, repo.defaultReadingMode.value)
        repo.setDefaultReadingMode(DefaultReadingMode.RIGHT_TO_LEFT)
        assertEquals(DefaultReadingMode.RIGHT_TO_LEFT, repo.defaultReadingMode.value)

        // Side padding clamping (0.0f..0.40f)
        repo.setSidePadding(0.25f)
        assertEquals(0.25f, repo.sidePadding.value)
        repo.setSidePadding(-0.1f)
        assertEquals(0.0f, repo.sidePadding.value)
        repo.setSidePadding(0.9f)
        assertEquals(0.40f, repo.sidePadding.value)

        // Brightness dimmer clamping (0.10f..1.0f)
        repo.setBrightness(0.50f)
        assertEquals(0.50f, repo.brightness.value)
        repo.setBrightness(0.02f)
        assertEquals(0.10f, repo.brightness.value)
        repo.setBrightness(1.50f)
        assertEquals(1.0f, repo.brightness.value)

        // Crop borders toggle
        assertFalse(repo.cropBorders.value)
        repo.setCropBorders(true)
        assertTrue(repo.cropBorders.value)
    }

    @Test
    fun testNovelSettings_fontsThemesAndClamping() {
        val repo = FakeSettingsRepository()

        // Font and font family mapping
        assertEquals(NovelFont.SYSTEM, repo.novelFont.value)
        NovelFont.entries.forEach { font ->
            repo.setNovelFont(font)
            assertEquals(font, repo.novelFont.value)
            assertNotNull(font.toFontFamily())
        }

        // Font size clamping (12f..28f)
        repo.setNovelFontSize(20f)
        assertEquals(20f, repo.novelFontSize.value)
        repo.setNovelFontSize(5f)
        assertEquals(12f, repo.novelFontSize.value)
        repo.setNovelFontSize(45f)
        assertEquals(28f, repo.novelFontSize.value)

        // Line height clamping (1.2f..2.2f)
        repo.setNovelLineHeight(1.8f)
        assertEquals(1.8f, repo.novelLineHeight.value)
        repo.setNovelLineHeight(0.5f)
        assertEquals(1.2f, repo.novelLineHeight.value)
        repo.setNovelLineHeight(3.5f)
        assertEquals(2.2f, repo.novelLineHeight.value)

        // Theme palette mapping
        NovelReaderTheme.entries.forEach { theme ->
            repo.setNovelTheme(theme)
            assertEquals(theme, repo.novelTheme.value)
            val colors = theme.toColors()
            assertNotEquals(colors.backgroundColor, colors.textColor)
        }
    }

    @Test
    fun testProgressCalculation_paginatedAndContinuousLogic() {
        // Continuous: total slices = 6
        val totalSlices = 6
        fun continuousProgress(itemIndex: Int, offsetFraction: Float): Float {
            return ((itemIndex + offsetFraction) / totalSlices.toFloat()).coerceIn(0f, 1f)
        }

        assertEquals(0.0f, continuousProgress(0, 0f))
        assertEquals(0.5f, continuousProgress(3, 0f))
        assertEquals(1.0f, continuousProgress(6, 0f))

        // Paginated: total pages = 6 (pages 0..5)
        fun paginatedProgress(currentPage: Int, total: Int): Float {
            if (total <= 1) return 0f
            return (currentPage.toFloat() / (total - 1).toFloat()).coerceIn(0f, 1f)
        }

        assertEquals(0.0f, paginatedProgress(0, 6))
        assertEquals(0.2f, paginatedProgress(1, 6))
        assertEquals(0.6f, paginatedProgress(3, 6))
        assertEquals(1.0f, paginatedProgress(5, 6))
    }

    @Test
    fun testShouldAutoAdvanceOnBottomScroll_guardsAndTriggers() {
        // Triggers only at bottom (!canScrollForward), with deliberate downward overscroll (y <= -60)
        assertTrue(
            shouldAutoAdvanceOnBottomScroll(
                hasNextChapter = true,
                alreadyTriggered = false,
                canScrollForward = false,
                downwardScrollDeltaY = -80f,
                isEmptyPages = false
            )
        )

        // Does not trigger on light/accidental scroll at bottom (e.g. -12f)
        assertFalse(
            shouldAutoAdvanceOnBottomScroll(
                hasNextChapter = true,
                alreadyTriggered = false,
                canScrollForward = false,
                downwardScrollDeltaY = -12f,
                isEmptyPages = false
            )
        )

        // Does not trigger if still able to scroll forward
        assertFalse(
            shouldAutoAdvanceOnBottomScroll(
                hasNextChapter = true,
                alreadyTriggered = false,
                canScrollForward = true,
                downwardScrollDeltaY = -200f,
                isEmptyPages = false
            )
        )

        // Does not trigger on upward scroll or tiny jitter
        assertFalse(
            shouldAutoAdvanceOnBottomScroll(
                hasNextChapter = true,
                alreadyTriggered = false,
                canScrollForward = false,
                downwardScrollDeltaY = 10f,
                isEmptyPages = false
            )
        )
        assertFalse(
            shouldAutoAdvanceOnBottomScroll(
                hasNextChapter = true,
                alreadyTriggered = false,
                canScrollForward = false,
                downwardScrollDeltaY = -2f,
                isEmptyPages = false
            )
        )

        // Does not trigger twice or when no next chapter or empty pages
        assertFalse(
            shouldAutoAdvanceOnBottomScroll(
                hasNextChapter = true,
                alreadyTriggered = true,
                canScrollForward = false,
                downwardScrollDeltaY = -200f,
                isEmptyPages = false
            )
        )
        assertFalse(
            shouldAutoAdvanceOnBottomScroll(
                hasNextChapter = false,
                alreadyTriggered = false,
                canScrollForward = false,
                downwardScrollDeltaY = -200f,
                isEmptyPages = false
            )
        )
        assertFalse(
            shouldAutoAdvanceOnBottomScroll(
                hasNextChapter = true,
                alreadyTriggered = false,
                canScrollForward = false,
                downwardScrollDeltaY = -200f,
                isEmptyPages = true
            )
        )
    }

    @Test
    fun testReaderRtlVsLtrBottomNavAndSliderMapping() {
        val rtlNav = resolveReaderBottomNav(isRtl = true, hasPreviousChapter = true, hasNextChapter = false)
        assertTrue(rtlNav.leftIsNext)
        assertFalse(rtlNav.leftEnabled)
        assertFalse(rtlNav.rightIsNext)
        assertTrue(rtlNav.rightEnabled)

        val ltrNav = resolveReaderBottomNav(isRtl = false, hasPreviousChapter = true, hasNextChapter = false)
        assertFalse(ltrNav.leftIsNext)
        assertTrue(ltrNav.leftEnabled)
        assertTrue(ltrNav.rightIsNext)
        assertFalse(ltrNav.rightEnabled)

        assertEquals(0.75f, mapReaderSliderFraction(0.25f, isRtl = true), 0.001f)
        assertEquals(0.25f, mapReaderSliderFraction(0.25f, isRtl = false), 0.001f)
    }

    @Test
    fun testComputeWebtoonScrollbarMetrics_tracksPositionAndBounds() {
        val top = computeWebtoonScrollbarMetrics(
            firstVisibleIndex = 0,
            firstVisibleItemScrollOffset = 0,
            firstVisibleItemHeight = 500,
            visibleItemsCount = 2,
            totalItemsCount = 10
        )
        assertEquals(0.2f, top.thumbSizeFraction)
        assertEquals(0.0f, top.thumbOffsetFraction)

        val bottom = computeWebtoonScrollbarMetrics(
            firstVisibleIndex = 8,
            firstVisibleItemScrollOffset = 0,
            firstVisibleItemHeight = 500,
            visibleItemsCount = 2,
            totalItemsCount = 10
        )
        assertEquals(0.2f, bottom.thumbSizeFraction)
        assertEquals(0.8f, bottom.thumbOffsetFraction)

        // When all items fit on screen, thumb fills track
        val fitsAll = computeWebtoonScrollbarMetrics(
            firstVisibleIndex = 0,
            firstVisibleItemScrollOffset = 0,
            firstVisibleItemHeight = 500,
            visibleItemsCount = 4,
            totalItemsCount = 4
        )
        assertEquals(1.0f, fitsAll.thumbSizeFraction)
        assertEquals(0.0f, fitsAll.thumbOffsetFraction)

        // Scrollbar drag target matches scrollable range (total - visible)
        assertEquals(0, computeWebtoonScrollTargetIndex(0.0f, visibleItemsCount = 2, totalItemsCount = 10))
        assertEquals(4, computeWebtoonScrollTargetIndex(0.5f, visibleItemsCount = 2, totalItemsCount = 10))
        assertEquals(8, computeWebtoonScrollTargetIndex(1.0f, visibleItemsCount = 2, totalItemsCount = 10))
        assertEquals(0, computeWebtoonScrollTargetIndex(1.0f, visibleItemsCount = 4, totalItemsCount = 4))
    }

    @Test
    fun testShouldAutoHideReaderControls_onlyWhenVisibleAndIdle() {
        assertTrue(
            shouldAutoHideReaderControls(
                areControlsVisible = true,
                isSettingsOpen = false,
                isDraggingScrollbar = false,
                isAutoscrollActive = false
            )
        )
        assertFalse(shouldAutoHideReaderControls(areControlsVisible = false, isSettingsOpen = false, isDraggingScrollbar = false, isAutoscrollActive = false))
        assertFalse(shouldAutoHideReaderControls(areControlsVisible = true, isSettingsOpen = true, isDraggingScrollbar = false, isAutoscrollActive = false))
        assertFalse(shouldAutoHideReaderControls(areControlsVisible = true, isSettingsOpen = false, isDraggingScrollbar = true, isAutoscrollActive = false))
        assertFalse(shouldAutoHideReaderControls(areControlsVisible = true, isSettingsOpen = false, isDraggingScrollbar = false, isAutoscrollActive = true))
    }

    @Test
    fun testShouldResetReaderScroll_onlyResetsOnChapterChange() {
        // Same chapter restored after process death -> preserve scroll position
        assertFalse(shouldResetReaderScroll(previousChapterUrl = "ch-210", currentChapterUrl = "ch-210"))
        // Navigated to another chapter -> reset scroll to top
        assertTrue(shouldResetReaderScroll(previousChapterUrl = "ch-210", currentChapterUrl = "ch-211"))
    }

    @Test
    fun testComputeReaderDecodeSize_clampsBounds() {
        val defaultSize = computeReaderDecodeSize()
        assertEquals(Size(2048, 4096), defaultSize)

        val clampedLow = computeReaderDecodeSize(maxWidthPx = 100, maxHeightPx = 100)
        assertEquals(Size(320, 480), clampedLow)

        val clampedHigh = computeReaderDecodeSize(maxWidthPx = 8000, maxHeightPx = 12000)
        assertEquals(Size(2048, 4096), clampedHigh)
    }

    @Test
    fun testFormatImageLoadError_surfacesCleartextAndFallbacks() {
        val cleartextMsg = formatImageLoadError(
            url = "http://example.com/page1.jpg",
            throwableMessage = "Cleartext HTTP traffic to example.com not permitted"
        )
        assertTrue(cleartextMsg.contains("HTTPS required"))

        val genericMsg = formatImageLoadError(
            url = "https://example.com/page1.jpg",
            throwableMessage = "HTTP 404"
        )
        assertEquals("HTTP 404", genericMsg)

        val emptyMsg = formatImageLoadError(url = null, throwableMessage = null)
        assertEquals("Image could not be retrieved", emptyMsg)
    }

    @Test
    fun testIsReaderChapterFinished_boundariesAndModes() {
        // Loading (0 pages) never marks chapter finished in any mode
        assertFalse(
            isReaderChapterFinished(
                readingMode = DefaultReadingMode.WEBTOON,
                pageCount = 0,
                firstVisibleItemIndex = 0,
                lastVisibleItemIndex = 0,
                canScrollForward = false,
                pagerCurrentPage = 0,
                isDualSpreadActive = false,
                spreadCount = 0
            )
        )
        assertFalse(
            isReaderChapterFinished(
                readingMode = DefaultReadingMode.RIGHT_TO_LEFT,
                pageCount = 0,
                firstVisibleItemIndex = 0,
                lastVisibleItemIndex = 0,
                canScrollForward = false,
                pagerCurrentPage = 0,
                isDualSpreadActive = true,
                spreadCount = 0
            )
        )

        // One-page chapter
        assertTrue(
            isReaderChapterFinished(
                readingMode = DefaultReadingMode.LEFT_TO_RIGHT,
                pageCount = 1,
                firstVisibleItemIndex = 0,
                lastVisibleItemIndex = 0,
                canScrollForward = false,
                pagerCurrentPage = 0,
                isDualSpreadActive = false,
                spreadCount = 0
            )
        )
        assertTrue(
            isReaderChapterFinished(
                readingMode = DefaultReadingMode.WEBTOON,
                pageCount = 1,
                firstVisibleItemIndex = 1,
                lastVisibleItemIndex = 1,
                canScrollForward = false,
                pagerCurrentPage = 0,
                isDualSpreadActive = false,
                spreadCount = 0
            )
        )

        // Multi-page dual-spread finishes on last spread (spreadCount - 1)
        assertFalse(
            isReaderChapterFinished(
                readingMode = DefaultReadingMode.RIGHT_TO_LEFT,
                pageCount = 5,
                firstVisibleItemIndex = 0,
                lastVisibleItemIndex = 0,
                canScrollForward = true,
                pagerCurrentPage = 1,
                isDualSpreadActive = true,
                spreadCount = 3
            )
        )
        assertTrue(
            isReaderChapterFinished(
                readingMode = DefaultReadingMode.RIGHT_TO_LEFT,
                pageCount = 5,
                firstVisibleItemIndex = 0,
                lastVisibleItemIndex = 0,
                canScrollForward = false,
                pagerCurrentPage = 2,
                isDualSpreadActive = true,
                spreadCount = 3
            )
        )

        // Webtoon multi-page: still scrolling -> false; bottom of last page -> true
        assertFalse(
            isReaderChapterFinished(
                readingMode = DefaultReadingMode.WEBTOON,
                pageCount = 10,
                firstVisibleItemIndex = 9,
                lastVisibleItemIndex = 10,
                canScrollForward = true,
                pagerCurrentPage = 0,
                isDualSpreadActive = false,
                spreadCount = 0
            )
        )
        assertTrue(
            isReaderChapterFinished(
                readingMode = DefaultReadingMode.WEBTOON,
                pageCount = 10,
                firstVisibleItemIndex = 10,
                lastVisibleItemIndex = 10,
                canScrollForward = false,
                pagerCurrentPage = 0,
                isDualSpreadActive = false,
                spreadCount = 0
            )
        )
    }

    @Test
    fun testIsNovelChapterFinished_andAutoMarkReadSetting() {
        assertFalse(isNovelChapterFinished(paragraphCount = 0, lastVisibleItemIndex = 0, canScrollForward = false))
        assertFalse(isNovelChapterFinished(paragraphCount = 20, lastVisibleItemIndex = 10, canScrollForward = true))
        assertTrue(isNovelChapterFinished(paragraphCount = 20, lastVisibleItemIndex = 20, canScrollForward = true))
        assertTrue(isNovelChapterFinished(paragraphCount = 1, lastVisibleItemIndex = 1, canScrollForward = false))

        val repo = FakeSettingsRepository()
        assertTrue(repo.autoMarkReadOnFinish.value)
        repo.setAutoMarkReadOnFinish(false)
        assertFalse(repo.autoMarkReadOnFinish.value)
    }

    private fun assertNotNull(value: Any?) {
        assertTrue(value != null)
    }
}
