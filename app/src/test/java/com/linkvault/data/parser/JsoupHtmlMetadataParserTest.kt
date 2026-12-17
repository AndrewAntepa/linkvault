package com.linkvault.data.parser

import java.io.IOException
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class JsoupHtmlMetadataParserTest {

    private lateinit var server: MockWebServer
    private val parser = JsoupHtmlMetadataParser(OkHttpClient())

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `parses open graph title and description with favicon and domain`() = runTest {
        server.enqueue(
            htmlResponse(
                """
                <html><head>
                  <title>Fallback Title</title>
                  <meta property="og:title" content="OG Title">
                  <meta property="og:description" content="OG description">
                  <meta name="description" content="Meta description">
                  <link rel="shortcut icon" href="/static/favicon.png">
                </head><body></body></html>
                """.trimIndent(),
            ),
        )

        val metadata = parser.parse(server.url("/articles/1").toString())

        assertEquals("/articles/1", server.takeRequest().path)
        assertEquals("OG Title", metadata.title)
        assertEquals("OG description", metadata.description)
        assertEquals(server.url("/").host, metadata.domain)
        assertEquals(server.url("/static/favicon.png").toString(), metadata.faviconUrl)
    }

    @Test
    fun `falls back to title tag and meta description`() = runTest {
        server.enqueue(
            htmlResponse(
                """
                <html><head>
                  <title>  Plain title  </title>
                  <meta name="description" content="Plain description">
                  <link rel="apple-touch-icon" href="https://cdn.example.com/icon.png">
                </head><body></body></html>
                """.trimIndent(),
            ),
        )

        val metadata = parser.parse(server.url("/page").toString())

        assertEquals("Plain title", metadata.title)
        assertEquals("Plain description", metadata.description)
        assertEquals("https://cdn.example.com/icon.png", metadata.faviconUrl)
    }

    @Test
    fun `uses default favicon when page has none`() = runTest {
        server.enqueue(htmlResponse("<html><head><title>No icon</title></head></html>"))

        val metadata = parser.parse(server.url("/page").toString())

        assertEquals("No icon", metadata.title)
        assertNull(metadata.description)
        assertEquals(server.url("/favicon.ico").toString(), metadata.faviconUrl)
    }

    @Test
    fun `non-html response yields only domain and fallback favicon`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"title":"ignored"}"""),
        )

        val metadata = parser.parse(server.url("/api").toString())

        assertNull(metadata.title)
        assertNull(metadata.description)
        assertEquals(server.url("/").host, metadata.domain)
        assertEquals(server.url("/favicon.ico").toString(), metadata.faviconUrl)
    }

    @Test
    fun `http error throws IOException`() = runTest {
        server.enqueue(MockResponse().setResponseCode(500).setBody("error"))

        val error = runCatching { parser.parse(server.url("/broken").toString()) }.exceptionOrNull()

        assertTrue(error is IOException)
    }

    private fun htmlResponse(html: String): MockResponse = MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "text/html; charset=utf-8")
        .setBody(html)
}
