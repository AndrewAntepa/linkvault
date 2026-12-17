package com.linkvault.di

import com.linkvault.data.backup.AndroidBackupFileStore
import com.linkvault.data.backup.RoomBackupRepository
import com.linkvault.data.enrichment.WorkManagerLinkEnrichmentScheduler
import com.linkvault.data.parser.GitHubMetadataParserImpl
import com.linkvault.data.parser.JsoupHtmlMetadataParser
import com.linkvault.data.repository.CollectionRepositoryImpl
import com.linkvault.data.repository.LinkRepositoryImpl
import com.linkvault.data.repository.TagRepositoryImpl
import com.linkvault.data.settings.SettingsRepositoryImpl
import com.linkvault.data.summary.ReadmeSummarizerImpl
import com.linkvault.data.tracker.GitHubUpdateChecker
import com.linkvault.data.tracker.WorkManagerUpdateScheduler
import com.linkvault.domain.backup.BackupFileStore
import com.linkvault.domain.enrichment.LinkEnrichmentScheduler
import com.linkvault.domain.parser.GitHubMetadataParser
import com.linkvault.domain.parser.HtmlMetadataParser
import com.linkvault.domain.repository.BackupRepository
import com.linkvault.domain.repository.CollectionRepository
import com.linkvault.domain.repository.LinkRepository
import com.linkvault.domain.repository.SettingsRepository
import com.linkvault.domain.repository.TagRepository
import com.linkvault.domain.summary.ReadmeSummarizer
import com.linkvault.domain.tracker.LinkUpdateChecker
import com.linkvault.domain.tracker.UpdateCheckScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindLinkRepository(impl: LinkRepositoryImpl): LinkRepository

    @Binds
    @Singleton
    abstract fun bindTagRepository(impl: TagRepositoryImpl): TagRepository

    @Binds
    @Singleton
    abstract fun bindCollectionRepository(impl: CollectionRepositoryImpl): CollectionRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindHtmlMetadataParser(impl: JsoupHtmlMetadataParser): HtmlMetadataParser

    @Binds
    @Singleton
    abstract fun bindGitHubMetadataParser(impl: GitHubMetadataParserImpl): GitHubMetadataParser

    @Binds
    @Singleton
    abstract fun bindLinkEnrichmentScheduler(impl: WorkManagerLinkEnrichmentScheduler): LinkEnrichmentScheduler

    @Binds
    @Singleton
    abstract fun bindLinkUpdateChecker(impl: GitHubUpdateChecker): LinkUpdateChecker

    @Binds
    @Singleton
    abstract fun bindUpdateCheckScheduler(impl: WorkManagerUpdateScheduler): UpdateCheckScheduler

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: RoomBackupRepository): BackupRepository

    @Binds
    @Singleton
    abstract fun bindBackupFileStore(impl: AndroidBackupFileStore): BackupFileStore

    @Binds
    @Singleton
    abstract fun bindReadmeSummarizer(impl: ReadmeSummarizerImpl): ReadmeSummarizer
}
