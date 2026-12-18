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
                if (!stored.isNullOrBlank()) {
                    decryptOrEmpty(stored)
                } else {
                    // A legacy plaintext token may still be present if encryption
                    // failed. Keep it usable without writing anything new in plaintext.
                    preferences[LEGACY_GITHUB_TOKEN_KEY]?.trim().orEmpty()
                }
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
     *
     * The plaintext entry is only removed after the encrypted value has been
     * written (or when it was empty). If encryption fails, the legacy token is
     * left untouched so the user's token is never lost.
     */
    private suspend fun migrateLegacyPlaintextToken() {
        val preferences = dataStore.data.first()
        val legacy = preferences[LEGACY_GITHUB_TOKEN_KEY] ?: return
        val normalized = legacy.trim()

        if (normalized.isEmpty()) {
            dataStore.edit { current -> current.remove(LEGACY_GITHUB_TOKEN_KEY) }
            return
        }

        val existingEncrypted = preferences[ENCRYPTED_GITHUB_TOKEN_KEY]
        if (!existingEncrypted.isNullOrBlank()) {
            val existingToken = runCatching { secretCipher.decrypt(existingEncrypted) }.getOrNull()
            if (!existingToken.isNullOrBlank()) {
                // Already migrated: never re-encrypt the token, just drop the
                // stale plaintext copy.
                dataStore.edit { current -> current.remove(LEGACY_GITHUB_TOKEN_KEY) }
                return
            }
            // The existing ciphertext is unusable; fall through and try to
            // migrate the legacy plaintext token instead of losing it.
        }

        val encrypted = runCatching { secretCipher.encrypt(normalized) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: return

        // First persist the encrypted value. If this fails, the legacy token is
        // left untouched and migration can be retried on the next read.
        val encryptedSaved = runCatching {
            dataStore.edit { current ->
                // Another collector may have migrated while we were encrypting.
                // Never overwrite a valid encrypted value or re-encrypt the token.
                val stored = current[ENCRYPTED_GITHUB_TOKEN_KEY]
                if (stored.isNullOrBlank() ||
                    runCatching { secretCipher.decrypt(stored) }.getOrNull().isNullOrBlank()
                ) {
                    current[ENCRYPTED_GITHUB_TOKEN_KEY] = encrypted
                }
            }
        }.isSuccess
        if (!encryptedSaved) return

        // Only now remove the plaintext token. If this edit fails, the
        // encrypted token is already stored and the next read will finish
        // cleaning up the stale plaintext entry.
        runCatching {
            dataStore.edit { current -> current.remove(LEGACY_GITHUB_TOKEN_KEY) }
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
