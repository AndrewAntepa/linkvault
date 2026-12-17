package com.linkvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.linkvault.data.local.entity.LinkEntity
import com.linkvault.data.local.entity.LinkTagCrossRef
import com.linkvault.data.local.entity.LinkWithTags
import kotlinx.coroutines.flow.Flow

@Dao
interface LinkDao {

    @Transaction
    @Query("SELECT * FROM links ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<LinkWithTags>>

    @Transaction
    @Query("SELECT * FROM links WHERE id = :id")
    fun observeById(id: Long): Flow<LinkWithTags?>

    @Transaction
    @Query("SELECT * FROM links WHERE id = :id")
    suspend fun getById(id: Long): LinkWithTags?

    @Transaction
    @Query("SELECT * FROM links ORDER BY id ASC")
    suspend fun getAll(): List<LinkWithTags>

    @Query("DELETE FROM links")
    suspend fun deleteAll()

    @Query("DELETE FROM link_tags")
    suspend fun deleteAllTagRefs()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(link: LinkEntity): Long

    @Update
    suspend fun update(link: LinkEntity)

    @Query("DELETE FROM links WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE links SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE links SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setStatus(id: Long, status: String, updatedAt: Long)

    @Query("UPDATE links SET notes = :notes, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setNotes(id: Long, notes: String, updatedAt: Long)

    @Query("UPDATE links SET hasUpdates = :hasUpdates WHERE id = :id")
    suspend fun setHasUpdates(id: Long, hasUpdates: Boolean)

    @Query("DELETE FROM link_tags WHERE linkId = :linkId")
    suspend fun clearTags(linkId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTagRefs(refs: List<LinkTagCrossRef>)

    @Query(
        """
        UPDATE links SET
            title = :title,
            description = :description,
            faviconUrl = :faviconUrl,
            repoOwner = :repoOwner,
            repoName = :repoName,
            stars = :stars,
            language = :language,
            topics = :topics,
            pushedAt = :pushedAt,
            latestRelease = :latestRelease,
            readmeMarkdown = :readmeMarkdown,
            summary = :summary,
            metadataUpdatedAt = :metadataUpdatedAt,
            updatedAt = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun applyMetadata(
        id: Long,
        title: String,
        description: String?,
        faviconUrl: String?,
        repoOwner: String?,
        repoName: String?,
        stars: Int?,
        language: String?,
        topics: String,
        pushedAt: String?,
        latestRelease: String?,
        readmeMarkdown: String?,
        summary: String?,
        metadataUpdatedAt: Long,
        updatedAt: Long,
    )
}
