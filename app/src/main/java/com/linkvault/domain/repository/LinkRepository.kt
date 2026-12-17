package com.linkvault.domain.repository

import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.LinkMetadata
import com.linkvault.domain.model.ReadingStatus
import kotlinx.coroutines.flow.Flow

interface LinkRepository {

    fun observeLinks(): Flow<List<LinkItem>>

    fun observeLink(linkId: Long): Flow<LinkItem?>

    suspend fun getLink(linkId: Long): LinkItem?

    /**
     * Inserts a new link ([LinkItem.id] == 0) or updates an existing one.
     * Tags are matched/created by name; the link's tag set is replaced with [LinkItem.tags].
     * Metadata fetched earlier is preserved unless the URL changes.
     *
     * @return the id of the saved link.
     */
    suspend fun saveLink(link: LinkItem): Long

    suspend fun deleteLink(linkId: Long)

    suspend fun setFavorite(linkId: Long, favorite: Boolean)

    suspend fun setStatus(linkId: Long, status: ReadingStatus)

    suspend fun setNotes(linkId: Long, notes: String)

    /** Merges fetched metadata into an existing link without overwriting user edits. */
    suspend fun applyMetadata(linkId: Long, metadata: LinkMetadata)

    /** Marks whether a tracked repository has unseen updates (release or push). */
    suspend fun setHasUpdates(linkId: Long, hasUpdates: Boolean)
}
