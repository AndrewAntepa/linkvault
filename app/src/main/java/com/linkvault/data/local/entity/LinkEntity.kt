package com.linkvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "links",
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("collectionId")],
)
data class LinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val url: String,
    val title: String,
    val type: String,
    val status: String,
    val isFavorite: Boolean,
    val notes: String,
    val domain: String,
    val collectionId: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val description: String? = null,
    val faviconUrl: String? = null,
    val repoOwner: String? = null,
    val repoName: String? = null,
    val stars: Int? = null,
    val language: String? = null,
    @ColumnInfo(defaultValue = "") val topics: String = "",
    val pushedAt: String? = null,
    val latestRelease: String? = null,
    val readmeMarkdown: String? = null,
    val summary: String? = null,
    val metadataUpdatedAt: Long? = null,
    @ColumnInfo(defaultValue = "0") val hasUpdates: Boolean = false,
)
