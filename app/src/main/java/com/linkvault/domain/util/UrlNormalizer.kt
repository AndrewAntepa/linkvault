package com.linkvault.domain.util

/**
 * Normalizes user-entered URLs to a canonical `http(s)://` form.
 *
 * Pure Kotlin (no Android or network dependencies) so it can be unit-tested on the JVM.
 */
object UrlNormalizer {

    private val schemePattern = Regex("^[A-Za-z][A-Za-z0-9+.-]*://")

    /**
     * Host[:port] where host is either a dotted DNS name (`github.com`) or `localhost`.
     * User-info (`user@host`) and non-numeric ports are rejected.
     */
    private val hostPattern = Regex(
        "^(localhost|[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?(\\.[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)+)(:\\d{1,5})?$",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Returns the normalized URL, or `null` if [raw] is not a valid http(s) URL.
     *
     * - Missing scheme defaults to `https://`.
     * - Scheme is lower-cased; the rest of the URL is kept as typed.
     * - Only `http` and `https` are accepted.
     */
    fun normalize(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return null

        val schemeMatch = schemePattern.find(trimmed)
        val scheme: String
        val remainder: String
        if (schemeMatch != null) {
            scheme = schemeMatch.value.dropLast(3).lowercase()
            if (scheme != "http" && scheme != "https") return null
            remainder = trimmed.substring(schemeMatch.range.last + 1)
        } else {
            scheme = "https"
            remainder = trimmed
        }

        if (remainder.isEmpty() || remainder.startsWith("/")) return null

        val authority = remainder
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
        if (!hostPattern.matches(authority)) return null

        return "$scheme://$remainder"
    }
}
