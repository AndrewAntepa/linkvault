package com.linkvault.domain.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {

    @Test
    fun `blank markdown yields no blocks`() {
        assertTrue(MarkdownParser.parse("").isEmpty())
        assertTrue(MarkdownParser.parse("   \n  ").isEmpty())
    }

    @Test
    fun `parses headings with level and text`() {
        val blocks = MarkdownParser.parse("# Title\n### Sub title ###")
        assertEquals(
            listOf(
                MarkdownBlock.Heading(1, "Title"),
                MarkdownBlock.Heading(3, "Sub title"),
            ),
            blocks,
        )
    }

    @Test
    fun `joins consecutive non-empty lines into a paragraph`() {
        val blocks = MarkdownParser.parse("First line\nsecond line\n\nNext paragraph")
        assertEquals(
            listOf(
                MarkdownBlock.Paragraph("First line second line"),
                MarkdownBlock.Paragraph("Next paragraph"),
            ),
            blocks,
        )
    }

    @Test
    fun `parses bullet and ordered lists`() {
        val blocks = MarkdownParser.parse("- one\n* two\n+ three\n\n1. first\n2) second")
        assertEquals(
            listOf(
                MarkdownBlock.BulletList(listOf("one", "two", "three")),
                MarkdownBlock.OrderedList(listOf("first", "second")),
            ),
            blocks,
        )
    }

    @Test
    fun `parses fenced code blocks with language`() {
        val markdown = "Intro\n```kotlin\nval a = 1\nprintln(a)\n```\nOutro"
        val blocks = MarkdownParser.parse(markdown)
        assertEquals(
            listOf(
                MarkdownBlock.Paragraph("Intro"),
                MarkdownBlock.CodeBlock("kotlin", "val a = 1\nprintln(a)"),
                MarkdownBlock.Paragraph("Outro"),
            ),
            blocks,
        )
    }

    @Test
    fun `parses code block without language and unterminated block`() {
        val blocks = MarkdownParser.parse("```\nplain\n```")
        assertEquals(listOf(MarkdownBlock.CodeBlock(null, "plain")), blocks)

        val unterminated = MarkdownParser.parse("~~~\nline")
        assertEquals(listOf(MarkdownBlock.CodeBlock(null, "line")), unterminated)
    }

    @Test
    fun `parses quotes and skips horizontal rules`() {
        val blocks = MarkdownParser.parse("> first\n> second\n\n---\n\nText")
        assertEquals(
            listOf(
                MarkdownBlock.Quote("first second"),
                MarkdownBlock.Paragraph("Text"),
            ),
            blocks,
        )
    }

    @Test
    fun `handles windows line endings`() {
        val blocks = MarkdownParser.parse("# Title\r\n\r\nBody")
        assertEquals(
            listOf(
                MarkdownBlock.Heading(1, "Title"),
                MarkdownBlock.Paragraph("Body"),
            ),
            blocks,
        )
    }
}
