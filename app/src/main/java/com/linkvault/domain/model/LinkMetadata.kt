package com.linkvault.domain.model

/**
 * Metadata fetched from the network for a saved link.
 * All fields are optional: parsers return whatever they could extract and the
 * repository merges it into the existing [LinkItem] without losing user data.
 */
data class LinkMetadata(
    val title: String? = null,
    val description: String? = null,
    val faviconUrl: String? = null,
    val domain: String? = null,
    val repoOwner: String? = null,
    val repoName: String? = null,
    val stars: Int? = null,
    val language: String? = null,
    val topics: List<String> = emptyList(),
    val pushedAt: String? = null,
    val latestRelease: String? = null,
    val readmeMarkdown: String? = null,
    val summary: String? = null,
)
