package core.storage

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import java.io.InputStream
import java.io.OutputStream
import java.security.Key
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.KeyStoreSpi
import java.security.cert.Certificate
import java.util.Collections
import java.util.Date
import java.util.Enumeration
import javax.crypto.KeyGenerator
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class AndroidSecureStorageTest {

    private class StubKeyStoreSpi(
        private val entries: MutableMap<String, KeyStore.Entry?> = mutableMapOf(),
        private val throwOnGetEntry: Boolean = false
    ) : KeyStoreSpi() {
        var deletedAliases = mutableListOf<String>()

        override fun engineGetKey(alias: String?, password: CharArray?): Key? = null
        override fun engineGetCertificateChain(alias: String?): Array<Certificate>? = null
        override fun engineGetCertificate(alias: String?): Certificate? = null
        override fun engineGetCreationDate(alias: String?): Date? = null
        override fun engineSetKeyEntry(alias: String?, key: Key?, password: CharArray?, chain: Array<out Certificate>?) = Unit
        override fun engineSetKeyEntry(alias: String?, key: ByteArray?, chain: Array<out Certificate>?) = Unit
        override fun engineSetCertificateEntry(alias: String?, cert: Certificate?) = Unit
        override fun engineDeleteEntry(alias: String) {
            deletedAliases.add(alias)
            entries.remove(alias)
        }
        override fun engineAliases(): Enumeration<String> = Collections.enumeration(entries.keys)
        override fun engineContainsAlias(alias: String): Boolean = entries.containsKey(alias)
        override fun engineSize(): Int = entries.size
        override fun engineIsKeyEntry(alias: String?): Boolean = false
        override fun engineIsCertificateEntry(alias: String?): Boolean = false
        override fun engineGetCertificateAlias(cert: Certificate?): String? = null
        override fun engineStore(stream: OutputStream?, password: CharArray?) = Unit
        override fun engineLoad(stream: InputStream?, password: CharArray?) = Unit
        override fun engineGetEntry(alias: String, protParam: KeyStore.ProtectionParameter?): KeyStore.Entry? {
            if (throwOnGetEntry) throw KeyStoreException("simulated lookup failure")
            return entries[alias]
        }
    }

    private fun newKeyStore(spi: KeyStoreSpi): KeyStore =
        object : KeyStore(spi, null, "TestKeyStore") {}.apply { load(null) }

    private fun newTestAesKey() = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    @Test
    fun resolveOrCreateKeyStoreKey_generatesWhenAliasMissing() {
        val keyStore = newKeyStore(StubKeyStoreSpi())
        var generated = false
        val expectedKey = newTestAesKey()

        val actual = AndroidSecureStorage.resolveOrCreateKeyStoreKey(keyStore, "missing_alias") {
            generated = true
            expectedKey
        }

        assertTrue(generated)
        assertSame(expectedKey, actual)
    }

    @Test
    fun resolveOrCreateKeyStoreKey_returnsExistingSecretKeyWithoutRegenerating() {
        val existingKey = newTestAesKey()
        val spi = StubKeyStoreSpi(mutableMapOf("existing_alias" to KeyStore.SecretKeyEntry(existingKey)))
        val keyStore = newKeyStore(spi)
        var regenerated = false

        val actual = AndroidSecureStorage.resolveOrCreateKeyStoreKey(keyStore, "existing_alias") {
            regenerated = true
            newTestAesKey()
        }

        assertFalse(regenerated)
        assertSame(existingKey, actual)
        assertTrue(spi.deletedAliases.isEmpty())
    }

    @Test
    fun resolveOrCreateKeyStoreKey_deletesAndRegeneratesWhenEntryIsNullOrThrows() {
        val nullEntrySpi = StubKeyStoreSpi(mutableMapOf("bad_alias" to null))
        val nullEntryKeyStore = newKeyStore(nullEntrySpi)
        val regeneratedKey1 = newTestAesKey()
        val actual1 = AndroidSecureStorage.resolveOrCreateKeyStoreKey(nullEntryKeyStore, "bad_alias") {
            regeneratedKey1
        }
        assertSame(regeneratedKey1, actual1)
        assertEquals(listOf("bad_alias"), nullEntrySpi.deletedAliases)

        val throwingSpi = StubKeyStoreSpi(
            mutableMapOf("broken_alias" to KeyStore.SecretKeyEntry(newTestAesKey())),
            throwOnGetEntry = true
        )
        val throwingKeyStore = newKeyStore(throwingSpi)
        val regeneratedKey2 = newTestAesKey()
        val actual2 = AndroidSecureStorage.resolveOrCreateKeyStoreKey(throwingKeyStore, "broken_alias") {
            regeneratedKey2
        }
        assertSame(regeneratedKey2, actual2)
        assertEquals(listOf("broken_alias"), throwingSpi.deletedAliases)
    }

    @Test
    fun putGetAndCorruptCiphertext_roundTripsAndReturnsNullOnCorruptData() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = AndroidSecureStorage(context)
        storage.clearSecrets()

        storage.putSecret("token", "secret-value")
        assertEquals("secret-value", storage.getSecret("token"))

        context.getSharedPreferences("panel_secure_tokens", Context.MODE_PRIVATE)
            .edit()
            .putString("corrupt", "not-valid-base64!!!")
            .commit()
        assertNull(storage.getSecret("corrupt"))

        storage.removeSecret("token")
        assertNull(storage.getSecret("token"))
    }
}
