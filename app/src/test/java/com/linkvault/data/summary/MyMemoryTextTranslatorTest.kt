package com.linkvault.data.summary

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class MyMemoryTextTranslatorTest {

    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = OkHttpClient.Builder()
            .callTimeout(5, TimeUnit.SECONDS)
            .build()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun translator() = MyMemoryTextTranslator(
        httpClient = client,
        endpoint = server.url("/get").toString(),
    )

    private fun successBody(
        text: String = "HTTP-клиент для Android.",
        status: Int = 200,
        quotaFinished: Boolean = false,
    ) = """{"responseData":{"translatedText":"$text","match":0.9},"quotaFinished":$quotaFinished,"responseStatus":$status}"""

    @Test
    fun `translates text and sends q and langpair`() = runTest {
        server.enqueue(MockResponse().setBody(successBody()))

        val result = translator().translateToRussian("HTTP client for Android.")

        assertEquals("HTTP-клиент для Android.", result)
        val request = server.takeRequest()
        assertEquals("/get", request.path?.substringBefore('?'))
        assertEquals("HTTP client for Android.", request.requestUrl?.queryParameter("q"))
        assertEquals("en|ru", request.requestUrl?.queryParameter("langpair"))
        assertEquals("GET", request.method)
    }

    @Test
    fun `returns null for unsuccessful http response`() = runTest {
        server.enqueue(MockResponse().setResponseCode(429))

        assertNull(translator().translateToRussian("HTTP client"))
    }

    @Test
    fun `returns null for malformed response`() = runTest {
        server.enqueue(MockResponse().setBody("not json"))

        assertNull(translator().translateToRussian("HTTP client"))
    }

    @Test
    fun `returns null when api reports an error status`() = runTest {
        server.enqueue(MockResponse().setBody(successBody(text = "error", status = 403)))

        assertNull(translator().translateToRussian("HTTP client"))
    }

    @Test
    fun `returns null when daily quota is exhausted`() = runTest {
        server.enqueue(MockResponse().setBody(successBody(quotaFinished = true)))

        assertNull(translator().translateToRussian("HTTP client"))
    }

    @Test
    fun `returns null for warning text returned as translation`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                successBody(text = "MYMEMORY WARNING: YOU USED ALL AVAILABLE FREE TRANSLATIONS FOR TODAY"),
            ),
        )

        assertNull(translator().translateToRussian("HTTP client"))
    }

    @Test
    fun `returns null for blank translation`() = runTest {
        server.enqueue(MockResponse().setBody(successBody(text = "   ")))

        assertNull(translator().translateToRussian("HTTP client"))
    }

    @Test
    fun `returns null for blank input without network call`() = runTest {
        assertNull(translator().translateToRussian("   "))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `returns null on network failure`() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))

        assertNull(translator().translateToRussian("HTTP client"))
    }
}
