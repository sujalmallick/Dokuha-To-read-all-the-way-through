package io.panel.reader

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import core.extensions.ExtensionManager
import core.extensions.Sha256
import core.extensions.js.ExtensionCatalogItem
import core.extensions.js.ExtensionType
import core.extensions.js.HeadlessCloudflareSolver
import core.storage.InMemoryKeyValueStorage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class SecurityHardening150Test {

    @Test
    fun installExtension_rejectsBlankMalformedAndMismatchedSha256() = runBlocking {
        val script = "var manifest = { id: 'sec-ext', name: 'Sec', version: '1.0.0', lang: 'en', baseUrl: 'https://example.com' };"
        val client = HttpClient(MockEngine { respond(script, HttpStatusCode.OK) })
        val manager = ExtensionManager(storage = InMemoryKeyValueStorage(), httpClient = client)

        val baseItem = ExtensionCatalogItem(
            id = "sec-ext",
            name = "Sec",
            version = "1.0.0",
            lang = "en",
            baseUrl = "https://example.com",
            type = ExtensionType.COMIC,
            pkg = "https://example.com/sec.js"
        )

        assertFalse(manager.installExtension(baseItem.copy(sha256 = ""), "https://example.com"))
        assertFalse(manager.installExtension(baseItem.copy(sha256 = "not-a-sha256"), "https://example.com"))
        assertFalse(manager.installExtension(baseItem.copy(sha256 = "0".repeat(64)), "https://example.com"))
        assertTrue(manager.installExtension(baseItem.copy(sha256 = Sha256.hashHex(script)), "https://example.com"))
    }

    @Test
    fun headlessCloudflareSolver_rejectsDisallowedSchemesAndPrivateHosts() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val solver = HeadlessCloudflareSolver(context)

        for (badUrl in listOf("file:///etc/passwd", "javascript:alert(1)", "http://127.0.0.1/admin", "http://169.254.169.254/latest")) {
            val result = solver.solve(badUrl, "Mozilla/5.0", timeoutMs = 500L)
            assertFalse(result.success, "Expected $badUrl to be rejected")
            assertEquals("Invalid or disallowed challenge URL", result.errorMessage)
        }
    }
}
