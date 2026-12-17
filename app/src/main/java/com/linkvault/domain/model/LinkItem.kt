package com.linkvault.domain.model

data class LinkItem(
    val id: Long = 0L,
    val url: String,
    val title: String,
    val type: ResourceType = ResourceType.OTHER,
    val status: ReadingStatus = ReadingStatus.UNREAD,
    val isFavorite: Boolean = false,
    val notes: String = "",
    val domain: String = "",
    val collectionId: Long? = null,
    val tags: List<Tag> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)
