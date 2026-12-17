package com.linkvault.data.parser

import com.linkvault.data.remote.GitHubApi
import com.linkvault.data.remote.GitHubRepository
import com.linkvault.domain.summary.ReadmeSummarizer
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubMetadataParserImplTest {

    private class FakeGitHubApi(
        private val repository: GitHubRepository? = null,
        private val release: String? = null,
        private val readme: String? = null,
        private val repoError: IOException? = null,
        private val releaseError: IOException? = null,
        private val readmeError: IOException? = null,
    ) : GitHubApi {
        override suspend fun getRepository(owner: String, repo: String): GitHubRepository {
            repoError?.let { throw it }
            return repository ?: error("missing fake repository")
        }

        override suspend fun getLatestReleaseTag(owner: String, repo: String): String? {
            releaseError?.let { throw it }
            return release
        }

        override suspend fun getReadme(owner: String, repo: String): String? {
            readmeError?.let { throw it }
            return readme
        }
    }

    private class FakeReadmeSummarizer(
        private val result: String? = null,
        private val error: IOException? = null,
    ) : ReadmeSummarizer {
        var calls = 0
        var lastReadme: String? = null
        var lastDescription: String? = null

        override suspend fun summarize(readmeMarkdown: String?, fallbackDescription: String?): String? {
            calls++
            lastReadme = readmeMarkdown
            lastDescription = fallbackDescription
            error?.let { throw it }
            return result
        }
    }

    private fun repository(
        fullName: String? = "square/okhttp",
        name: String? = "okhttp",
        owner: String? = "square",
        description: String? = "HTTP client",
    ) = GitHubRepository(
        fullName = fullName,
        name = name,
        owner = owner,
        description = description,
        language = "Kotlin",
        stars = 12345,
        topics = listOf("android", "http", "android"),
        pushedAt = "2026-01-02T03:04:05Z",
    )

    @Test
    fun `maps repository release readme and russian summary into metadata`() = runTest {
        val summarizer = FakeReadmeSummarizer(result = "HTTP-клиент для Android")
        val api = FakeGitHubApi(
            repository = repository(),
            release = "v4.12.0",
            readme = "# OkHttp\n\nHTTP client for Android.",
        )

        val metadata = GitHubMetadataParserImpl(api, summarizer).parse("square", "okhttp")

        assertEquals("square/okhttp", metadata.title)
        assertEquals("HTTP client", metadata.description)
        assertEquals("HTTP-клиент для Android", metadata.summary)
        assertEquals("github.com", metadata.domain)
        assertEquals("square", metadata.repoOwner)
        assertEquals("okhttp", metadata.repoName)
        assertEquals(12345, metadata.stars)
        assertEquals("Kotlin", metadata.language)
        assertEquals(listOf("android", "http"), metadata.topics)
        assertEquals("2026-01-02T03:04:05Z", metadata.pushedAt)
        assertEquals("v4.12.0", metadata.latestRelease)
        assertEquals("# OkHttp\n\nHTTP client for Android.", metadata.readmeMarkdown)
        assertEquals(1, summarizer.calls)
        assertEquals("# OkHttp\n\nHTTP client for Android.", summarizer.lastReadme)
        assertEquals("HTTP client", summarizer.lastDescription)
    }

    @Test
    fun `does not summarize when repository has no readme`() = runTest {
        val summarizer = FakeReadmeSummarizer(result = "Не должно использоваться")
        val api = FakeGitHubApi(repository = repository())

        val metadata = GitHubMetadataParserImpl(api, summarizer).parse("square", "okhttp")

        assertNull(metadata.summary)
        assertEquals(0, summarizer.calls)
    }

    @Test
    fun `falls back to owner and repo when full name is absent`() = runTest {
        val api = FakeGitHubApi(
            repository = repository(
                fullName = null,
                name = null,
                owner = null,
                description = "   ",
            ),
        )

        val metadata = GitHubMetadataParserImpl(api, FakeReadmeSummarizer()).parse("square", "okhttp")

        assertEquals("square/okhttp", metadata.title)
        assertNull(metadata.description)
        assertEquals("square", metadata.repoOwner)
        assertEquals("okhttp", metadata.repoName)
    }

    @Test
    fun `tolerates failures when fetching release and readme`() = runTest {
        val summarizer = FakeReadmeSummarizer(result = "ignored")
        val api = FakeGitHubApi(
            repository = repository(),
            releaseError = IOException("no releases"),
            readmeError = IOException("no readme"),
        )

        val metadata = GitHubMetadataParserImpl(api, summarizer).parse("square", "okhttp")

        assertEquals("square/okhttp", metadata.title)
        assertNull(metadata.latestRelease)
        assertNull(metadata.readmeMarkdown)
        assertNull(metadata.summary)
        assertEquals(0, summarizer.calls)
    }

    @Test
    fun `keeps readme when summary generation fails`() = runTest {
        val api = FakeGitHubApi(
            repository = repository(),
            readme = "# OkHttp\n\nHTTP client for Android.",
        )
        val summarizer = FakeReadmeSummarizer(error = IOException("translator unavailable"))

        val metadata = GitHubMetadataParserImpl(api, summarizer).parse("square", "okhttp")

        assertEquals("HTTP client", metadata.description)
        assertNull(metadata.summary)
        assertEquals("# OkHttp\n\nHTTP client for Android.", metadata.readmeMarkdown)
    }

    @Test
    fun `propagates repository fetch failure`() = runTest {
        val api = FakeGitHubApi(repoError = IOException("rate limited"))

        val error = runCatching {
            GitHubMetadataParserImpl(api, FakeReadmeSummarizer()).parse("square", "okhttp")
        }.exceptionOrNull()

        assertTrue(error is IOException)
    }
}
