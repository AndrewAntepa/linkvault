package com.linkvault.domain.util

/**
 * Derives display metadata (domain, default title) from a normalized URL.
 */
object UrlDisplay {

    /** Host without `www.` and without port, e.g. `github.com` or `localhost`. */
    fun domainOf(url: String): String = url
        .substringAfter("://", url)
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
        .substringBefore(':')
        .removePrefix("www.")
        .lowercase()

    /**
     * Best-effort title used when the user leaves the title field empty.
     * For GitHub repositories returns `owner/repo`; otherwise the path (if any) or the host.
     */
    fun defaultTitle(url: String): String {
        val afterScheme = url
            .substringAfter("://", url)
            .substringBefore('?')
            .substringBefore('#')
            .trimEnd('/')
        val host = afterScheme.substringBefore('/').substringBefore(':').removePrefix("www.").lowercase()
        val path = afterScheme.substringAfter('/', "").trim('/')

        return when {
            host == "github.com" && path.isNotEmpty() -> path.split('/').take(2).joinToString("/")
            path.isEmpty() -> host
            else -> "$host/$path"
        }
    }
}
