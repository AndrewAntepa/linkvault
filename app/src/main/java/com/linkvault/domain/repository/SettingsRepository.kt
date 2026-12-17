package com.linkvault.domain.repository

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    val githubToken: Flow<String>

    val notificationsEnabled: Flow<Boolean>

    suspend fun setGithubToken(token: String)

    suspend fun setNotificationsEnabled(enabled: Boolean)
}
