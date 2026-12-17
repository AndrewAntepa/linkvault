package com.linkvault.di

import com.linkvault.data.enrichment.WorkManagerLinkEnrichmentScheduler
import com.linkvault.data.parser.GitHubMetadataParserImpl
import com.linkvault.data.parser.JsoupHtmlMetadataParser
import com.linkvault.data.repository.CollectionRepositoryImpl
import com.linkvault.data.repository.LinkRepositoryImpl
import com.linkvault.data.repository.TagRepositoryImpl
import com.linkvault.data.settings.SettingsRepositoryImpl
import com.linkvault.domain.enrichment.LinkEnrichmentScheduler
import com.linkvault.domain.parser.GitHubMetadataParser
import com.linkvault.domain.parser.HtmlMetadataParser
import com.linkvault.domain.repository.CollectionRepository
import com.linkvault.domain.repository.LinkRepository
import com.linkvault.domain.repository.SettingsRepository
import com.linkvault.domain.repository.TagRepository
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
}
