package com.linkvault.data.tracker

import com.linkvault.data.remote.GitHubApi
import com.linkvault.domain.model.LinkMetadata
import com.linkvault.domain.repository.LinkRepository
import com.linkvault.domain.tracker.LinkUpdateChecker
import com.linkvault.domain.tracker.UpdateCheckResult
import com.linkvault.domain.util.GitHubUrlParser
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * Checks every saved GitHub repository for a new release tag or a fresh push.
 * A change is only flagged once the link has been enriched at least once, so
 * that the initial fetch never looks like an update.
 */
@Singleton
class GitHubUpdateChecker @Inject constructor(
    private val linkRepository: LinkRepository,
    private val gitHubApi: GitHubApi,
) : LinkUpdateChecker {

    override suspend fun checkForUpdates(): UpdateCheckResult {
        val links = linkRepository.observeLinks().first()
        var checked = 0
        var updatesFound = 0
        var failed = 0

        for (link in links) {
            val repoRef = GitHubUrlParser.parse(link.url) ?: continue
            checked++
            try {
                val repository = gitHubApi.getRepository(repoRef.owner, repoRef.name)
                val latestRelease = gitHubApi.getLatestReleaseTag(repoRef.owner, repoRef.name)
                val newPushedAt = repository.pushedAt
                val wasEnriched = link.metadataUpdatedAt != null

                val releaseChanged = wasEnriched &&
                    !latestRelease.isNullOrBlank() &&
                    latestRelease != link.latestRelease
                val pushChanged = wasEnriched &&
                    !newPushedAt.isNullOrBlank() &&
                    !link.pushedAt.isNullOrBlank() &&
                    newPushedAt != link.pushedAt

                linkRepository.applyMetadata(
                    link.id,
                    LinkMetadata(
                        title = repository.fullName?.takeIf { it.isNotBlank() } ?: link.title,
                        description = repository.description
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() && link.description.isNullOrBlank() },
                        domain = "github.com",
                        repoOwner = repository.owner?.takeIf { it.isNotBlank() } ?: repoRef.owner,
                        repoName = repository.name?.takeIf { it.isNotBlank() } ?: repoRef.name,
                        stars = repository.stars,
                        language = repository.language?.trim()?.takeIf { it.isNotEmpty() },
                        topics = repository.topics,
                        pushedAt = newPushedAt,
                        latestRelease = latestRelease,
                    ),
                )
                if (releaseChanged || pushChanged) {
                    linkRepository.setHasUpdates(link.id, true)
                    updatesFound++
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failed++
            }
        }

        return UpdateCheckResult(
            checked = checked,
            updatesFound = updatesFound,
            failed = failed,
        )
    }
}
