package io.panel.reader

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import core.extensions.ExtensionRepoValidator
import core.extensions.js.JsBridge
import core.extensions.js.JsEngine
import core.source.ComicSource
import core.source.MangasPage
import core.source.SourceChapter
import core.source.SourceFilter
import core.source.SourceManga
import core.source.SourcePage
import data.repository.SqlDelightPanelRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.panel.reader.db.PanelDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class JsBridgeSsrfAndCancellationTest {

    @Test
    fun ssrfValidator_blocksPrivateLoopbackLinkLocalIpv6AndNonHttpSchemes() {
        val blocked = listOf(
            "http://127.0.0.1:8080/admin",
            "http://localhost:3000/api",
            "http://sub.localhost/test",
            "http://10.0.0.1/internal",
            "http://172.16.0.1/internal",
            "http://192.168.1.1/router",
            "http://169.254.169.254/latest/meta-data/",
            "http://100.64.0.1/cgnat",
            "http://0.0.0.0:8080",
            "http://[::1]:8080",
            "http://[::ffff:127.0.0.1]/",
            "http://[fd12:3456::1]/",
            "http://[fe80::1]/",
            "file:///etc/passwd",
            "ftp://example.com/file"
        )
        for (url in blocked) {
            val res = ExtensionRepoValidator.validateOutboundHttpUrl(url, dnsResolver = null)
            assertTrue(res.isFailure, "Expected SSRF validator to block: $url")
        }

        assertTrue(ExtensionRepoValidator.validateOutboundHttpUrl("https://example.com/manga", dnsResolver = null).isSuccess)
        assertTrue(ExtensionRepoValidator.validateOutboundHttpUrl("http://8.8.8.8/dns", dnsResolver = null).isSuccess)
    }

    @Test
    fun jsBridgeFetch_blocksSsrfAndDnsRebindingBeforeHttpDispatch() = runBlocking {
        var httpDispatched = false
        val client = HttpClient(MockEngine {
            httpDispatched = true
            respond("ok", HttpStatusCode.OK)
        })

        try {
            val bridge = JsBridge(
                httpClient = client,
                urlValidator = { url ->
                    ExtensionRepoValidator.validateOutboundHttpUrl(url) { host ->
                        if (host == "rebind.example.com") listOf("127.0.0.1") else emptyList()
                    }
                }
            )

            assertFailsWith<IllegalArgumentException> {
                bridge.fetch("http://127.0.0.1:8080/secret")
            }
            assertFalse(httpDispatched, "HTTP client must not be called for loopback URL")

            assertFailsWith<IllegalArgumentException> {
                bridge.fetch("https://rebind.example.com/secret")
            }
            assertFalse(httpDispatched, "HTTP client must not be called when DNS resolves to loopback")

            val ok = bridge.fetch("https://example.com/public")
            assertTrue(httpDispatched)
            assertEquals(200, ok.status)
        } finally {
            client.close()
        }
    }

    @Test
    fun jsEngine_concurrentSetupAndEvaluation_completesWithoutDeadlock(): Unit = runBlocking {
        val engine = JsEngine()
        try {
            withTimeout(5_000) {
                val jobs = (1..10).map { i ->
                    async {
                        engine.setGlobalVariable("v_$i", "$i")
                        engine.setGlobalFunction("fn_$i") { args -> args.firstOrNull() }
                        engine.setGlobalAsyncFunction("afn_$i") { args -> args.firstOrNull() }
                    }
                }
                jobs.awaitAll()
            }
        } finally {
            engine.close()
        }
    }

    @Test
    fun sqlDelightPanelRepository_getChapters_rethrowsCancellationException() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val driver = AndroidSqliteDriver(PanelDatabase.Schema, context, null)
        val repo = SqlDelightPanelRepository(database = PanelDatabase(driver))

        val hangingSource = object : ComicSource {
            override val id: Long = 7001L
            override val name: String = "HangingChaptersSource"
            override val baseUrl: String = "https://example.com"
            override val lang: String = "en"
            override val isNsfw: Boolean = false
            override suspend fun getPopular(page: Int): MangasPage = MangasPage(emptyList(), false)
            override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)
            override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = MangasPage(emptyList(), false)
            override suspend fun getMangaDetails(manga: SourceManga): SourceManga = manga
            override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> = suspendCancellableCoroutine { }
            override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = emptyList()
        }

        try {
            repo.registerSource(hangingSource)
            var emissions = 0
            val job = launch {
                repo.getChapters("manga/cancel-ch", sourceId = "7001").collect {
                    emissions++
                }
            }
            delay(50)
            job.cancelAndJoin()
            assertEquals(0, emissions, "Cancelled getChapters() must not swallow CancellationException and emit emptyList()")
        } finally {
            repo.close()
            driver.close()
        }
    }
}
