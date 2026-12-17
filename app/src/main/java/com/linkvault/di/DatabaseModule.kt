package com.linkvault.di

import android.content.Context
import androidx.room.Room
import com.linkvault.data.local.LinkVaultDatabase
import com.linkvault.data.local.dao.CollectionDao
import com.linkvault.data.local.dao.LinkDao
import com.linkvault.data.local.dao.TagDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): LinkVaultDatabase =
        Room.databaseBuilder(context, LinkVaultDatabase::class.java, "linkvault.db")
            .addMigrations(
                LinkVaultDatabase.MIGRATION_1_2,
                LinkVaultDatabase.MIGRATION_2_3,
                LinkVaultDatabase.MIGRATION_3_4,
            )
            .build()

    @Provides
    fun provideLinkDao(database: LinkVaultDatabase): LinkDao = database.linkDao()

    @Provides
    fun provideTagDao(database: LinkVaultDatabase): TagDao = database.tagDao()

    @Provides
    fun provideCollectionDao(database: LinkVaultDatabase): CollectionDao = database.collectionDao()
}
