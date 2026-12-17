package com.linkvault.data.local

import com.linkvault.data.local.entity.LinkEntity
import com.linkvault.data.local.entity.LinkWithTags
import com.linkvault.data.local.entity.TagEntity
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.model.ResourceType
import com.linkvault.domain.model.Tag
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val topicsJson = Json { ignoreUnknownKeys = true }
private val topicsSerializer = ListSerializer(String.serializer())

fun encodeTopics(topics: List<String>): String =
    if (topics.isEmpty()) "" else topicsJson.encodeToString(topicsSerializer, topics)

fun decodeTopics(raw: String): List<String> =
    if (raw.isBlank()) emptyList() else runCatching {
        topicsJson.decodeFromString(topicsSerializer, raw)
    }.getOrDefault(emptyList())

fun LinkItem.toEntity(): LinkEntity = LinkEntity(
    id = id,
    url = url,
    title = title,
    type = type.name,
    status = status.name,
    isFavorite = isFavorite,
    notes = notes,
    domain = domain,
    collectionId = collectionId,
    createdAt = createdAt,
    updatedAt = updatedAt,
    description = description,
    faviconUrl = faviconUrl,
    repoOwner = repoOwner,
    repoName = repoName,
    stars = stars,
    language = language,
    topics = encodeTopics(topics),
    pushedAt = pushedAt,
    latestRelease = latestRelease,
    readmeMarkdown = readmeMarkdown,
    summary = summary,
    metadataUpdatedAt = metadataUpdatedAt,
    hasUpdates = hasUpdates,
)

fun LinkWithTags.toDomain(): LinkItem = LinkItem(
    id = link.id,
    url = link.url,
    title = link.title,
    type = runCatching { ResourceType.valueOf(link.type) }.getOrDefault(ResourceType.OTHER),
    status = runCatching { ReadingStatus.valueOf(link.status) }.getOrDefault(ReadingStatus.UNREAD),
    isFavorite = link.isFavorite,
    notes = link.notes,
    domain = link.domain,
    collectionId = link.collectionId,
    tags = tags.sortedBy { it.name.lowercase() }.map { it.toDomain() },
    createdAt = link.createdAt,
    updatedAt = link.updatedAt,
    description = link.description,
    faviconUrl = link.faviconUrl,
    repoOwner = link.repoOwner,
    repoName = link.repoName,
    stars = link.stars,
    language = link.language,
    topics = decodeTopics(link.topics),
    pushedAt = link.pushedAt,
    latestRelease = link.latestRelease,
    readmeMarkdown = link.readmeMarkdown,
    summary = link.summary,
    metadataUpdatedAt = link.metadataUpdatedAt,
    hasUpdates = link.hasUpdates,
)

fun TagEntity.toDomain(): Tag = Tag(id = id, name = name)
