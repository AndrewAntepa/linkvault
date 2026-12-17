package com.linkvault.data.tracker

import com.linkvault.data.remote.GitHubApi
import com.linkvault.data.remote.GitHubRepository
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.ResourceType
import com.linkvault.ui.home.FakeLinkRepository
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateCheckerTest {

    private class FakeGitHubApi : GitHubApi {
        val repositories = mutableMapOf<String, GitHubRepository>()
        val releases = mutableMapOf<String, String?>()
        val failures = mutableSetOf<String>()

        override suspend fun getRepository(owner: String, repo: String): GitHubRepository {
            val key = "$owner/$repo"
            if (key in failures) throw IOException("network error")
            return repositories.getValue(key)
        }

        override suspend fun getLatestReleaseTag(owner: String, repo: String): String? {
            val key = "$owner/$repo"
            if (key in failures) throw IOException("network error")
            return releases[key]
        }

        override suspend fun getReadme(owner: String, repo: String): String? = null
    }

    private fun repository(pushedAt: String?, stars: Int = 10) = GitHubRepository(
        fullName = "square/okhttp",
        name = "okhttp",
        owner = "square",
        description = "HTTP client",
        language = "Kotlin",
        stars = stars,
        topics = listOf("android"),
        pushedAt = pushedAt,
    )

    private fun repoLink(
        id: Long = 0L,
        latestRelease: String? = "v1.0.0",
        pushedAt: String? = "2026-01-01T00:00:00Z",
        metadataUpdatedAt: Long? = 1000L,
        stars: Int = 10,
        summary: String? = null,
    ) = LinkItem(
        id = id,
        url = "https://github.com/square/okhttp",
        title = "square/okhttp",
        type = ResourceType.GITHUB_REPO,
        domain = "github.com",
        latestRelease = latestRelease,
        pushedAt = pushedAt,
        metadataUpdatedAt = metadataUpdatedAt,
        stars = stars,
        summary = summary,
    )

    @Test
    fun `flags a new release for a previously enriched repository`() = runTest {
        val links = FakeLinkRepository()
        val id = links.saveLink(repoLink())
        val api = FakeGitHubApi().apply {
            repositories["square/okhttp"] = repository("2026-01-01T00:00:00Z", stars = 99)
            releases["square/okhttp"] = "v2.0.0"
        }

        val result = GitHubUpdateChecker(links, api).checkForUpdates()

        assertEquals(1, result.checked)
        assertEquals(1, result.updatesFound)
        assertEquals(0, result.failed)
        val saved = links.links.value.single { it.id == id }
        assertTrue(saved.hasUpdates)
        assertEquals("v2.0.0", saved.latestRelease)
        assertEquals(99, saved.stars)
    }

    @Test
    fun `flags a fresh push when release is unchanged`() = runTest {
        val links = FakeLinkRepository()
        links.saveLink(repoLink())
        val api = FakeGitHubApi().apply {
            repositories["square/okhttp"] = repository("2026-02-01T00:00:00Z")
            releases["square/okhttp"] = "v1.0.0"
        }

        val result = GitHubUpdateChecker(links, api).checkForUpdates()

        assertEquals(1, result.updatesFound)
        assertTrue(links.links.value.single().hasUpdates)
    }

    @Test
    fun `does not flag unchanged repository`() = runTest {
        val links = FakeLinkRepository()
        links.saveLink(repoLink())
        val api = FakeGitHubApi().apply {
            repositories["square/okhttp"] = repository("2026-01-01T00:00:00Z")
            releases["square/okhttp"] = "v1.0.0"
        }

        val result = GitHubUpdateChecker(links, api).checkForUpdates()

        assertEquals(1, result.checked)
        assertEquals(0, result.updatesFound)
        assertFalse(links.links.value.single().hasUpdates)
    }

    @Test
    fun `first check only stores metadata without flagging updates`() = runTest {
        val links = FakeLinkRepository()
        links.saveLink(repoLink(latestRelease = null, pushedAt = null, metadataUpdatedAt = null))
        val api = FakeGitHubApi().apply {
            repositories["square/okhttp"] = repository("2026-01-01T00:00:00Z", stars = 42)
            releases["square/okhttp"] = "v1.0.0"
        }

        val result = GitHubUpdateChecker(links, api).checkForUpdates()

        assertEquals(1, result.checked)
        assertEquals(0, result.updatesFound)
        val saved = links.links.value.single()
        assertFalse(saved.hasUpdates)
        assertEquals(42, saved.stars)
        assertEquals("v1.0.0", saved.latestRelease)
    }

    @Test
    fun `keeps cached russian summary and description after check`() = runTest {
        val links = FakeLinkRepository()
        val id = links.saveLink(repoLink(summary = "HTTP-клиент для Android"))
        val api = FakeGitHubApi().apply {
            repositories["square/okhttp"] = repository("2026-01-01T00:00:00Z")
            releases["square/okhttp"] = "v1.0.0"
        }

        val result = GitHubUpdateChecker(links, api).checkForUpdates()

        assertEquals(0, result.updatesFound)
        val saved = links.links.value.single { it.id == id }
        assertEquals("HTTP-клиент для Android", saved.summary)
        assertEquals("HTTP client", saved.description)
    }

    @Test
    fun `skips non-github links and continues after a failing repository`() = runTest {
        val links = FakeLinkRepository()
        links.saveLink(
            LinkItem(
                url = "https://example.com/article",
                title = "Article",
                type = ResourceType.ARTICLE,
            ),
        )
        links.saveLink(repoLink())
        val api = FakeGitHubApi().apply { failures += "square/okhttp" }

        val result = GitHubUpdateChecker(links, api).checkForUpdates()

        assertEquals(1, result.checked)
        assertEquals(0, result.updatesFound)
        assertEquals(1, result.failed)
        assertEquals("v1.0.0", links.links.value.single { it.type == ResourceType.GITHUB_REPO }.latestRelease)
    }
}
