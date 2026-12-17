package com.linkvault.domain.repository

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    val githubToken: Flow<String>

    suspend fun setGithubToken(token: String)
}
