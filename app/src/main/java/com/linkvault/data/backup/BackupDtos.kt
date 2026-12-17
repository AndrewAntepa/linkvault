package com.linkvault.data.backup

import kotlinx.serialization.Serializable

internal const val BACKUP_VERSION = 1

@Serializable
internal data class BackupDto(
    val version: Int = BACKUP_VERSION,
    val exportedAt: Long = 0L,
    val collections: List<BackupCollectionDto> = emptyList(),
    val tags: List<String> = emptyList(),
    val links: List<BackupLinkDto> = emptyList(),
)

@Serializable
internal data class BackupCollectionDto(
    val id: Long? = null,
    val name: String = "",
)

@Serializable
internal data class BackupLinkDto(
    val id: Long? = null,
    val url: String = "",
    val title: String = "",
    val type: String = "OTHER",
    val status: String = "UNREAD",
    val isFavorite: Boolean = false,
    val notes: String = "",
    val domain: String = "",
    val collectionId: Long? = null,
    val tags: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val description: String? = null,
    val faviconUrl: String? = null,
    val repoOwner: String? = null,
    val repoName: String? = null,
    val stars: Int? = null,
    val language: String? = null,
    val topics: List<String> = emptyList(),
    val pushedAt: String? = null,
    val latestRelease: String? = null,
    val readmeMarkdown: String? = null,
    val summary: String? = null,
    val metadataUpdatedAt: Long? = null,
    val hasUpdates: Boolean = false,
)
