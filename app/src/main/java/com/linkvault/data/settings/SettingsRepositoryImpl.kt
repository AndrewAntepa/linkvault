package com.linkvault.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.linkvault.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
) : SettingsRepository {

    private val dataStore = context.settingsDataStore

    override val githubToken: Flow<String> = dataStore.data.map { preferences ->
        preferences[GITHUB_TOKEN_KEY].orEmpty()
    }

    override suspend fun setGithubToken(token: String) {
        dataStore.edit { preferences ->
            preferences[GITHUB_TOKEN_KEY] = token.trim()
        }
    }

    private companion object {
        val GITHUB_TOKEN_KEY = stringPreferencesKey("github_token")
    }
}
