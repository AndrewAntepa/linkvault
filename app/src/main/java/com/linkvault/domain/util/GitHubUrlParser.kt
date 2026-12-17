package com.linkvault.domain.util

data class GitHubRepoRef(
    val owner: String,
    val name: String,
)

/**
 * Parses `https://github.com/<owner>/<repo>` links into owner/name pairs.
 * Returns `null` for non-repository GitHub pages (trending, topics, settings, ...).
 */
object GitHubUrlParser {

    private val repoPattern = Regex(
        "^https?://(?:www\\.)?github\\.com/([A-Za-z0-9](?:[A-Za-z0-9._-]*[A-Za-z0-9])?)/([A-Za-z0-9._-]+)(?:/.*)?$",
        RegexOption.IGNORE_CASE,
    )

    private val reservedOwners = setOf(
        "about", "apps", "collections", "customer-stories", "enterprise", "explore",
        "features", "join", "login", "marketplace", "notifications", "orgs", "pricing",
        "readme", "search", "security", "settings", "site", "sponsors", "topics", "trending",
    )

    fun parse(url: String): GitHubRepoRef? {
        val cleaned = url.trim().substringBefore('?').substringBefore('#').trimEnd('/')
        val match = repoPattern.matchEntire(cleaned) ?: return null
        val owner = match.groupValues[1]
        val name = match.groupValues[2].removeSuffix(".git")
        if (owner.lowercase() in reservedOwners) return null
        if (name.isBlank() || name == "." || name == "..") return null
        return GitHubRepoRef(owner = owner, name = name)
    }
}
