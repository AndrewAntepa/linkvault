package com.linkvault.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.linkvault.data.security.SecretCipher
import com.linkvault.domain.repository.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val secretCipher: SecretCipher,
) : SettingsRepository {

    override val githubToken: Flow<String> = flow {
        migrateLegacyPlaintextToken()
        emitAll(
            dataStore.data.map { preferences ->
                val stored = preferences[ENCRYPTED_GITHUB_TOKEN_KEY]
                if (stored.isNullOrBlank()) "" else decryptOrEmpty(stored)
            },
        )
    }

    override val notificationsEnabled: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[NOTIFICATIONS_ENABLED_KEY] ?: true
    }

    override suspend fun setGithubToken(token: String) {
        val normalized = token.trim()
        val encrypted = if (normalized.isEmpty()) null else secretCipher.encrypt(normalized)
        dataStore.edit { preferences ->
            preferences.remove(LEGACY_GITHUB_TOKEN_KEY)
            if (encrypted == null) {
                preferences.remove(ENCRYPTED_GITHUB_TOKEN_KEY)
            } else {
                preferences[ENCRYPTED_GITHUB_TOKEN_KEY] = encrypted
            }
        }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[NOTIFICATIONS_ENABLED_KEY] = enabled
        }
    }

    /**
     * Older builds stored the token as plain text. Re-encrypt it with the
     * Keystore-backed cipher on first access and delete the plaintext entry.
     */
    private suspend fun migrateLegacyPlaintextToken() {
        val legacy = dataStore.data.first()[LEGACY_GITHUB_TOKEN_KEY] ?: return
        val encrypted = legacy.takeIf { it.isNotBlank() }
            ?.let { value -> runCatching { secretCipher.encrypt(value.trim()) }.getOrNull() }
        dataStore.edit { preferences ->
            if (!encrypted.isNullOrBlank()) {
                preferences[ENCRYPTED_GITHUB_TOKEN_KEY] = encrypted
            }
            preferences.remove(LEGACY_GITHUB_TOKEN_KEY)
        }
    }

    private fun decryptOrEmpty(ciphertext: String): String =
        runCatching { secretCipher.decrypt(ciphertext) }.getOrDefault("")

    private companion object {
        val ENCRYPTED_GITHUB_TOKEN_KEY = stringPreferencesKey("github_token_encrypted")
        val LEGACY_GITHUB_TOKEN_KEY = stringPreferencesKey("github_token")
        val NOTIFICATIONS_ENABLED_KEY = booleanPreferencesKey("notifications_enabled")
    }
}
