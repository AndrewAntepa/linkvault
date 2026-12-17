package com.linkvault.data.repository

import androidx.room.withTransaction
import com.linkvault.data.local.LinkVaultDatabase
import com.linkvault.data.local.dao.LinkDao
import com.linkvault.data.local.dao.TagDao
import com.linkvault.data.local.entity.LinkTagCrossRef
import com.linkvault.data.local.entity.TagEntity
import com.linkvault.data.local.toDomain
import com.linkvault.data.local.toEntity
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.repository.LinkRepository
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
        val entity = link.toEntity().copy(
            createdAt = existing?.link?.createdAt ?: now,
            updatedAt = now,
        )

        val linkId = if (existing == null) {
            linkDao.insert(entity.copy(id = 0L))
        } else {
            linkDao.update(entity)
            entity.id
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

    private suspend fun ensureTag(name: String): Long {
        tagDao.findByName(name)?.let { return it.id }
        val insertedId = tagDao.insert(TagEntity(name = name))
        if (insertedId != -1L) return insertedId
        return tagDao.findByName(name)?.id ?: error("Unable to create tag '$name'")
    }
}
