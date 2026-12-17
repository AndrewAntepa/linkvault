package com.linkvault.data.repository

import androidx.room.withTransaction
import com.linkvault.data.local.LinkVaultDatabase
import com.linkvault.data.local.dao.LinkDao
import com.linkvault.data.local.dao.TagDao
import com.linkvault.data.local.decodeTopics
import com.linkvault.data.local.encodeTopics
import com.linkvault.data.local.entity.LinkTagCrossRef
import com.linkvault.data.local.entity.TagEntity
import com.linkvault.data.local.toDomain
import com.linkvault.data.local.toEntity
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.LinkMetadata
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.repository.LinkRepository
import com.linkvault.domain.util.UrlDisplay
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class LinkRepositoryImpl @Inject constructor(
    private val database: LinkVaultDatabase,
    private val linkDao: LinkDao,
    private val tagDao: TagDao,
) : LinkRepository {

    override fun observeLinks(): Flow<List<LinkItem>> =
        linkDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeLink(linkId: Long): Flow<LinkItem?> =
        linkDao.observeById(linkId).map { it?.toDomain() }

    override suspend fun getLink(linkId: Long): LinkItem? =
        linkDao.getById(linkId)?.toDomain()

    override suspend fun saveLink(link: LinkItem): Long = database.withTransaction {
        val now = System.currentTimeMillis()
        val existing = if (link.id != 0L) linkDao.getById(link.id) else null
        val entity = link.toEntity()

        val linkId = if (existing == null) {
            linkDao.insert(entity.copy(id = 0L, createdAt = now, updatedAt = now))
        } else {
            val old = existing.link
            val urlChanged = old.url != entity.url
            linkDao.update(
                old.copy(
                    url = entity.url,
                    title = entity.title,
                    type = entity.type,
                    status = entity.status,
                    isFavorite = entity.isFavorite,
                    notes = entity.notes,
                    domain = entity.domain,
                    collectionId = entity.collectionId,
                    updatedAt = now,
                    description = if (urlChanged) null else old.description,
                    faviconUrl = if (urlChanged) null else old.faviconUrl,
                    repoOwner = if (urlChanged) null else old.repoOwner,
                    repoName = if (urlChanged) null else old.repoName,
                    stars = if (urlChanged) null else old.stars,
                    language = if (urlChanged) null else old.language,
                    topics = if (urlChanged) "" else old.topics,
                    pushedAt = if (urlChanged) null else old.pushedAt,
                    latestRelease = if (urlChanged) null else old.latestRelease,
                    readmeMarkdown = if (urlChanged) null else old.readmeMarkdown,
                    summary = if (urlChanged) null else old.summary,
                    metadataUpdatedAt = if (urlChanged) null else old.metadataUpdatedAt,
                    hasUpdates = if (urlChanged) false else old.hasUpdates,
                ),
            )
            old.id
        }

        linkDao.clearTags(linkId)
        val tagNames = link.tags
            .map { it.name.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        if (tagNames.isNotEmpty()) {
            val tagIds = tagNames.map { ensureTag(it) }
            linkDao.insertTagRefs(tagIds.map { tagId -> LinkTagCrossRef(linkId, tagId) })
        }
        linkId
    }

    override suspend fun deleteLink(linkId: Long) {
        linkDao.deleteById(linkId)
    }

    override suspend fun setFavorite(linkId: Long, favorite: Boolean) {
        linkDao.setFavorite(linkId, favorite, System.currentTimeMillis())
    }

    override suspend fun setStatus(linkId: Long, status: ReadingStatus) {
        linkDao.setStatus(linkId, status.name, System.currentTimeMillis())
    }

    override suspend fun setNotes(linkId: Long, notes: String) {
        linkDao.setNotes(linkId, notes, System.currentTimeMillis())
    }

    override suspend fun setHasUpdates(linkId: Long, hasUpdates: Boolean) {
        linkDao.setHasUpdates(linkId, hasUpdates)
    }

    override suspend fun applyMetadata(linkId: Long, metadata: LinkMetadata) {
        val current = linkDao.getById(linkId)?.link ?: return
        val defaultTitle = UrlDisplay.defaultTitle(current.url)
        val title = when {
            metadata.title.isNullOrBlank() -> current.title
            current.title.isBlank() || current.title == defaultTitle -> metadata.title.trim()
            else -> current.title
        }
        val topics = if (metadata.topics.isNotEmpty()) {
            metadata.topics
        } else {
            decodeTopics(current.topics)
        }
        val now = System.currentTimeMillis()

        linkDao.applyMetadata(
            id = linkId,
            title = title,
            description = metadata.description ?: current.description,
            faviconUrl = metadata.faviconUrl ?: current.faviconUrl,
            repoOwner = metadata.repoOwner ?: current.repoOwner,
            repoName = metadata.repoName ?: current.repoName,
            stars = metadata.stars ?: current.stars,
            language = metadata.language ?: current.language,
            topics = encodeTopics(topics),
            pushedAt = metadata.pushedAt ?: current.pushedAt,
            latestRelease = metadata.latestRelease ?: current.latestRelease,
            readmeMarkdown = metadata.readmeMarkdown ?: current.readmeMarkdown,
            summary = metadata.summary ?: current.summary,
            metadataUpdatedAt = now,
            updatedAt = now,
        )
    }

    private suspend fun ensureTag(name: String): Long {
        tagDao.findByName(name)?.let { return it.id }
        val insertedId = tagDao.insert(TagEntity(name = name))
        if (insertedId != -1L) return insertedId
        return tagDao.findByName(name)?.id ?: error("Unable to create tag '$name'")
    }
}
