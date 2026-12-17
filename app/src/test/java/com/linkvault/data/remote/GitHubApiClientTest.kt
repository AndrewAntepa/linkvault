package com.linkvault.data.remote

import com.linkvault.testutil.FakeSettingsRepository
import java.io.IOException
import java.util.Base64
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

class GitHubApiClientTest {

    private lateinit var server: MockWebServer
    private val httpClient = OkHttpClient()
    private val settings = FakeSettingsRepository()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun client() = GitHubApiClient(
        httpClient = httpClient,
        settingsRepository = settings,
        baseUrl = server.url("/").toString(),
    )

    @Test
    fun `getRepository parses fields and calls repository endpoint`() = runTest {
        server.enqueue(
            jsonResponse(
                """
                {
                  "name": "okhttp",
                  "full_name": "square/okhttp",
                  "description": "Square's meticulous HTTP client",
                  "language": "Kotlin",
                  "stargazers_count": 45678,
                  "topics": ["android", "http"],
                  "pushed_at": "2026-01-02T03:04:05Z",
                  "owner": {"login": "square"}
                }
                """.trimIndent(),
            ),
        )

        val repo = client().getRepository("square", "okhttp")

        val request = server.takeRequest()
        assertEquals("/repos/square/okhttp", request.path)
        assertNull(request.getHeader("Authorization"))
        assertEquals("application/vnd.github+json", request.getHeader("Accept"))
        assertEquals("LinkVault", request.getHeader("User-Agent"))
        assertEquals("square/okhttp", repo.fullName)
        assertEquals("square", repo.owner)
        assertEquals("Square's meticulous HTTP client", repo.description)
        assertEquals("Kotlin", repo.language)
        assertEquals(45678, repo.stars)
        assertEquals(listOf("android", "http"), repo.topics)
        assertEquals("2026-01-02T03:04:05Z", repo.pushedAt)
    }

    @Test
    fun `sends bearer token when configured`() = runTest {
        settings.token.value = "ghp_secret"
        server.enqueue(jsonResponse("""{"name":"okhttp","full_name":"square/okhttp"}"""))

        client().getRepository("square", "okhttp")

        assertEquals("Bearer ghp_secret", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `getLatestReleaseTag returns tag and tolerates 404`() = runTest {
        server.enqueue(jsonResponse("""{"tag_name":"v4.12.0","name":"OkHttp 4.12.0"}"""))
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"message":"Not Found"}"""))

        assertEquals("v4.12.0", client().getLatestReleaseTag("square", "okhttp"))
        assertEquals("/repos/square/okhttp/releases/latest", server.takeRequest().path)
        assertNull(client().getLatestReleaseTag("square", "okhttp"))
    }

    @Test
    fun `getReadme decodes base64 content and tolerates 404`() = runTest {
        val markdown = "# OkHttp\n\nHTTP client for JVM and Android.\n"
        val encoded = Base64.getMimeEncoder().encodeToString(markdown.toByteArray(Charsets.UTF_8))
        server.enqueue(jsonResponse("""{"content":"$encoded","encoding":"base64"}"""))
        server.enqueue(MockResponse().setResponseCode(404))

        val client = client()
        assertEquals(markdown, client.getReadme("square", "okhttp"))
        assertEquals("/repos/square/okhttp/readme", server.takeRequest().path)
        assertNull(client.getReadme("square", "okhttp"))
    }

    @Test
    fun `non-success response throws IOException`() = runTest {
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"message":"rate limited"}"""))

        val error = runCatching { client().getRepository("square", "okhttp") }.exceptionOrNull()

        assertTrue(error is IOException)
    }

    private fun jsonResponse(body: String): MockResponse = MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "application/json")
        .setBody(body)
}
