package data.updates

import core.source.SourceManga
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SmartUpdateCoordinatorTest {

    private fun manga(url: String, title: String, sourceId: Long) = SourceManga(
        url = url,
        title = title,
        sourceId = sourceId
    )

    @Test
    fun orderLibraryForSmartUpdatesPutsLargestSourceGroupFirst() {
        val input = listOf(
            manga("a", "Zeta", sourceId = 10L),
            manga("b", "Beta", sourceId = 20L),
            manga("c", "Alpha", sourceId = 20L),
            manga("d", "Gamma", sourceId = 30L),
            manga("e", "Delta", sourceId = 20L)
        )

        val ordered = SmartUpdateCoordinator.orderLibraryForSmartUpdates(input)

        assertEquals(
            listOf("c", "b", "e", "a", "d"),
            ordered.map { it.url }
        )
    }

    @Test
    fun filterLibraryForUpdateHandlesNullSubsetAndEmpty() {
        val input = listOf(
            manga("m1", "One", sourceId = 1L),
            manga("m2", "Two", sourceId = 1L),
            manga("m3", "Three", sourceId = 2L)
        )

        assertEquals(input, SmartUpdateCoordinator.filterLibraryForUpdate(input, null))
        assertEquals(listOf("m1", "m3"), SmartUpdateCoordinator.filterLibraryForUpdate(input, setOf("m1", "m3")).map { it.url })
        assertTrue(SmartUpdateCoordinator.filterLibraryForUpdate(input, emptySet()).isEmpty())
    }

    @Test
    fun sanitizeErrorReasonStripsUrlsMultilineAndLongMessages() {
        val urlErr = IllegalStateException("GET https://secret.example.com/path?token=abc failed\nstack line 2")
        val sanitized = SmartUpdateCoordinator.sanitizeErrorReason(urlErr)
        assertFalse(sanitized.contains("secret.example.com"))
        assertFalse(sanitized.contains("token=abc"))
        assertFalse(sanitized.contains("\n"))
        assertEquals("GET [url] failed", sanitized)

        val longMsg = "E".repeat(200)
        val truncated = SmartUpdateCoordinator.sanitizeErrorReason(RuntimeException(longMsg))
        assertEquals(120, truncated.length)
        assertTrue(truncated.endsWith("…"))

        assertEquals("Source refresh failed", SmartUpdateCoordinator.sanitizeErrorReason(null))
        assertEquals("IllegalArgumentException", SmartUpdateCoordinator.sanitizeErrorReason(IllegalArgumentException("")))
    }

    @Test
    fun mergeUpdateErrorsClearsSucceededAndUpdatesFailures() {
        val m1 = manga("m1", "One", 1L)
        val m2 = manga("m2", "Two", 1L)
        val m3 = manga("m3", "Three", 2L)

        val existing = listOf(
            UpdateErrorEntry(m1, "Old error", 10L),
            UpdateErrorEntry(m2, "Timeout", 10L)
        )
        val merged = SmartUpdateCoordinator.mergeUpdateErrors(
            existingErrors = existing,
            succeededUrls = setOf("m1"),
            newErrors = listOf(
                UpdateErrorEntry(m2, "HTTP 503", 20L),
                UpdateErrorEntry(m3, "Offline", 20L)
            )
        )

        assertEquals(listOf("m2", "m3"), merged.map { it.manga.url })
        assertEquals("HTTP 503", merged.first { it.manga.url == "m2" }.reason)
        assertEquals("Offline", merged.first { it.manga.url == "m3" }.reason)
    }
}
