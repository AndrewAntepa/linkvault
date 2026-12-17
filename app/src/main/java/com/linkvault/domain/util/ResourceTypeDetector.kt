package com.linkvault.domain.util

import com.linkvault.domain.model.ResourceType

/**
 * Heuristic resource type detection from a URL. Metadata parsing comes later;
 * this only helps to pick a sensible default in the editor.
 */
object ResourceTypeDetector {

    fun detect(url: String): ResourceType {
        val lower = url.lowercase()
        val withoutScheme = lower.substringAfter("://", lower)
        val host = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
        val path = withoutScheme.substringAfter('/', "")

        return when {
            host == "github.com" || host == "www.github.com" -> ResourceType.GITHUB_REPO
            host == "youtu.be" || host == "youtube.com" || host == "www.youtube.com" ||
                host == "vimeo.com" || host == "www.vimeo.com" -> ResourceType.VIDEO
            host.startsWith("docs.") || host == "developer.android.com" || host == "docs.github.com" ||
                host.endsWith(".readthedocs.io") || host.endsWith(".readthedocs.org") ||
                path.startsWith("docs") || path.startsWith("documentation") || path.startsWith("wiki") -> ResourceType.DOCS
            host.startsWith("developer.") -> ResourceType.DOCS
            else -> ResourceType.ARTICLE
        }
    }
}
