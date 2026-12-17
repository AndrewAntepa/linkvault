package com.linkvault.testutil

import com.linkvault.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSettingsRepository(initialToken: String = "") : SettingsRepository {

    val token = MutableStateFlow(initialToken)

    override val githubToken: Flow<String> = token

    override suspend fun setGithubToken(token: String) {
        this.token.value = token.trim()
    }
}
