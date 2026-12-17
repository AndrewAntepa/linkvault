package com.linkvault.domain.usecase

import com.linkvault.domain.parser.GitHubMetadataParser
import com.linkvault.domain.parser.HtmlMetadataParser
import com.linkvault.domain.repository.LinkRepository
import com.linkvault.domain.util.GitHubUrlParser
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

/**
 * Fetches metadata for a saved link and merges it into the local database.
 * Never throws for network errors: returns a failed [Result] instead so that the
 * link itself is always preserved (offline-first).
 */
class EnrichLinkUseCase @Inject constructor(
    private val linkRepository: LinkRepository,
    private val htmlMetadataParser: HtmlMetadataParser,
    private val gitHubMetadataParser: GitHubMetadataParser,
) {

    suspend operator fun invoke(linkId: Long): Result<Unit> {
        val link = linkRepository.getLink(linkId)
            ?: return Result.failure(IllegalArgumentException("Link $linkId not found"))

        return try {
            val repoRef = GitHubUrlParser.parse(link.url)
            val metadata = if (repoRef != null) {
                gitHubMetadataParser.parse(repoRef.owner, repoRef.name)
            } else {
                htmlMetadataParser.parse(link.url)
            }
            linkRepository.applyMetadata(linkId, metadata)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
