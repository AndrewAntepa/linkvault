package com.linkvault.domain.util

import org.junit.Assert.assertEquals
import org.junit.Test

class UrlDisplayTest {

    @Test
    fun `domain strips scheme www port and path`() {
        assertEquals("github.com", UrlDisplay.domainOf("https://github.com/square/okhttp"))
        assertEquals("example.com", UrlDisplay.domainOf("https://www.example.com:8080/page?q=1"))
        assertEquals("localhost", UrlDisplay.domainOf("http://localhost:3000/api"))
    }

    @Test
    fun `default title uses owner and repo for github urls`() {
        assertEquals("square/okhttp", UrlDisplay.defaultTitle("https://github.com/square/okhttp"))
        assertEquals(
            "square/okhttp",
            UrlDisplay.defaultTitle("https://www.github.com/square/okhttp/issues/123"),
        )
    }

    @Test
    fun `default title uses host and path for other urls`() {
        assertEquals("developer.android.com/guide/topics", UrlDisplay.defaultTitle("https://developer.android.com/guide/topics/?hl=en"))
        assertEquals("example.com", UrlDisplay.defaultTitle("https://www.example.com/"))
    }

    @Test
    fun `default title falls back to host when no path`() {
        assertEquals("youtu.be", UrlDisplay.defaultTitle("https://youtu.be/"))
    }
}
