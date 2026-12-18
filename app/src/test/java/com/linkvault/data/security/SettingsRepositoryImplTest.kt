package com.linkvault.data.security

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.linkvault.data.settings.SettingsRepositoryImpl
import java.util.Base64
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsRepositoryImplTest {

    private class InMemoryPreferencesDataStore(
        initial: Preferences = emptyPreferences(),
    ) : DataStore<Preferences> {
        private val state = MutableStateFlow(initial)

        override val data: Flow<Preferences> = state

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            val updated = transform(state.value)
            state.value = updated
            return updated
        }
    }

    private class FakeSecretCipher : SecretCipher {
        var failDecrypt = false
        var failEncrypt = false
        var encryptCalls = 0
            private set
        private var sequence = 0

        override fun encrypt(plaintext: String): String {
            encryptCalls++
            check(!failEncrypt) { "Keystore unavailable" }
            sequence++
            val encoded = Base64.getEncoder().encodeToString(plaintext.toByteArray(Charsets.UTF_8))
            return "$PREFIX$sequence:$encoded"
        }

        override fun decrypt(ciphertext: String): String {
            check(!failDecrypt) { "Key invalidated" }
            require(ciphertext.startsWith(PREFIX)) { "Bad ciphertext" }
            val encoded = ciphertext.removePrefix(PREFIX).substringAfter(':')
            val bytes = Base64.getDecoder().decode(encoded)
            return String(bytes, Charsets.UTF_8)
        }

        companion object {
            const val PREFIX = "v1:fake:"
        }
    }

    private val legacyKey = stringPreferencesKey("github_token")
    private val encryptedKey = stringPreferencesKey("github_token_encrypted")

    @Test
    fun `setGithubToken stores encrypted value and decrypts it on read`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val cipher = FakeSecretCipher()
        val repository = SettingsRepositoryImpl(dataStore, cipher)

        repository.setGithubToken("  ghp_secret_token  ")

        assertEquals("ghp_secret_token", repository.githubToken.first())
        val prefs = dataStore.data.first()
        val encrypted = prefs[encryptedKey]
        assertNotNull(encrypted)
        assertFalse(encrypted.orEmpty().contains("ghp_secret_token"))
        assertNull(prefs[legacyKey])
    }

    @Test
    fun `legacy plaintext token is migrated into encrypted storage`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val cipher = FakeSecretCipher()
        val repository = SettingsRepositoryImpl(dataStore, cipher)
        dataStore.edit { prefs ->
            prefs[legacyKey] = "  ghp_legacy_token  "
        }

        assertEquals("ghp_legacy_token", repository.githubToken.first())

        val prefs = dataStore.data.first()
        assertNull(prefs[legacyKey])
        val encrypted = prefs[encryptedKey]
        assertNotNull(encrypted)
        assertEquals("ghp_legacy_token", cipher.decrypt(encrypted!!))
        assertEquals(1, cipher.encryptCalls)
    }

    @Test
    fun `failed encryption leaves the legacy token in DataStore`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val cipher = FakeSecretCipher().apply { failEncrypt = true }
        val repository = SettingsRepositoryImpl(dataStore, cipher)
        dataStore.edit { prefs ->
            prefs[legacyKey] = "ghp_still_safe"
        }

        // The token remains available and is not lost.
        assertEquals("ghp_still_safe", repository.githubToken.first())

        val prefs = dataStore.data.first()
        assertEquals("ghp_still_safe", prefs[legacyKey])
        assertNull(prefs[encryptedKey])
        assertFalse(dataStore.data.first().asMap().values.any { it.toString().contains("v1:fake:") })
    }

    @Test
    fun `empty legacy token is removed without creating an encrypted entry`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val cipher = FakeSecretCipher()
        val repository = SettingsRepositoryImpl(dataStore, cipher)
        dataStore.edit { prefs ->
            prefs[legacyKey] = "   "
        }

        assertEquals("", repository.githubToken.first())

        val prefs = dataStore.data.first()
        assertNull(prefs[legacyKey])
        assertNull(prefs[encryptedKey])
        assertEquals(0, cipher.encryptCalls)
    }

    @Test
    fun `repeated migration after success does not re-encrypt or change ciphertext`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val cipher = FakeSecretCipher()
        val repository = SettingsRepositoryImpl(dataStore, cipher)
        dataStore.edit { prefs ->
            prefs[legacyKey] = "ghp_once"
        }

        assertEquals("ghp_once", repository.githubToken.first())
        val firstCiphertext = dataStore.data.first()[encryptedKey]
        assertNotNull(firstCiphertext)
        assertEquals(1, cipher.encryptCalls)

        // Second read/collection and even a stale plaintext copy must not trigger
        // re-encryption, overwrite the ciphertext, or duplicate anything.
        assertEquals("ghp_once", repository.githubToken.first())
        dataStore.edit { prefs -> prefs[legacyKey] = "ghp_stale_copy" }
        assertEquals("ghp_once", repository.githubToken.first())

        val prefs = dataStore.data.first()
        assertEquals(firstCiphertext, prefs[encryptedKey])
        assertNull(prefs[legacyKey])
        assertEquals(1, cipher.encryptCalls)
    }

    @Test
    fun `existing encrypted token is preserved and legacy plaintext is dropped`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val cipher = FakeSecretCipher()
        val existingEncrypted = FakeSecretCipher.PREFIX + "1:" +
            Base64.getEncoder().encodeToString("ghp_already_encrypted".toByteArray(Charsets.UTF_8))
        val repository = SettingsRepositoryImpl(dataStore, cipher)
        dataStore.edit { prefs ->
            prefs[encryptedKey] = existingEncrypted
            prefs[legacyKey] = "ghp_stale_plaintext"
        }

        assertEquals("ghp_already_encrypted", repository.githubToken.first())

        val prefs = dataStore.data.first()
        assertEquals(existingEncrypted, prefs[encryptedKey])
        assertNull(prefs[legacyKey])
        assertEquals(0, cipher.encryptCalls)
    }

    @Test
    fun `blank token removes the stored secret`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val repository = SettingsRepositoryImpl(dataStore, FakeSecretCipher())

        repository.setGithubToken("ghp_secret_token")
        repository.setGithubToken("   ")

        assertEquals("", repository.githubToken.first())
        assertNull(dataStore.data.first()[encryptedKey])
        assertNull(dataStore.data.first()[legacyKey])
    }

    @Test
    fun `undecryptable token is treated as empty instead of crashing`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val cipher = FakeSecretCipher()
        val repository = SettingsRepositoryImpl(dataStore, cipher)

        repository.setGithubToken("ghp_secret_token")
        cipher.failDecrypt = true

        assertEquals("", repository.githubToken.first())
    }
}
