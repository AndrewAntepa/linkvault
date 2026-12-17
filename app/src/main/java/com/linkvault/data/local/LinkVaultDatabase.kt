package com.linkvault.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 4,
    exportSchema = false,
)
abstract class LinkVaultDatabase : RoomDatabase() {

    abstract fun linkDao(): LinkDao

    abstract fun tagDao(): TagDao

    abstract fun collectionDao(): CollectionDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE links ADD COLUMN description TEXT")
                db.execSQL("ALTER TABLE links ADD COLUMN faviconUrl TEXT")
                db.execSQL("ALTER TABLE links ADD COLUMN repoOwner TEXT")
                db.execSQL("ALTER TABLE links ADD COLUMN repoName TEXT")
                db.execSQL("ALTER TABLE links ADD COLUMN stars INTEGER")
                db.execSQL("ALTER TABLE links ADD COLUMN language TEXT")
                db.execSQL("ALTER TABLE links ADD COLUMN topics TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE links ADD COLUMN pushedAt TEXT")
                db.execSQL("ALTER TABLE links ADD COLUMN latestRelease TEXT")
                db.execSQL("ALTER TABLE links ADD COLUMN readmeMarkdown TEXT")
                db.execSQL("ALTER TABLE links ADD COLUMN metadataUpdatedAt INTEGER")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE links ADD COLUMN hasUpdates INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE links ADD COLUMN summary TEXT")
            }
        }
    }
}
