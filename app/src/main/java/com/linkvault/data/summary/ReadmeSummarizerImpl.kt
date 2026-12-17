package com.linkvault.data.summary

import com.linkvault.domain.summary.ReadmeSummarizer
import com.linkvault.domain.summary.ReadmeSummaryExtractor
import com.linkvault.domain.summary.TextTranslator
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

@Singleton
class ReadmeSummarizerImpl @Inject constructor(
    private val translator: TextTranslator,
) : ReadmeSummarizer {

    override suspend fun summarize(readmeMarkdown: String?, fallbackDescription: String?): String? {
        val source = ReadmeSummaryExtractor.extract(readmeMarkdown, fallbackDescription)
            ?.takeIf { it.isNotBlank() }
            ?: return null

        if (ReadmeSummaryExtractor.isRussian(source)) {
            return ReadmeSummaryExtractor.condense(source).takeIf { it.isNotBlank() }
        }

        val translated = try {
            translator.translateToRussian(source)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } ?: return null

        return ReadmeSummaryExtractor.condense(translated).takeIf { it.isNotBlank() }
    }
}
