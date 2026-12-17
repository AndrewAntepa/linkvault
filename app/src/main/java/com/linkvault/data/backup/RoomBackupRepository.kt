package com.linkvault.data.backup

import androidx.room.withTransaction
import com.linkvault.data.local.LinkVaultDatabase
import com.linkvault.data.local.dao.CollectionDao
import com.linkvault.data.local.dao.LinkDao
import com.linkvault.data.local.dao.TagDao
import com.linkvault.data.local.entity.CollectionEntity
import com.linkvault.data.local.entity.LinkTagCrossRef
import com.linkvault.data.local.entity.TagEntity
import com.linkvault.domain.backup.BackupExport
import com.linkvault.domain.backup.BackupImportResult
import com.linkvault.domain.repository.BackupRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomBackupRepository @Inject constructor(
    private val database: LinkVaultDatabase,
    private val linkDao: LinkDao,
    private val tagDao: TagDao,
    private val collectionDao: CollectionDao,
) : BackupRepository {

    override suspend fun exportBackup(): BackupExport = database.withTransaction {
        val collections = collectionDao.getAll().map { BackupCollectionDto(id = it.id, name = it.name) }
        val tags = tagDao.getAll().map { it.name }
        val links = linkDao.getAll().map { BackupCodec.linkToDto(it) }
        val backup = BackupDto(
            version = BACKUP_VERSION,
            exportedAt = System.currentTimeMillis(),
            collections = collections,
            tags = tags,
            links = links,
        )
        BackupExport(
            linkCount = links.size,
            json = BackupCodec.encode(backup),
        )
    }

    override suspend fun importBackup(json: String): BackupImportResult {
        val backup = BackupCodec.decode(json)

        val collections = backup.collections
            .mapNotNull { dto ->
                val name = dto.name.trim()
                if (name.isEmpty()) null else dto.copy(name = name)
            }
            .distinctBy { it.name.lowercase() }
        val links = backup.links
            .filter { it.url.isNotBlank() }
            .distinctBy { it.id ?: it.url.trim() }

        return database.withTransaction {
            linkDao.deleteAllTagRefs()
            linkDao.deleteAll()
            tagDao.deleteAll()
            collectionDao.deleteAll()

            val collectionIds = mutableMapOf<Long, Long>()
            var collectionsImported = 0
            for (dto in collections) {
                val newId = collectionDao.insert(CollectionEntity(name = dto.name))
                if (newId != -1L) {
                    collectionsImported++
                    if (dto.id != null) collectionIds[dto.id] = newId
                }
            }

            val tagIds = mutableMapOf<String, Long>()

            backup.tags.forEach { ensureTagId(it, tagIds) }

            var linksImported = 0
            for (dto in links) {
                val newCollectionId = dto.collectionId?.let { collectionIds[it] }
                val entity = BackupCodec.linkToEntity(dto, newCollectionId)
                val linkId = linkDao.insert(entity)
                if (linkId == -1L) continue
                linksImported++
                val refTags = dto.tags.mapNotNull { ensureTagId(it, tagIds) }.distinct()
                if (refTags.isNotEmpty()) {
                    linkDao.insertTagRefs(refTags.map { LinkTagCrossRef(linkId, it) })
                }
            }

            BackupImportResult(
                links = linksImported,
                collections = collectionsImported,
                tags = tagIds.size,
            )
        }
    }

    private suspend fun ensureTagId(rawName: String, tagIds: MutableMap<String, Long>): Long? {
        val name = rawName.trim()
        if (name.isEmpty()) return null
        val key = name.lowercase()
        tagIds[key]?.let { return it }
        val inserted = tagDao.insert(TagEntity(name = name))
        val id = if (inserted != -1L) inserted else tagDao.findByName(name)?.id
        if (id != null) tagIds[key] = id
        return id
    }
}
