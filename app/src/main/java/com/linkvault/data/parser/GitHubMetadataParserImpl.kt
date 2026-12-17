package com.linkvault.data.parser

import com.linkvault.data.remote.GitHubApi
import com.linkvault.domain.model.LinkMetadata
import com.linkvault.domain.parser.GitHubMetadataParser
import com.linkvault.domain.summary.ReadmeSummarizer
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

@Singleton
class GitHubMetadataParserImpl @Inject constructor(
    private val api: GitHubApi,
    private val readmeSummarizer: ReadmeSummarizer,
) : GitHubMetadataParser {

    override suspend fun parse(owner: String, repo: String): LinkMetadata {
        val repository = api.getRepository(owner, repo)
        val latestRelease = tolerateFailure { api.getLatestReleaseTag(owner, repo) }
        val readme = tolerateFailure { api.getReadme(owner, repo) }
        val description = repository.description?.trim()?.takeIf { it.isNotEmpty() }
        val summary = if (!readme.isNullOrBlank()) {
            tolerateFailure { readmeSummarizer.summarize(readme, description) }
        } else {
            null
        }

        return LinkMetadata(
            title = repository.fullName?.takeIf { it.isNotBlank() } ?: "$owner/$repo",
            description = description,
            domain = "github.com",
            repoOwner = repository.owner?.takeIf { it.isNotBlank() } ?: owner,
            repoName = repository.name?.takeIf { it.isNotBlank() } ?: repo,
            stars = repository.stars,
            language = repository.language?.trim()?.takeIf { it.isNotEmpty() },
            topics = repository.topics.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            pushedAt = repository.pushedAt,
            latestRelease = latestRelease,
            readmeMarkdown = readme,
            summary = summary,
        )
    }

    private suspend fun <T> tolerateFailure(block: suspend () -> T?): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
