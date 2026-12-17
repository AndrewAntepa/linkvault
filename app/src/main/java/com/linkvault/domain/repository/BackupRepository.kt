package com.linkvault.domain.repository

import com.linkvault.domain.backup.BackupExport
import com.linkvault.domain.backup.BackupImportResult

/**
 * Full backup of links, tags and collections as a versioned JSON document.
 * Importing replaces all existing data.
 */
interface BackupRepository {
    suspend fun exportBackup(): BackupExport
    suspend fun importBackup(json: String): BackupImportResult
}
