package com.linkvault.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlNormalizerTest {

    @Test
    fun `keeps fully qualified https url unchanged`() {
        assertEquals(
            "https://github.com/user/repo",
            UrlNormalizer.normalize("https://github.com/user/repo"),
        )
    }

    @Test
    fun `adds https scheme when missing`() {
        assertEquals(
            "https://github.com/user/repo",
            UrlNormalizer.normalize("github.com/user/repo"),
        )
    }

    @Test
    fun `trims surrounding whitespace`() {
        assertEquals(
            "https://example.com/docs?page=2#install",
            UrlNormalizer.normalize("  https://example.com/docs?page=2#install  "),
        )
    }

    @Test
    fun `lowercases scheme but preserves path case`() {
        assertEquals(
            "http://Example.com/Some/Path",
            UrlNormalizer.normalize("HTTP://Example.com/Some/Path"),
        )
    }

    @Test
    fun `accepts host with port and localhost`() {
        assertEquals(
            "https://example.com:8080/api",
            UrlNormalizer.normalize("example.com:8080/api"),
        )
        assertEquals(
            "http://localhost:3000",
            UrlNormalizer.normalize("http://localhost:3000"),
        )
    }

    @Test
    fun `rejects blank input`() {
        assertNull(UrlNormalizer.normalize(""))
        assertNull(UrlNormalizer.normalize("   "))
    }

    @Test
    fun `rejects non http schemes`() {
        assertNull(UrlNormalizer.normalize("ftp://example.com/file"))
        assertNull(UrlNormalizer.normalize("javascript://alert(1)"))
        assertNull(UrlNormalizer.normalize("mailto://user@example.com"))
    }

    @Test
    fun `rejects whitespace inside url`() {
        assertNull(UrlNormalizer.normalize("not a url"))
        assertNull(UrlNormalizer.normalize("https://example.com/a b"))
    }

    @Test
    fun `rejects malformed hosts`() {
        assertNull(UrlNormalizer.normalize("https://"))
        assertNull(UrlNormalizer.normalize("user@example.com"))
        assertNull(UrlNormalizer.normalize("https://example..com"))
        assertNull(UrlNormalizer.normalize("https://example.com:notaport"))
        assertNull(UrlNormalizer.normalize("//example.com"))
    }
}
