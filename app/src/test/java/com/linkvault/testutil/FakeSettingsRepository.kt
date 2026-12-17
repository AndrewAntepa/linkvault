package com.linkvault.testutil

import com.linkvault.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSettingsRepository(
    initialToken: String = "",
    initialNotificationsEnabled: Boolean = true,
) : SettingsRepository {

    val token = MutableStateFlow(initialToken)
    val notificationsEnabledState = MutableStateFlow(initialNotificationsEnabled)

    override val githubToken: Flow<String> = token

    override val notificationsEnabled: Flow<Boolean> = notificationsEnabledState

    override suspend fun setGithubToken(token: String) {
        this.token.value = token.trim()
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        notificationsEnabledState.value = enabled
    }
}
