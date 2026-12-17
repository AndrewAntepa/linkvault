package com.linkvault.domain.markdown

/**
 * Parses inline Markdown constructs into a flat list of spans.
 * Nested formatting inside links/bold is intentionally not supported.
 */
object InlineMarkdownParser {

    fun parse(text: String): List<MarkdownInline> {
        if (text.isEmpty()) return emptyList()

        val result = mutableListOf<MarkdownInline>()
        val buffer = StringBuilder()

        fun flushText() {
            if (buffer.isNotEmpty()) {
                result += MarkdownInline.Text(buffer.toString())
                buffer.clear()
            }
        }

        var index = 0
        while (index < text.length) {
            val char = text[index]

            when {
                char == '\\' && index + 1 < text.length && text[index + 1] in ESCAPABLE -> {
                    buffer.append(text[index + 1])
                    index += 2
                }

                char == '`' -> {
                    val end = text.indexOf('`', index + 1)
                    if (end > index + 1) {
                        flushText()
                        result += MarkdownInline.Code(text.substring(index + 1, end))
                        index = end + 1
                    } else {
                        buffer.append(char)
                        index++
                    }
                }

                char == '!' && index + 1 < text.length && text[index + 1] == '[' -> {
                    val parsed = parseLink(text, index + 1)
                    if (parsed != null) {
                        flushText()
                        result += MarkdownInline.Image(alt = parsed.first, url = parsed.second)
                        index = parsed.third
                    } else {
                        buffer.append(char)
                        index++
                    }
                }

                char == '[' -> {
                    val parsed = parseLink(text, index)
                    if (parsed != null) {
                        flushText()
                        result += MarkdownInline.Link(text = parsed.first, url = parsed.second)
                        index = parsed.third
                    } else {
                        buffer.append(char)
                        index++
                    }
                }

                (char == '*' || char == '_') && index + 1 < text.length && text[index + 1] == char -> {
                    val end = text.indexOf("$char$char", index + 2)
                    if (end > index + 2) {
                        flushText()
                        result += MarkdownInline.Bold(text.substring(index + 2, end))
                        index = end + 2
                    } else {
                        buffer.append(char)
                        index++
                    }
                }

                char == '*' || char == '_' -> {
                    val end = findSingleClosing(text, index + 1, char)
                    if (end > index + 1) {
                        flushText()
                        result += MarkdownInline.Italic(text.substring(index + 1, end))
                        index = end + 1
                    } else {
                        buffer.append(char)
                        index++
                    }
                }

                else -> {
                    buffer.append(char)
                    index++
                }
            }
        }
        flushText()
        return result
    }

    /** Returns alt/text, url and the index right after `)`. */
    private fun parseLink(text: String, openBracket: Int): Triple<String, String, Int>? {
        if (text[openBracket] != '[') return null
        val closeBracket = text.indexOf(']', openBracket + 1)
        if (closeBracket <= openBracket + 1) return null
        if (closeBracket + 1 >= text.length || text[closeBracket + 1] != '(') return null
        val closeParen = text.indexOf(')', closeBracket + 2)
        if (closeParen <= closeBracket + 1) return null

        val label = text.substring(openBracket + 1, closeBracket).trim()
        val url = text.substring(closeBracket + 2, closeParen).trim().substringBefore(' ')
        if (url.isEmpty()) return null
        return Triple(label, url, closeParen + 1)
    }

    private fun findSingleClosing(text: String, start: Int, marker: Char): Int {
        var index = start
        while (index < text.length) {
            if (text[index] == marker &&
                text[index - 1] != ' ' &&
                text[index - 1] != marker &&
                (index + 1 >= text.length || text[index + 1] != marker)
            ) {
                if (marker == '_') {
                    val next = text.getOrNull(index + 1)
                    if (next != null && (next.isLetterOrDigit())) {
                        index++
                        continue
                    }
                }
                return index
            }
            index++
        }
        return -1
    }

    private const val ESCAPABLE = "\\`*_{}[]()#+-.!>"
}
