package com.linkvault.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linkvault.domain.backup.BackupFileStore
import com.linkvault.domain.repository.BackupRepository
import com.linkvault.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val backupRepository: BackupRepository,
    private val backupFileStore: BackupFileStore,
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

    fun exportBackup(location: String) {
        if (_uiState.value.isBackupBusy) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBackupBusy = true, backupMessage = null)
            val message = try {
                val export = backupRepository.exportBackup()
                backupFileStore.write(location, export.json)
                BackupMessage.Exported(export.linkCount)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                BackupMessage.ExportFailed
            }
            _uiState.value = _uiState.value.copy(isBackupBusy = false, backupMessage = message)
        }
    }

    fun importBackup(location: String) {
        if (_uiState.value.isBackupBusy) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBackupBusy = true, backupMessage = null)
            val message = try {
                val json = backupFileStore.read(location)
                val result = backupRepository.importBackup(json)
                BackupMessage.Imported(
                    links = result.links,
                    collections = result.collections,
                    tags = result.tags,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                BackupMessage.ImportFailed
            }
            _uiState.value = _uiState.value.copy(isBackupBusy = false, backupMessage = message)
        }
    }
}
