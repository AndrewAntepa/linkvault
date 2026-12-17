package com.linkvault.data.repository

import com.linkvault.data.local.dao.TagDao
import com.linkvault.data.local.toDomain
import com.linkvault.domain.model.Tag
import com.linkvault.domain.repository.TagRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class TagRepositoryImpl @Inject constructor(
    private val tagDao: TagDao,
) : TagRepository {

    override fun observeTags(): Flow<List<Tag>> =
        tagDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun deleteTag(tagId: Long) {
        tagDao.deleteById(tagId)
    }
}
