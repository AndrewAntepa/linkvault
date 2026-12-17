package com.linkvault.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkvault.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val token = settingsRepository.githubToken.first()
            val notificationsEnabled = settingsRepository.notificationsEnabled.first()
            _uiState.value = SettingsUiState(
                token = token,
                notificationsEnabled = notificationsEnabled,
                isLoading = false,
                saved = false,
            )
        }
    }

    fun onTokenChange(value: String) {
        _uiState.value = _uiState.value.copy(token = value, saved = false)
    }

    fun save() {
        val token = _uiState.value.token
        viewModelScope.launch {
            settingsRepository.setGithubToken(token)
            _uiState.value = _uiState.value.copy(token = token.trim(), saved = true)
        }
    }

    fun onNotificationsEnabledChange(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(notificationsEnabled = enabled)
        viewModelScope.launch {
            settingsRepository.setNotificationsEnabled(enabled)
        }
    }
}
