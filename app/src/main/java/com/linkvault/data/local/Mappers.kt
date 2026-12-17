package com.linkvault.data.local

import com.linkvault.data.local.entity.LinkEntity
import com.linkvault.data.local.entity.LinkWithTags
import com.linkvault.data.local.entity.TagEntity
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.model.ResourceType
import com.linkvault.domain.model.Tag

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
)

fun TagEntity.toDomain(): Tag = Tag(id = id, name = name)
