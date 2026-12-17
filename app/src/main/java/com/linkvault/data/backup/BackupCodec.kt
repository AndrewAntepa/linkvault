package com.linkvault.data.backup

import com.linkvault.data.local.decodeTopics
import com.linkvault.data.local.encodeTopics
import com.linkvault.data.local.entity.LinkEntity
import com.linkvault.data.local.entity.LinkWithTags
import kotlinx.serialization.json.Json

/** Mapping and JSON (de)serialization between Room rows and backup DTOs. */
internal object BackupCodec {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(backup: BackupDto): String = json.encodeToString(BackupDto.serializer(), backup)

    fun decode(raw: String): BackupDto {
        val backup = try {
            json.decodeFromString(BackupDto.serializer(), raw)
        } catch (e: Exception) {
            throw IllegalArgumentException("Backup file is not valid JSON", e)
        }
        require(backup.version in 1..BACKUP_VERSION) {
            "Unsupported backup version: ${backup.version}"
        }
        return backup
    }

    fun linkToDto(row: LinkWithTags): BackupLinkDto = BackupLinkDto(
        id = row.link.id,
        url = row.link.url,
        title = row.link.title,
        type = row.link.type,
        status = row.link.status,
        isFavorite = row.link.isFavorite,
        notes = row.link.notes,
        domain = row.link.domain,
        collectionId = row.link.collectionId,
        tags = row.tags.map { it.name },
        createdAt = row.link.createdAt,
        updatedAt = row.link.updatedAt,
        description = row.link.description,
        faviconUrl = row.link.faviconUrl,
        repoOwner = row.link.repoOwner,
        repoName = row.link.repoName,
        stars = row.link.stars,
        language = row.link.language,
        topics = decodeTopics(row.link.topics),
        pushedAt = row.link.pushedAt,
        latestRelease = row.link.latestRelease,
        readmeMarkdown = row.link.readmeMarkdown,
        summary = row.link.summary,
        metadataUpdatedAt = row.link.metadataUpdatedAt,
        hasUpdates = row.link.hasUpdates,
    )

    fun linkToEntity(dto: BackupLinkDto, collectionId: Long?): LinkEntity = LinkEntity(
        id = 0L,
        url = dto.url.trim(),
        title = dto.title,
        type = dto.type,
        status = dto.status,
        isFavorite = dto.isFavorite,
        notes = dto.notes,
        domain = dto.domain,
        collectionId = collectionId,
        createdAt = dto.createdAt,
        updatedAt = dto.updatedAt,
        description = dto.description,
        faviconUrl = dto.faviconUrl,
        repoOwner = dto.repoOwner,
        repoName = dto.repoName,
        stars = dto.stars,
        language = dto.language,
        topics = encodeTopics(dto.topics),
        pushedAt = dto.pushedAt,
        latestRelease = dto.latestRelease,
        readmeMarkdown = dto.readmeMarkdown,
        summary = dto.summary,
        metadataUpdatedAt = dto.metadataUpdatedAt,
        hasUpdates = dto.hasUpdates,
    )
}
