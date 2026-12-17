package com.linkvault.domain.backup

/** Result of exporting the local database to a JSON backup. */
data class BackupExport(
    val linkCount: Int,
    val json: String,
)

/** Counts of records restored by an import. */
data class BackupImportResult(
    val links: Int,
    val collections: Int,
    val tags: Int,
)

/**
 * Reads and writes backup content at an opaque location (for Android this is a
 * SAF document URI converted to a string).
 */
interface BackupFileStore {
    suspend fun write(location: String, content: String)
    suspend fun read(location: String): String
}
