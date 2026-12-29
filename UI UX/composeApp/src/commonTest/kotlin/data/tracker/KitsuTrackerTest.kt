package data.tracker

import core.storage.InMemoryKeyValueStorage
import core.storage.InMemorySecureStorage
import data.profile.TrackerService
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KitsuTrackerTest {

    @Test
    fun connectSearchAndSyncPatch_kitsuFlowWorks() = runTest {
        val methods = mutableListOf<String>()
        val client = HttpClient(
            MockEngine { req ->
                val url = req.url.toString()
                methods.add("${req.method.value} ${req.url.encodedPath}")
                when {
                    url.contains("/users") -> respond(
                        content = """{"data":[{"id":"99","attributes":{"name":"KitsuReader","slug":"kitsureader"}}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf("Content-Type", "application/vnd.api+json")
                    )
                    url.contains("/manga") -> respond(
                        content = """{"data":[{"id":"1234","attributes":{"canonicalTitle":"Vagabond","chapterCount":327,"posterImage":{"small":"https://img/v.jpg"}}}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf("Content-Type", "application/vnd.api+json")
                    )
                    url.contains("/library-entries") && req.method == HttpMethod.Get -> respond(
                        content = """{"data":[{"id":"555","type":"libraryEntries"}]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf("Content-Type", "application/vnd.api+json")
                    )
                    url.contains("/library-entries/555") && req.method == HttpMethod.Patch -> respond(
                        content = """{"data":{"id":"555","type":"libraryEntries"}}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf("Content-Type", "application/vnd.api+json")
                    )
                    else -> respond(content = "{}", status = HttpStatusCode.NotFound)
                }
            }
        )

        val secure = InMemorySecureStorage()
        val kv = InMemoryKeyValueStorage()
        val repo = ProductionTrackerRepository(
            secureStorage = secure,
            keyValueStorage = kv,
            isDebug = false,
            httpClient = client
        )

        val connected = repo.connectWithToken(TrackerService.KITSU, "kitsu_token_abc").getOrThrow()
        assertTrue(connected.isConnected)
        assertEquals("KitsuReader", connected.username)
        assertEquals("99", kv.getString("tracker_userid_kitsu", ""))

        val results = repo.searchMedia(TrackerService.KITSU, "vagabond").getOrThrow()
        assertEquals(1, results.size)
        assertEquals(1234L, results.first().remoteId)
        assertEquals("Vagabond", results.first().title)
        assertEquals(327, results.first().totalChapters)

        val binding = TrackBinding(
            mangaUrl = "/manga/vagabond",
            service = TrackerService.KITSU,
            remoteId = 1234L,
            remoteTitle = "Vagabond",
            status = TrackReadingStatus.READING,
            lastChapterRead = 42,
            totalChapters = 327
        )
        val synced = repo.syncProgress(binding).getOrThrow()
        assertEquals(42, synced.lastChapterRead)
        assertTrue(methods.any { it == "PATCH /api/edge/library-entries/555" })
    }

    @Test
    fun syncProgress_whenNoExistingEntry_postsNewEntry() = runTest {
        val methods = mutableListOf<String>()
        val client = HttpClient(
            MockEngine { req ->
                val url = req.url.toString()
                methods.add("${req.method.value} ${req.url.encodedPath}")
                when {
                    url.contains("/library-entries") && req.method == HttpMethod.Get -> respond(
                        content = """{"data":[]}""",
                        status = HttpStatusCode.OK,
                        headers = headersOf("Content-Type", "application/vnd.api+json")
                    )
                    url.contains("/library-entries") && req.method == HttpMethod.Post -> respond(
                        content = """{"data":{"id":"777","type":"libraryEntries"}}""",
                        status = HttpStatusCode.Created,
                        headers = headersOf("Content-Type", "application/vnd.api+json")
                    )
                    else -> respond(content = "{}", status = HttpStatusCode.NotFound)
                }
            }
        )

        val secure = InMemorySecureStorage().apply { putSecret("tracker_token_kitsu", "tok") }
        val kv = InMemoryKeyValueStorage().apply { putString("tracker_userid_kitsu", "99") }
        val repo = ProductionTrackerRepository(
            secureStorage = secure,
            keyValueStorage = kv,
            isDebug = false,
            httpClient = client
        )

        val binding = TrackBinding(
            mangaUrl = "/manga/frieren",
            service = TrackerService.KITSU,
            remoteId = 999L,
            remoteTitle = "Frieren",
            status = TrackReadingStatus.PLAN_TO_READ,
            lastChapterRead = 0
        )
        val result = repo.syncProgress(binding)
        assertTrue(result.isSuccess)
        assertTrue(methods.any { it == "POST /api/edge/library-entries" })
    }
}
