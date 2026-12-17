package com.linkvault.domain.markdown

import org.junit.Assert.assertEquals
import org.junit.Test

class InlineMarkdownParserTest {

    @Test
    fun `parses plain text`() {
        assertEquals(
            listOf(MarkdownInline.Text("hello world")),
            InlineMarkdownParser.parse("hello world"),
        )
        assertEquals(emptyList<MarkdownInline>(), InlineMarkdownParser.parse(""))
    }

    @Test
    fun `parses bold italic and inline code`() {
        assertEquals(
            listOf(
                MarkdownInline.Text("a "),
                MarkdownInline.Bold("bold"),
                MarkdownInline.Text(" "),
                MarkdownInline.Italic("italic"),
                MarkdownInline.Text(" "),
                MarkdownInline.Code("code"),
            ),
            InlineMarkdownParser.parse("a **bold** *italic* `code`"),
        )
    }

    @Test
    fun `parses links and images`() {
        assertEquals(
            listOf(
                MarkdownInline.Text("see "),
                MarkdownInline.Link("docs", "https://example.com/docs"),
                MarkdownInline.Text(" "),
                MarkdownInline.Image("logo", "https://example.com/logo.png"),
            ),
            InlineMarkdownParser.parse("see [docs](https://example.com/docs) ![logo](https://example.com/logo.png)"),
        )
    }

    @Test
    fun `link url stops at space and title`() {
        assertEquals(
            listOf(MarkdownInline.Link("site", "https://example.com")),
            InlineMarkdownParser.parse("[site](https://example.com \"title\")"),
        )
    }

    @Test
    fun `supports escaped characters`() {
        assertEquals(
            listOf(MarkdownInline.Text("*not italic* [not link]")),
            InlineMarkdownParser.parse("\\*not italic\\* \\[not link]"),
        )
    }

    @Test
    fun `keeps underscore inside words literal`() {
        assertEquals(
            listOf(MarkdownInline.Text("snake_case_name")),
            InlineMarkdownParser.parse("snake_case_name"),
        )
    }

    @Test
    fun `unclosed markers stay as text`() {
        assertEquals(
            listOf(MarkdownInline.Text("**open")),
            InlineMarkdownParser.parse("**open"),
        )
        assertEquals(
            listOf(MarkdownInline.Text("[broken](")),
            InlineMarkdownParser.parse("[broken]("),
        )
    }
}
