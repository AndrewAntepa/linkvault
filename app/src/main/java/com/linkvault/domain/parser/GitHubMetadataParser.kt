package com.linkvault.domain.parser

import com.linkvault.domain.model.LinkMetadata

/**
 * Parses GitHub repository metadata (stars, language, topics, releases, README).
 * Implementations throw [java.io.IOException] on network or HTTP failures.
 */
interface GitHubMetadataParser {
    suspend fun parse(owner: String, repo: String): LinkMetadata
}
