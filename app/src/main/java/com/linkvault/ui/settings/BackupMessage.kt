package com.linkvault.ui.settings

sealed interface BackupMessage {
    data class Exported(val linkCount: Int) : BackupMessage
    data class Imported(val links: Int, val collections: Int, val tags: Int) : BackupMessage
    data object ExportFailed : BackupMessage
    data object ImportFailed : BackupMessage
}
