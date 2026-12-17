package com.linkvault.ui.home

import com.linkvault.domain.model.LinkCollection
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.repository.CollectionRepository
import com.linkvault.domain.repository.LinkRepository
import com.linkvault.domain.repository.TagRepository
import com.linkvault.domain.model.Tag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeLinkRepository : LinkRepository {
    val links = MutableStateFlow<List<LinkItem>>(emptyList())
    private var nextId = 1L

    override fun observeLinks(): Flow<List<LinkItem>> = links

    override fun observeLink(linkId: Long): Flow<LinkItem?> =
        links.map { list -> list.firstOrNull { it.id == linkId } }

    override suspend fun getLink(linkId: Long): LinkItem? =
        links.value.firstOrNull { it.id == linkId }

    override suspend fun saveLink(link: LinkItem): Long {
        val id = if (link.id == 0L) nextId++ else link.id
        val saved = link.copy(id = id)
        links.value = links.value.filterNot { it.id == id } + saved
        return id
    }

    override suspend fun deleteLink(linkId: Long) {
        links.value = links.value.filterNot { it.id == linkId }
    }

    override suspend fun setFavorite(linkId: Long, favorite: Boolean) {
        links.value = links.value.map { if (it.id == linkId) it.copy(isFavorite = favorite) else it }
    }

    override suspend fun setStatus(linkId: Long, status: ReadingStatus) {
        links.value = links.value.map { if (it.id == linkId) it.copy(status = status) else it }
    }

    override suspend fun setNotes(linkId: Long, notes: String) {
        links.value = links.value.map { if (it.id == linkId) it.copy(notes = notes) else it }
    }

    override suspend fun applyMetadata(linkId: Long, metadata: com.linkvault.domain.model.LinkMetadata) {
        links.value = links.value.map { link ->
            if (link.id != linkId) {
                link
            } else {
                link.copy(
                    title = metadata.title?.takeIf { it.isNotBlank() } ?: link.title,
                    description = metadata.description ?: link.description,
                    faviconUrl = metadata.faviconUrl ?: link.faviconUrl,
                    repoOwner = metadata.repoOwner ?: link.repoOwner,
                    repoName = metadata.repoName ?: link.repoName,
                    stars = metadata.stars ?: link.stars,
                    language = metadata.language ?: link.language,
                    topics = metadata.topics.ifEmpty { link.topics },
                    pushedAt = metadata.pushedAt ?: link.pushedAt,
                    latestRelease = metadata.latestRelease ?: link.latestRelease,
                    readmeMarkdown = metadata.readmeMarkdown ?: link.readmeMarkdown,
                    summary = metadata.summary ?: link.summary,
                )
            }
        }
    }

    override suspend fun setHasUpdates(linkId: Long, hasUpdates: Boolean) {
        links.value = links.value.map {
            if (it.id == linkId) it.copy(hasUpdates = hasUpdates) else it
        }
    }
}

class FakeLinkEnrichmentScheduler : com.linkvault.domain.enrichment.LinkEnrichmentScheduler {
    val scheduled = mutableListOf<Long>()

    override fun schedule(linkId: Long) {
        scheduled += linkId
    }
}

class FakeLinkUpdateChecker(
    private val result: com.linkvault.domain.tracker.UpdateCheckResult =
        com.linkvault.domain.tracker.UpdateCheckResult(),
) : com.linkvault.domain.tracker.LinkUpdateChecker {
    var calls = 0

    override suspend fun checkForUpdates(): com.linkvault.domain.tracker.UpdateCheckResult {
        calls++
        return result
    }
}

class FakeTagRepository : TagRepository {
    val tags = MutableStateFlow<List<Tag>>(emptyList())

    override fun observeTags(): Flow<List<Tag>> = tags

    override suspend fun deleteTag(tagId: Long) {
        tags.value = tags.value.filterNot { it.id == tagId }
    }
}

class FakeCollectionRepository : CollectionRepository {
    val collections = MutableStateFlow<List<LinkCollection>>(emptyList())
    private var nextId = 1L

    override fun observeCollections(): Flow<List<LinkCollection>> = collections

    override suspend fun createCollection(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || collections.value.any { it.name.equals(trimmed, ignoreCase = true) }) {
            return -1L
        }
        val created = LinkCollection(id = nextId++, name = trimmed)
        collections.value = collections.value + created
        return created.id
    }

    override suspend fun deleteCollection(collectionId: Long) {
        collections.value = collections.value.filterNot { it.id == collectionId }
    }
}
