package com.linkvault.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.linkvault.data.local.dao.CollectionDao
import com.linkvault.data.local.dao.LinkDao
import com.linkvault.data.local.dao.TagDao
import com.linkvault.data.local.entity.CollectionEntity
import com.linkvault.data.local.entity.LinkEntity
import com.linkvault.data.local.entity.LinkTagCrossRef
import com.linkvault.data.local.entity.TagEntity

@Database(
    entities = [
        LinkEntity::class,
        TagEntity::class,
        LinkTagCrossRef::class,
        CollectionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class LinkVaultDatabase : RoomDatabase() {

    abstract fun linkDao(): LinkDao

    abstract fun tagDao(): TagDao

    abstract fun collectionDao(): CollectionDao
}
