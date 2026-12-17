package com.linkvault.di

import com.linkvault.data.remote.GitHubApi
import com.linkvault.data.remote.GitHubApiClient
import com.linkvault.data.summary.MyMemoryTextTranslator
import com.linkvault.domain.repository.SettingsRepository
import com.linkvault.domain.summary.TextTranslator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Provides
    @Singleton
    fun provideGitHubApi(
        httpClient: OkHttpClient,
        settingsRepository: SettingsRepository,
    ): GitHubApi = GitHubApiClient(httpClient, settingsRepository)

    @Provides
    @Singleton
    fun provideTextTranslator(httpClient: OkHttpClient): TextTranslator =
        MyMemoryTextTranslator(httpClient)
}
