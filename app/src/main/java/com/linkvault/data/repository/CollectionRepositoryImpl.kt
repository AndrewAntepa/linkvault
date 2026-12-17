package com.linkvault.data.repository

import com.linkvault.data.local.dao.CollectionDao
import com.linkvault.data.local.entity.CollectionEntity
import com.linkvault.domain.model.LinkCollection
import com.linkvault.domain.repository.CollectionRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class CollectionRepositoryImpl @Inject constructor(
    private val collectionDao: CollectionDao,
) : CollectionRepository {

    override fun observeCollections(): Flow<List<LinkCollection>> =
        collectionDao.observeAll().map { rows -> rows.map { LinkCollection(it.id, it.name) } }

    override suspend fun createCollection(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1L
        return collectionDao.insert(CollectionEntity(name = trimmed))
    }

    override suspend fun deleteCollection(collectionId: Long) {
        collectionDao.deleteById(collectionId)
    }
}
