package com.linkvault.data.network

import java.io.IOException
import java.net.InetAddress
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SafeHttpClientTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start(InetAddress.getByName("127.0.0.1"), 0)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun permissiveFilter() = HostAddressFilter { _, _ -> true }

    private fun staticDns(vararg addresses: String) = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> =
            addresses.map { InetAddress.getByName(it) }
    }

    private fun loopbackDns() = staticDns("127.0.0.1")

    private fun get(client: OkHttpClient, url: String, configure: Request.Builder.() -> Unit = {}): Int =
        client.newCall(Request.Builder().url(url).apply(configure).build()).execute().use { it.code }

    @Test
    fun `blocks direct requests to localhost and loopback`() {
        val client = SafeHttp.newClientBuilder().build()
        val urls = listOf(
            server.url("/direct").toString(),
            "http://127.0.0.1:${server.port}/direct",
            "http://[::1]:${server.port}/direct",
        )

        urls.forEach { url ->
            assertThrows(IOException::class.java) { get(client, url) }
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `blocks hostnames that resolve to private addresses`() {
        val privateDns = staticDns("10.0.0.5")
        val client = SafeHttp.newClientBuilder(dns = privateDns).build()

        assertThrows(IOException::class.java) { get(client, "https://intranet.example.com/") }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `blocks hostnames that resolve to link-local metadata address`() {
        val metadataDns = staticDns("169.254.169.254")
        val client = SafeHttp.newClientBuilder(dns = metadataDns).build()

        assertThrows(IOException::class.java) { get(client, "https://metadata.example.com/") }
    }

    @Test
    fun `revalidates redirect target before following it`() {
        val allowFirstHost = HostAddressFilter { host, _ -> host == "allowed.test" }
        val client = SafeHttp.newClientBuilder(
            addressFilter = allowFirstHost,
            dns = loopbackDns(),
        ).build()
        server.enqueue(
            MockResponse()
                .setResponseCode(302)
                .setHeader("Location", "http://169.254.169.254/latest/meta-data"),
        )

        assertThrows(IOException::class.java) {
            get(client, "http://allowed.test:${server.port}/start")
        }
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `follows allowed redirect and strips Authorization on cross-origin hop`() {
        val client = SafeHttp.newClientBuilder(
            addressFilter = permissiveFilter(),
            dns = loopbackDns(),
        ).build()
        server.enqueue(
            MockResponse()
                .setResponseCode(302)
                .setHeader("Location", "http://other.test:${server.port}/final"),
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody("ok"))

        val code = get(client, "http://first.test:${server.port}/start") {
            header("Authorization", "Bearer ghp_secret")
        }

        assertEquals(200, code)
        val first = server.takeRequest()
        val second = server.takeRequest()
        assertEquals("/start", first.path)
        assertEquals("Bearer ghp_secret", first.getHeader("Authorization"))
        assertEquals("/final", second.path)
        assertNull(second.getHeader("Authorization"))
    }

    @Test
    fun `rejects responses larger than the configured limit`() {
        val client = SafeHttp.newClientBuilder(
            addressFilter = permissiveFilter(),
            dns = loopbackDns(),
            maxResponseBytes = 16,
        ).build()

        server.enqueue(MockResponse().setBody("x".repeat(17)))
        assertThrows(IOException::class.java) {
            get(client, "http://allowed.test:${server.port}/large")
        }

        server.enqueue(MockResponse().setChunkedBody("x".repeat(100), 10))
        val error = assertThrows(IOException::class.java) {
            client.newCall(Request.Builder().url("http://allowed.test:${server.port}/stream").build())
                .execute()
                .use { response -> response.body?.string() }
        }
        assertNotNull(error)
    }

    @Test
    fun `accepts a response exactly at the configured limit`() {
        val client = SafeHttp.newClientBuilder(
            addressFilter = permissiveFilter(),
            dns = loopbackDns(),
            maxResponseBytes = 16,
        ).build()
        server.enqueue(MockResponse().setBody("x".repeat(16)))

        val body = client.newCall(Request.Builder().url("http://allowed.test:${server.port}/exact").build())
            .execute()
            .use { response -> response.body?.string() }

        assertEquals("x".repeat(16), body)
    }

    @Test
    fun `stops after the maximum number of redirects`() {
        val client = SafeHttp.newClientBuilder(
            addressFilter = permissiveFilter(),
            dns = loopbackDns(),
            maxRedirects = 2,
        ).build()
        repeat(3) {
            server.enqueue(
                MockResponse()
                    .setResponseCode(302)
                    .setHeader("Location", "http://allowed.test:${server.port}/loop"),
            )
        }

        val error = assertThrows(IOException::class.java) {
            get(client, "http://allowed.test:${server.port}/loop")
        }

        assertTrue(error.message.orEmpty().contains("redirect", ignoreCase = true))
        assertEquals(3, server.requestCount)
    }
}
