package data.tracker

import core.storage.SecureStorage
import data.profile.TrackerService
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrackerAuthExpiryTest {

    private class MemorySecureStorage : SecureStorage {
        private val map = mutableMapOf<String, String>()
        override fun getSecret(key: String): String? = map[key]
        override fun putSecret(key: String, secret: String) {
            map[key] = secret
        }
        override fun removeSecret(key: String) {
            map.remove(key)
        }
        override fun clearSecrets() {
            map.clear()
        }
    }

    @Test
    fun syncProgress_on401_clearsTokenAndReturnsAuthExpiredForAnilistAndMal() = runTest {
        for (service in listOf(TrackerService.ANILIST, TrackerService.MY_ANIME_LIST)) {
            val secure = MemorySecureStorage().apply {
                putSecret("tracker_token_${service.name.lowercase()}", "expired-token")
            }
            val client = HttpClient(
                MockEngine {
                    respond(content = """{"error":"unauthorized"}""", status = HttpStatusCode.Unauthorized)
                }
            )
            val repo = ProductionTrackerRepository(
                secureStorage = secure,
                isDebug = false,
                httpClient = client
            )
            val result = repo.syncProgress(
                TrackBinding(
                    mangaUrl = "https://example.com/manga",
                    service = service,
                    remoteId = 42L,
                    remoteTitle = "Test"
                )
            )
            assertTrue(result.isFailure)
            assertIs<TrackerAuthExpiredException>(result.exceptionOrNull())
            assertNull(secure.getSecret("tracker_token_${service.name.lowercase()}"))
            assertFalse(repo.trackers.value.first { it.service == service }.isConnected)
        }
    }

    @Test
    fun searchMedia_on403_returnsAuthExpiredWithoutClearingToken() = runTest {
        val secure = MemorySecureStorage().apply {
            putSecret("tracker_token_my_anime_list", "maybe-valid-token")
        }
        val client = HttpClient(
            MockEngine {
                respond(content = """{"error":"forbidden"}""", status = HttpStatusCode.Forbidden)
            }
        )
        val repo = ProductionTrackerRepository(
            secureStorage = secure,
            isDebug = false,
            httpClient = client
        )
        val result = repo.searchMedia(TrackerService.MY_ANIME_LIST, "naruto")
        assertTrue(result.isFailure)
        assertIs<TrackerAuthExpiredException>(result.exceptionOrNull())
        assertEquals("maybe-valid-token", secure.getSecret("tracker_token_my_anime_list"))
    }
}
