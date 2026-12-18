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

        override fun encrypt(plaintext: String): String =
            PREFIX + Base64.getEncoder().encodeToString(plaintext.toByteArray(Charsets.UTF_8))

        override fun decrypt(ciphertext: String): String {
            check(!failDecrypt) { "Key invalidated" }
            require(ciphertext.startsWith(PREFIX)) { "Bad ciphertext" }
            val bytes = Base64.getDecoder().decode(ciphertext.removePrefix(PREFIX))
            return String(bytes, Charsets.UTF_8)
        }

        companion object {
            const val PREFIX = "v1:fake:"
        }
    }

    @Test
    fun `setGithubToken stores encrypted value and decrypts it on read`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val cipher = FakeSecretCipher()
        val repository = SettingsRepositoryImpl(dataStore, cipher)

        repository.setGithubToken("  ghp_secret_token  ")

        assertEquals("ghp_secret_token", repository.githubToken.first())
        val prefs = dataStore.data.first()
        val encrypted = prefs[stringPreferencesKey("github_token_encrypted")]
        assertNotNull(encrypted)
        assertFalse(encrypted.orEmpty().contains("ghp_secret_token"))
        assertNull(prefs[stringPreferencesKey("github_token")])
    }

    @Test
    fun `legacy plaintext token is migrated into encrypted storage`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val cipher = FakeSecretCipher()
        val repository = SettingsRepositoryImpl(dataStore, cipher)
        dataStore.edit { prefs ->
            prefs[stringPreferencesKey("github_token")] = "ghp_legacy_token"
        }

        assertEquals("ghp_legacy_token", repository.githubToken.first())

        val prefs = dataStore.data.first()
        assertNull(prefs[stringPreferencesKey("github_token")])
        val encrypted = prefs[stringPreferencesKey("github_token_encrypted")]
        assertNotNull(encrypted)
        assertEquals("ghp_legacy_token", cipher.decrypt(encrypted!!))
    }

    @Test
    fun `blank token removes the stored secret`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val repository = SettingsRepositoryImpl(dataStore, FakeSecretCipher())

        repository.setGithubToken("ghp_secret_token")
        repository.setGithubToken("   ")

        assertEquals("", repository.githubToken.first())
        assertNull(dataStore.data.first()[stringPreferencesKey("github_token_encrypted")])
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
