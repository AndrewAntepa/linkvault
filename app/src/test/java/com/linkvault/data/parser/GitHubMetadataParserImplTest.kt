package com.linkvault.data.parser

import com.linkvault.data.remote.GitHubApi
import com.linkvault.data.remote.GitHubRepository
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

    @Test
    fun `maps repository release and readme into metadata`() = runTest {
        val api = FakeGitHubApi(
            repository = GitHubRepository(
                fullName = "square/okhttp",
                name = "okhttp",
                owner = "square",
                description = "HTTP client",
                language = "Kotlin",
                stars = 12345,
                topics = listOf("android", "http", "android"),
                pushedAt = "2026-01-02T03:04:05Z",
            ),
            release = "v4.12.0",
            readme = "# OkHttp",
        )

        val metadata = GitHubMetadataParserImpl(api).parse("square", "okhttp")

        assertEquals("square/okhttp", metadata.title)
        assertEquals("HTTP client", metadata.description)
        assertEquals("github.com", metadata.domain)
        assertEquals("square", metadata.repoOwner)
        assertEquals("okhttp", metadata.repoName)
        assertEquals(12345, metadata.stars)
        assertEquals("Kotlin", metadata.language)
        assertEquals(listOf("android", "http"), metadata.topics)
        assertEquals("2026-01-02T03:04:05Z", metadata.pushedAt)
        assertEquals("v4.12.0", metadata.latestRelease)
        assertEquals("# OkHttp", metadata.readmeMarkdown)
    }

    @Test
    fun `falls back to owner and repo when full name is absent`() = runTest {
        val api = FakeGitHubApi(
            repository = GitHubRepository(
                fullName = null,
                name = null,
                owner = null,
                description = "   ",
                language = null,
                stars = null,
                topics = emptyList(),
                pushedAt = null,
            ),
        )

        val metadata = GitHubMetadataParserImpl(api).parse("square", "okhttp")

        assertEquals("square/okhttp", metadata.title)
        assertNull(metadata.description)
        assertEquals("square", metadata.repoOwner)
        assertEquals("okhttp", metadata.repoName)
    }

    @Test
    fun `tolerates failures when fetching release and readme`() = runTest {
        val api = FakeGitHubApi(
            repository = GitHubRepository(
                fullName = "square/okhttp",
                name = "okhttp",
                owner = "square",
                description = "HTTP client",
                language = "Kotlin",
                stars = 1,
                topics = emptyList(),
                pushedAt = null,
            ),
            releaseError = IOException("no releases"),
            readmeError = IOException("no readme"),
        )

        val metadata = GitHubMetadataParserImpl(api).parse("square", "okhttp")

        assertEquals("square/okhttp", metadata.title)
        assertNull(metadata.latestRelease)
        assertNull(metadata.readmeMarkdown)
    }

    @Test
    fun `propagates repository fetch failure`() = runTest {
        val api = FakeGitHubApi(repoError = IOException("rate limited"))

        val error = runCatching { GitHubMetadataParserImpl(api).parse("square", "okhttp") }.exceptionOrNull()

        assertTrue(error is IOException)
    }
}
