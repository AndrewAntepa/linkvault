package com.linkvault.domain.repository

import com.linkvault.domain.model.Tag
import kotlinx.coroutines.flow.Flow

interface TagRepository {

    fun observeTags(): Flow<List<Tag>>

    suspend fun deleteTag(tagId: Long)
}
