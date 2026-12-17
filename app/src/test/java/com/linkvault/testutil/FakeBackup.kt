package com.linkvault.testutil

import com.linkvault.domain.backup.BackupExport
import com.linkvault.domain.backup.BackupFileStore
import com.linkvault.domain.backup.BackupImportResult
import com.linkvault.domain.repository.BackupRepository
import java.io.IOException

class FakeBackupRepository(
    var onExport: () -> BackupExport = { BackupExport(linkCount = 0, json = "{}") },
    var onImport: (String) -> BackupImportResult = { BackupImportResult(links = 0, collections = 0, tags = 0) },
) : BackupRepository {
    var lastImportedJson: String? = null

    override suspend fun exportBackup(): BackupExport = onExport()

    override suspend fun importBackup(json: String): BackupImportResult {
        lastImportedJson = json
        return onImport(json)
    }
}

class FakeBackupFileStore : BackupFileStore {
    val files = mutableMapOf<String, String>()
    var failWrite = false
    var failRead = false

    override suspend fun write(location: String, content: String) {
        if (failWrite) throw IOException("write failed")
        files[location] = content
    }

    override suspend fun read(location: String): String {
        if (failRead) throw IOException("read failed")
        return files[location] ?: throw IOException("file not found: $location")
    }
}
