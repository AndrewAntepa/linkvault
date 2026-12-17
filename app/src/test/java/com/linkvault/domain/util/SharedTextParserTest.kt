package com.linkvault.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedTextParserTest {

    @Test
    fun `extracts url from shared text with a message`() {
        assertEquals(
            "https://github.com/square/okhttp",
            SharedTextParser.extractUrl("Check this out https://github.com/square/okhttp"),
        )
    }

    @Test
    fun `extracts url when it starts the text`() {
        assertEquals(
            "https://developer.android.com/guide",
            SharedTextParser.extractUrl("https://developer.android.com/guide — great docs"),
        )
    }

    @Test
    fun `keeps query string and strips trailing punctuation`() {
        assertEquals(
            "https://example.com/search?q=kotlin&page=2",
            SharedTextParser.extractUrl("Look: https://example.com/search?q=kotlin&page=2."),
        )
        assertEquals(
            "https://example.com/article",
            SharedTextParser.extractUrl("(https://example.com/article)"),
        )
    }

    @Test
    fun `accepts shared plain url`() {
        assertEquals(
            "https://youtu.be/abc123",
            SharedTextParser.extractUrl("  https://youtu.be/abc123  "),
        )
    }

    @Test
    fun `accepts scheme-less domain when shared alone`() {
        assertEquals(
            "https://example.com/docs",
            SharedTextParser.extractUrl("example.com/docs"),
        )
    }

    @Test
    fun `returns first url when several are present`() {
        assertEquals(
            "https://first.example.com",
            SharedTextParser.extractUrl("https://first.example.com and https://second.example.com"),
        )
    }

    @Test
    fun `rejects text without any link`() {
        assertNull(SharedTextParser.extractUrl(""))
        assertNull(SharedTextParser.extractUrl("   "))
        assertNull(SharedTextParser.extractUrl("just some shared text"))
        assertNull(SharedTextParser.extractUrl("ftp://example.com/file"))
    }
}
