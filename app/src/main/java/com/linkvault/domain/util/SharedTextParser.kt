package com.linkvault.domain.util

/**
 * Extracts a link from arbitrary text shared into the app (e.g. "Great article https://...").
 * Pure Kotlin, unit-testable on the JVM.
 */
object SharedTextParser {

    private val urlRegex = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private const val TRAILING_PUNCTUATION = ".,;!)]}>\"'\u00BB\u201D\u2019"

    fun extractUrl(text: String): String? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null

        val match = urlRegex.find(trimmed)
        if (match != null) {
            val cleaned = match.value.trimEnd { it in TRAILING_PUNCTUATION }
            return UrlNormalizer.normalize(cleaned)
        }

        // Shared text may be just a domain without a scheme ("example.com/path").
        return if (trimmed.none { it.isWhitespace() }) UrlNormalizer.normalize(trimmed) else null
    }
}
