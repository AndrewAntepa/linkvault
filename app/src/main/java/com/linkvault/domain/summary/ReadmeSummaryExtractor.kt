package com.linkvault.domain.summary

/**
 * Extracts a short purpose statement from a GitHub README or repository
 * description. Pure Kotlin so that the extraction rules can be unit-tested
 * without Android or network access.
 */
object ReadmeSummaryExtractor {

    private const val MAX_SUMMARY_CHARS = 360
    private const val MAX_SUMMARY_SENTENCES = 2
    private const val MAX_BUFFER_CHARS = 1_200

    private val htmlComment = Regex("<!--[\\s\\S]*?-->")
    private val fence = Regex("^\\s*(```+|~~~+)")
    private val heading = Regex("^\\s{0,3}#{1,6}(\\s|$)")
    private val horizontalRule = Regex("^\\s*([-*_]\\s*){3,}$")
    private val tableRow = Regex("^\\s*\\|")
    private val linkDefinition = Regex("^\\s*\\[[^\\]]+]:\\s*\\S+")
    private val listItem = Regex("^\\s*(?:[-*+]|\\d+[.)])\\s+")
    private val blockquoteMarker = Regex("^\\s*>+\\s?")
    private val linkedImage = Regex("\\[!\\[[^\\]]*]\\([^)]*\\)]\\([^)]*\\)")
    private val image = Regex("!\\[[^\\]]*]\\([^)]*\\)")
    private val emptyLink = Regex("\\[\\]\\([^)]*\\)")
    private val inlineLink = Regex("\\[([^\\]]+)]\\([^)]*\\)")
    private val referenceLink = Regex("\\[([^\\]]+)]\\[[^\\]]*]")
    private val htmlTag = Regex("<[^>]+>")
    private val emphasis = Regex("(\\*\\*|__|~~|`)")
    private val singleEmphasis = Regex("(?<!\\w)[*_](?=\\S)|(?<=\\S)[*_](?!\\w)")
    private val whitespace = Regex("\\s+")
    private val sentenceBreak = Regex("(?<=[.!?…])\\s+")
    private val installCommand = Regex(
        "^(?:\\$\\s+)?(?:npm|npx|yarn|pnpm|bun|pip3?|python|git|gradle|gradlew|\\./gradlew|" +
            "docker|docker-compose|cargo|go\\s+(?:get|install)|composer|brew|apt-get|apt|" +
            "sudo|curl|wget|mvn|mvnw|make|cmake|dotnet)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val licenseParagraph = Regex(
        "^(?:licensed under|copyright\\b|mit license\\b|apache license\\b)",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Returns a cleaned source paragraph from [readmeMarkdown], or the cleaned
     * [fallbackDescription] when the README contains no usable prose.
     */
    fun extract(readmeMarkdown: String?, fallbackDescription: String?): String? {
        val fromReadme = readmeMarkdown?.let(::firstUsefulParagraph)
        val fallback = cleanInline(fallbackDescription.orEmpty()).takeIf { it.isNotBlank() }
        return fromReadme ?: fallback
    }

    /** Returns true when the text already appears to be written in Russian. */
    fun isRussian(text: String): Boolean {
        var cyrillic = 0
        var latin = 0
        for (char in text) {
            when {
                char in 'А'..'Я' || char in 'а'..'я' || char == 'Ё' || char == 'ё' -> cyrillic++
                char in 'A'..'Z' || char in 'a'..'z' -> latin++
            }
        }
        return cyrillic >= 3 && cyrillic >= latin
    }

    /** Collapses whitespace and limits the text to one or two short sentences. */
    fun condense(text: String): String {
        val normalized = text
            .trim()
            .trim('"', '\'', '«', '»')
            .replace(whitespace, " ")
            .trim()
        if (normalized.isEmpty()) return ""

        val sentences = normalized.split(sentenceBreak).filter { it.isNotBlank() }
        var result = ""
        for (sentence in sentences.take(MAX_SUMMARY_SENTENCES)) {
            val candidate = if (result.isEmpty()) sentence else "$result $sentence"
            if (candidate.length > MAX_SUMMARY_CHARS) {
                if (result.isEmpty()) {
                    result = cutAtWordBoundary(sentence, MAX_SUMMARY_CHARS)
                }
                break
            }
            result = candidate
        }
        return result.trim()
    }

    private fun firstUsefulParagraph(markdown: String): String? {
        val normalizedMarkdown = markdown
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace(htmlComment, "\n")
        var inFence = false
        val current = StringBuilder()
        var candidate: String? = null

        fun flush() {
            if (current.isEmpty()) return
            val paragraph = cleanInline(current.toString())
            current.clear()
            if (candidate == null && isUsefulParagraph(paragraph)) {
                candidate = paragraph
            }
        }

        for (rawLine in normalizedMarkdown.lineSequence()) {
            val trimmed = rawLine.trim()
            if (fence.containsMatchIn(trimmed)) {
                flush()
                inFence = !inFence
                continue
            }
            if (inFence) continue
            if (trimmed.isEmpty()) {
                flush()
                continue
            }
            if (heading.containsMatchIn(trimmed) ||
                horizontalRule.matches(trimmed) ||
                tableRow.containsMatchIn(trimmed) ||
                linkDefinition.containsMatchIn(trimmed) ||
                listItem.containsMatchIn(trimmed)
            ) {
                flush()
                continue
            }
            val line = trimmed.replace(blockquoteMarker, "")
            val cleaned = cleanInline(line)
            if (cleaned.isBlank()) {
                flush()
                continue
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(cleaned)
            if (current.length >= MAX_BUFFER_CHARS) flush()
            if (candidate != null) break
        }
        flush()
        return candidate
    }

    private fun isUsefulParagraph(paragraph: String): Boolean {
        if (paragraph.length < 12) return false
        if (paragraph.split(' ').count { word -> word.any(Char::isLetter) } < 3) return false
        if (installCommand.containsMatchIn(paragraph)) return false
        if (licenseParagraph.containsMatchIn(paragraph)) return false
        return true
    }

    private fun cleanInline(raw: String): String {
        var text = raw
        text = linkedImage.replace(text, " ")
        text = image.replace(text, " ")
        text = emptyLink.replace(text, " ")
        text = inlineLink.replace(text) { it.groupValues[1] }
        text = referenceLink.replace(text) { it.groupValues[1] }
        text = htmlTag.replace(text, " ")
        text = decodeEntities(text)
        text = emphasis.replace(text, "")
        text = singleEmphasis.replace(text, "")
        text = text.replace(Regex("\\[([^\\]]+)]"), "$1")
        return text
            .replace(whitespace, " ")
            .trim()
            .trim('-', '*', '_', '|', '>', '•', '·', ' ')
            .trim()
    }

    private fun decodeEntities(text: String): String = text
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")

    private fun cutAtWordBoundary(text: String, limit: Int): String {
        val clipped = text.take(limit).trimEnd()
        val lastSpace = clipped.lastIndexOf(' ')
        val cut = if (lastSpace > limit / 2) clipped.substring(0, lastSpace) else clipped
        return "${cut.trimEnd(' ', ',', ';', ':', '-', '—')}…"
    }
}
