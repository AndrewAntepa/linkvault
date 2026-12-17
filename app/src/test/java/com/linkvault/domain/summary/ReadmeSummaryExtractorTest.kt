package com.linkvault.domain.summary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadmeSummaryExtractorTest {

    @Test
    fun `skips headings badges logos and code before first prose paragraph`() {
        val readme = """
            # OkHttp

            [![Build Status](https://img.shields.io/badge/build-passing-green.svg)](https://github.com/square/okhttp/actions)
            <p align="center">
              <img src="logo.png" alt="Logo">
            </p>

            ```kotlin
            val ignored = "code block"
            ```

            HTTP is the way modern applications network. It is how we exchange data and media.
        """.trimIndent()

        val extracted = ReadmeSummaryExtractor.extract(readme, "Fallback")

        assertEquals(
            "HTTP is the way modern applications network. It is how we exchange data and media.",
            extracted,
        )
    }

    @Test
    fun `strips markdown links emphasis and inline code`() {
        val readme = """
            # Tool

            **LinkVault** is a *local* manager for [links](https://example.com) and `README` notes.
        """.trimIndent()

        val extracted = ReadmeSummaryExtractor.extract(readme, null)

        assertEquals("LinkVault is a local manager for links and README notes.", extracted)
    }

    @Test
    fun `skips bullet lists and installation commands`() {
        val readme = """
            # Library

            - Fast
            - Small
            - Secure

            ## Installation

            npm install example-library

            ## About

            Example library helps Android applications cache remote images efficiently.
        """.trimIndent()

        val extracted = ReadmeSummaryExtractor.extract(readme, null)

        assertEquals(
            "Example library helps Android applications cache remote images efficiently.",
            extracted,
        )
    }

    @Test
    fun `falls back to repository description when readme has no useful prose`() {
        val readme = """
            # Library

            - Fast
            - Small
        """.trimIndent()

        val extracted = ReadmeSummaryExtractor.extract(readme, "  **Caches** images [fast](https://example.com)  ")

        assertEquals("Caches images fast", extracted)
    }

    @Test
    fun `returns null when both readme and description are empty`() {
        assertNull(ReadmeSummaryExtractor.extract("# Readme\n\n- only\n- a list", "   "))
        assertNull(ReadmeSummaryExtractor.extract(null, null))
    }

    @Test
    fun `detects russian text`() {
        assertTrue(ReadmeSummaryExtractor.isRussian("Проект помогает хранить ссылки."))
        assertFalse(ReadmeSummaryExtractor.isRussian("HTTP client for Android and Kotlin."))
        assertFalse(ReadmeSummaryExtractor.isRussian("A library with one word Ц."))
    }

    @Test
    fun `condenses text to two sentences and trims long paragraphs`() {
        val threeSentences = "First sentence. Second sentence! Third sentence? Fourth one."
        assertEquals("First sentence. Second sentence!", ReadmeSummaryExtractor.condense(threeSentences))

        val long = "word ".repeat(200)
        val condensed = ReadmeSummaryExtractor.condense(long)
        assertTrue(condensed.length <= 361)
        assertTrue(condensed.endsWith("…"))
    }

    @Test
    fun `removes surrounding quotes and normalizes whitespace`() {
        assertEquals(
            "Краткое описание проекта для разработчиков.",
            ReadmeSummaryExtractor.condense("  «Краткое   описание\nпроекта для разработчиков.»  "),
        )
    }
}
