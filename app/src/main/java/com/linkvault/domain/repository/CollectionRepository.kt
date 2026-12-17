package com.linkvault.domain.repository

import com.linkvault.domain.model.LinkCollection
import kotlinx.coroutines.flow.Flow

interface CollectionRepository {

    fun observeCollections(): Flow<List<LinkCollection>>

    /**
     * Creates a collection with the given (trimmed) name.
     *
     * @return id of the created collection, or `-1` if the name is blank or already taken.
     */
    suspend fun createCollection(name: String): Long

    suspend fun deleteCollection(collectionId: Long)
}
