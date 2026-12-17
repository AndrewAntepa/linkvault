package com.linkvault.ui.settings

data class SettingsUiState(
    val token: String = "",
    val notificationsEnabled: Boolean = true,
    val isLoading: Boolean = true,
    val saved: Boolean = false,
    val isBackupBusy: Boolean = false,
    val backupMessage: BackupMessage? = null,
)
