package com.linkvault.domain.markdown

/**
 * Lightweight Markdown parser for README rendering on device.
 * Supports headings, paragraphs, bullet/ordered lists, fenced code blocks and quotes.
 * Inline formatting is handled by [InlineMarkdownParser].
 */
object MarkdownParser {

    private val headingPattern = Regex("^(#{1,6})\\s+(.*?)\\s*#*\\s*$")
    private val bulletPattern = Regex("^\\s*[-*+]\\s+(.*)$")
    private val orderedPattern = Regex("^\\s*\\d+[.)]\\s+(.*)$")
    private val quotePattern = Regex("^\\s*>\\s?(.*)$")
    private val horizontalRulePattern = Regex("^\\s*([-*_])\\1{2,}\\s*$")
    private val fencePattern = Regex("^\\s*(```|~~~)\\s*([^\\s`]*)")

    fun parse(markdown: String): List<MarkdownBlock> {
        if (markdown.isBlank()) return emptyList()

        val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val blocks = mutableListOf<MarkdownBlock>()
        var index = 0

        while (index < lines.size) {
            val line = lines[index]
            val trimmed = line.trim()

            when {
                trimmed.isEmpty() -> index++

                fencePattern.matches(line) -> {
                    val fence = fencePattern.find(line)!!
                    val language = fence.groupValues[2].takeIf { it.isNotBlank() }
                    index++
                    val code = mutableListOf<String>()
                    while (index < lines.size && !lines[index].trim().startsWith(fence.groupValues[1])) {
                        code += lines[index]
                        index++
                    }
                    if (index < lines.size) index++ // closing fence
                    blocks += MarkdownBlock.CodeBlock(language, code.joinToString("\n"))
                }

                horizontalRulePattern.matches(line) -> index++

                headingPattern.matches(trimmed) -> {
                    val match = headingPattern.find(trimmed)!!
                    blocks += MarkdownBlock.Heading(
                        level = match.groupValues[1].length,
                        text = match.groupValues[2].trim(),
                    )
                    index++
                }

                bulletPattern.matches(line) -> {
                    val items = mutableListOf<String>()
                    while (index < lines.size && bulletPattern.matches(lines[index])) {
                        items += bulletPattern.find(lines[index])!!.groupValues[1].trim()
                        index++
                    }
                    blocks += MarkdownBlock.BulletList(items)
                }

                orderedPattern.matches(line) -> {
                    val items = mutableListOf<String>()
                    while (index < lines.size && orderedPattern.matches(lines[index])) {
                        items += orderedPattern.find(lines[index])!!.groupValues[1].trim()
                        index++
                    }
                    blocks += MarkdownBlock.OrderedList(items)
                }

                quotePattern.matches(line) -> {
                    val quoteLines = mutableListOf<String>()
                    while (index < lines.size && quotePattern.matches(lines[index])) {
                        quoteLines += quotePattern.find(lines[index])!!.groupValues[1].trim()
                        index++
                    }
                    blocks += MarkdownBlock.Quote(quoteLines.joinToString(" "))
                }

                else -> {
                    val paragraphLines = mutableListOf<String>()
                    while (index < lines.size) {
                        val candidate = lines[index]
                        if (candidate.isBlank() || isBlockStart(candidate)) break
                        paragraphLines += candidate.trim()
                        index++
                    }
                    if (paragraphLines.isNotEmpty()) {
                        blocks += MarkdownBlock.Paragraph(paragraphLines.joinToString(" "))
                    }
                }
            }
        }
        return blocks
    }

    private fun isBlockStart(line: String): Boolean {
        val trimmed = line.trim()
        return headingPattern.matches(trimmed) ||
            bulletPattern.matches(line) ||
            orderedPattern.matches(line) ||
            quotePattern.matches(line) ||
            horizontalRulePattern.matches(line) ||
            fencePattern.matches(line)
    }
}
