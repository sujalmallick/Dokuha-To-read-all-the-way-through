package core.reader

import data.settings.FakeSettingsRepository
import data.settings.resolveReaderSettings
import ui.screens.webtoonreader.PagedNextAction
import ui.screens.webtoonreader.computePagerPageCount
import ui.screens.webtoonreader.resolvePagedNextAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Phase2ReaderPolishTest {

    @Test
    fun computePagerPageCount_respectsTransitionPagesToggle() {
        assertEquals(11, computePagerPageCount(baseContentCount = 10, showChapterTransitionPages = true))
        assertEquals(10, computePagerPageCount(baseContentCount = 10, showChapterTransitionPages = false))
        assertEquals(1, computePagerPageCount(baseContentCount = 0, showChapterTransitionPages = true))
        assertEquals(0, computePagerPageCount(baseContentCount = 0, showChapterTransitionPages = false))
        assertEquals(0, computePagerPageCount(baseContentCount = -3, showChapterTransitionPages = false))
    }

    @Test
    fun resolvePagedNextAction_handlesMidLastAndDisabledTransitionCard() {
        assertEquals(
            PagedNextAction.ScrollToPage(3),
            resolvePagedNextAction(
                currentPage = 2,
                baseContentCount = 5,
                showChapterTransitionPages = false,
                hasNextChapter = true
            )
        )
        assertEquals(
            PagedNextAction.ScrollToPage(5),
            resolvePagedNextAction(
                currentPage = 4,
                baseContentCount = 5,
                showChapterTransitionPages = true,
                hasNextChapter = true
            )
        )
        assertEquals(
            PagedNextAction.AdvanceChapter,
            resolvePagedNextAction(
                currentPage = 4,
                baseContentCount = 5,
                showChapterTransitionPages = false,
                hasNextChapter = true
            )
        )
        assertEquals(
            PagedNextAction.None,
            resolvePagedNextAction(
                currentPage = 4,
                baseContentCount = 5,
                showChapterTransitionPages = false,
                hasNextChapter = false
            )
        )
    }

    @Test
    fun scrollOffsetCodec_roundTripsAndChecksExpectedPage() {
        var entries = emptyList<SavedChapterOffsetEntry>()
        entries = ChapterScrollOffsetCodec.put(entries, "https://example.com/ch1", pageIndex = 3, offsetPx = 420)
        val decoded = ChapterScrollOffsetCodec.decode(ChapterScrollOffsetCodec.encode(entries))

        assertEquals(420, ChapterScrollOffsetCodec.getOffsetPx(decoded, "https://example.com/ch1", expectedPageIndex = 3))
        assertEquals(0, ChapterScrollOffsetCodec.getOffsetPx(decoded, "https://example.com/ch1", expectedPageIndex = 2))
        assertEquals(0, ChapterScrollOffsetCodec.getOffsetPx(decoded, "https://example.com/other", expectedPageIndex = 3))
    }

    @Test
    fun scrollOffsetCodec_clampsAndRejectsInvalidOrMalformedInputs() {
        assertTrue(ChapterScrollOffsetCodec.decode("not valid json").isEmpty())
        assertTrue(ChapterScrollOffsetCodec.decode("").isEmpty())

        val tooLongKey = "https://example.com/" + "a".repeat(MAX_SCROLL_OFFSET_KEY_LENGTH)
        var entries = emptyList<SavedChapterOffsetEntry>()
        entries = ChapterScrollOffsetCodec.put(entries, "   ", pageIndex = 1, offsetPx = 100)
        entries = ChapterScrollOffsetCodec.put(entries, tooLongKey, pageIndex = 1, offsetPx = 100)
        assertTrue(entries.isEmpty())

        entries = ChapterScrollOffsetCodec.put(entries, "ch/clamped", pageIndex = -4, offsetPx = 999_999)
        assertEquals(
            MAX_SAVED_SCROLL_OFFSET_PX,
            ChapterScrollOffsetCodec.getOffsetPx(entries, "ch/clamped", expectedPageIndex = 0)
        )

        // Saving page 0, offset 0 clears an existing entry instead of bloating storage
        entries = ChapterScrollOffsetCodec.put(entries, "ch/clamped", pageIndex = 0, offsetPx = 0)
        assertTrue(entries.isEmpty())
    }

    @Test
    fun scrollOffsetCodec_evictsLeastRecentlyUpdatedBeyondMaxEntries() {
        var entries = emptyList<SavedChapterOffsetEntry>()
        for (i in 1..5) {
            entries = ChapterScrollOffsetCodec.put(entries, "ch/$i", pageIndex = 1, offsetPx = i * 10, maxEntries = 3)
        }
        assertEquals(3, entries.size)
        assertEquals(0, ChapterScrollOffsetCodec.getOffsetPx(entries, "ch/1", expectedPageIndex = 1))
        assertEquals(0, ChapterScrollOffsetCodec.getOffsetPx(entries, "ch/2", expectedPageIndex = 1))
        assertEquals(30, ChapterScrollOffsetCodec.getOffsetPx(entries, "ch/3", expectedPageIndex = 1))
        assertEquals(50, ChapterScrollOffsetCodec.getOffsetPx(entries, "ch/5", expectedPageIndex = 1))
    }

    @Test
    fun settingsRepository_defaultsAndUpdatesTransitionToggleAndScrollOffset() {
        val repo = FakeSettingsRepository()
        assertTrue(repo.showChapterTransitionPages.value)
        assertTrue(resolveReaderSettings("title", repo, null).showChapterTransitionPages)

        repo.setShowChapterTransitionPages(false)
        assertFalse(repo.showChapterTransitionPages.value)
        assertFalse(resolveReaderSettings("title", repo, null).showChapterTransitionPages)

        repo.saveChapterScrollOffset("ch/42", pageIndex = 2, offsetPx = 315)
        assertEquals(315, repo.getChapterScrollOffset("ch/42", expectedPageIndex = 2))
        assertEquals(0, repo.getChapterScrollOffset("ch/42", expectedPageIndex = 5))
    }
}
