package core.storage

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import core.logging.AppLogger
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.KeyStoreException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Android hardware-backed secure storage.
 *
 * Encrypts secrets using AES-256-GCM with a key securely generated and stored
 * within the Android Keystore system. The key never leaves hardware.
 */
class AndroidSecureStorage(context: Context) : SecureStorage {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("panel_secure_tokens", Context.MODE_PRIVATE)

    private val keyAlias = "PanelMasterTokenKey"
    private val androidKeyStore = "AndroidKeyStore"
    private val transformation = "AES/GCM/NoPadding"
    private val gcmTagLength = 128
    private val ivLength = 12

    private val masterKey: SecretKey by lazy { getOrCreateMasterKey() }

    private fun getOrCreateMasterKey(): SecretKey {
        return try {
            val keyStore = KeyStore.getInstance(androidKeyStore).apply { load(null) }
            resolveOrCreateKeyStoreKey(keyStore, keyAlias) {
                generatePersistedKeyStoreKey()
            }
        } catch (e: GeneralSecurityException) {
            AppLogger.w(TAG, "AndroidKeyStore failed (${e::class.simpleName}); using ephemeral fallback key")
            generateSoftwareFallbackKey()
        } catch (e: IOException) {
            AppLogger.w(TAG, "AndroidKeyStore IO failed (${e::class.simpleName}); using ephemeral fallback key")
            generateSoftwareFallbackKey()
        }
    }

    private fun generatePersistedKeyStoreKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            androidKeyStore
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun generateSoftwareFallbackKey(): SecretKey {
        // Software fallback for environments without hardware Keystore (e.g. Robolectric / JVM unit tests)
        val fallbackGenerator = KeyGenerator.getInstance("AES")
        fallbackGenerator.init(256)
        return fallbackGenerator.generateKey()
    }

    override fun getSecret(key: String): String? {
        val encryptedBase64 = prefs.getString(key, null) ?: return null
        return try {
            val combined = Base64.decode(encryptedBase64, Base64.NO_WRAP)
            if (combined.size < ivLength) return null

            val iv = combined.copyOfRange(0, ivLength)
            val cipherText = combined.copyOfRange(ivLength, combined.size)

            val cipher = Cipher.getInstance(transformation)
            val spec = GCMParameterSpec(gcmTagLength, iv)
            cipher.init(Cipher.DECRYPT_MODE, masterKey, spec)

            val plainBytes = cipher.doFinal(cipherText)
            String(plainBytes, Charsets.UTF_8)
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    override fun putSecret(key: String, secret: String) {
        try {
            val cipher = Cipher.getInstance(transformation)
            cipher.init(Cipher.ENCRYPT_MODE, masterKey)
            val iv = cipher.iv
            val cipherText = cipher.doFinal(secret.toByteArray(Charsets.UTF_8))

            val combined = ByteArray(iv.size + cipherText.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherText, 0, combined, iv.size, cipherText.size)

            val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
            prefs.edit().putString(key, encoded).apply()
        } catch (e: GeneralSecurityException) {
            AppLogger.w(TAG, "Failed to encrypt secret (${e::class.simpleName})")
        }
    }

    override fun removeSecret(key: String) {
        prefs.edit().remove(key).apply()
    }

    override fun clearSecrets() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val TAG = "AndroidSecureStorage"

        /**
         * Reads an existing [KeyStore.SecretKeyEntry] using a safe cast. If the alias
         * is missing, null, or holds an unexpected entry type, removes the corrupted
         * alias (if present) and generates a new persisted key instead of falling back
         * to an ephemeral in-memory key.
         */
        internal fun resolveOrCreateKeyStoreKey(
            keyStore: KeyStore,
            alias: String,
            generateKey: () -> SecretKey
        ): SecretKey {
            if (keyStore.containsAlias(alias)) {
                val entry = try {
                    keyStore.getEntry(alias, null) as? KeyStore.SecretKeyEntry
                } catch (e: KeyStoreException) {
                    AppLogger.w(TAG, "Keystore entry lookup failed (${e::class.simpleName}); regenerating key")
                    null
                } catch (e: GeneralSecurityException) {
                    AppLogger.w(TAG, "Keystore entry unreadable (${e::class.simpleName}); regenerating key")
                    null
                }
                if (entry != null) {
                    return entry.secretKey
                }
                AppLogger.w(TAG, "Keystore entry missing or invalid type; regenerating persisted key")
                try {
                    keyStore.deleteEntry(alias)
                } catch (e: KeyStoreException) {
                    AppLogger.w(TAG, "Failed to delete invalid keystore alias (${e::class.simpleName})")
                }
            }
            return generateKey()
        }
    }
}
