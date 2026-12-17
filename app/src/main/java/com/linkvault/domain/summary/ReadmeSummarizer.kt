package com.linkvault.domain.summary

/**
 * Builds a short Russian summary of what a project is for from its README
 * (or repository description when the README has no prose).
 */
interface ReadmeSummarizer {
    suspend fun summarize(readmeMarkdown: String?, fallbackDescription: String?): String?
}
