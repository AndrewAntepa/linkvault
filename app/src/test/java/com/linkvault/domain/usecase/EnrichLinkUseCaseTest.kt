package com.linkvault.domain.usecase

import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.LinkMetadata
import com.linkvault.domain.model.ResourceType
import com.linkvault.domain.parser.GitHubMetadataParser
import com.linkvault.domain.parser.HtmlMetadataParser
import com.linkvault.ui.home.FakeLinkRepository
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnrichLinkUseCaseTest {

    private class RecordingHtmlParser(
        private val result: () -> LinkMetadata,
    ) : HtmlMetadataParser {
        var calls = 0
        override suspend fun parse(url: String): LinkMetadata {
            calls++
            return result()
        }
    }

    private class RecordingGitHubParser(
        private val result: () -> LinkMetadata,
    ) : GitHubMetadataParser {
        var calls = 0
        var lastOwner: String? = null
        var lastRepo: String? = null
        override suspend fun parse(owner: String, repo: String): LinkMetadata {
            calls++
            lastOwner = owner
            lastRepo = repo
            return result()
        }
    }

    private suspend fun FakeLinkRepository.seed(url: String, type: ResourceType = ResourceType.GITHUB_REPO): Long =
        saveLink(LinkItem(url = url, title = "Default", type = type))

    @Test
    fun `github repo urls use the github parser and merge metadata`() = runTest {
        val repository = FakeLinkRepository()
        val linkId = repository.seed("https://github.com/square/okhttp")
        val htmlParser = RecordingHtmlParser { error("HTML parser must not be called") }
        val gitHubParser = RecordingGitHubParser {
            LinkMetadata(
                title = "square/okhttp",
                description = "HTTP client",
                stars = 100,
                language = "Kotlin",
                topics = listOf("android"),
                latestRelease = "v4.12.0",
                readmeMarkdown = "# OkHttp",
            )
        }

        val result = EnrichLinkUseCase(repository, htmlParser, gitHubParser)(linkId)

        assertTrue(result.isSuccess)
        assertEquals(0, htmlParser.calls)
        assertEquals(1, gitHubParser.calls)
        assertEquals("square", gitHubParser.lastOwner)
        assertEquals("okhttp", gitHubParser.lastRepo)
        val saved = repository.links.value.single()
        assertEquals("square/okhttp", saved.title)
        assertEquals("HTTP client", saved.description)
        assertEquals(100, saved.stars)
        assertEquals("Kotlin", saved.language)
        assertEquals(listOf("android"), saved.topics)
        assertEquals("v4.12.0", saved.latestRelease)
        assertEquals("# OkHttp", saved.readmeMarkdown)
    }

    @Test
    fun `regular urls use the html parser`() = runTest {
        val repository = FakeLinkRepository()
        val linkId = repository.seed("https://example.com/article", ResourceType.ARTICLE)
        val htmlParser = RecordingHtmlParser {
            LinkMetadata(
                title = "Article title",
                description = "Article description",
                domain = "example.com",
            )
        }
        val gitHubParser = RecordingGitHubParser { error("GitHub parser must not be called") }

        val result = EnrichLinkUseCase(repository, htmlParser, gitHubParser)(linkId)

        assertTrue(result.isSuccess)
        assertEquals(1, htmlParser.calls)
        assertEquals(0, gitHubParser.calls)
        val saved = repository.links.value.single()
        assertEquals("Article title", saved.title)
        assertEquals("Article description", saved.description)
    }

    @Test
    fun `network failure returns failure and keeps the link`() = runTest {
        val repository = FakeLinkRepository()
        val linkId = repository.seed("https://example.com/article", ResourceType.ARTICLE)
        val htmlParser = RecordingHtmlParser { throw IOException("offline") }
        val gitHubParser = RecordingGitHubParser { error("not used") }

        val result = EnrichLinkUseCase(repository, htmlParser, gitHubParser)(linkId)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
        assertEquals(1, repository.links.value.size)
        assertEquals(linkId, repository.links.value.single().id)
        assertEquals("Default", repository.links.value.single().title)
    }

    @Test
    fun `missing link returns failure without calling parsers`() = runTest {
        val repository = FakeLinkRepository()
        val htmlParser = RecordingHtmlParser { error("not used") }
        val gitHubParser = RecordingGitHubParser { error("not used") }

        val result = EnrichLinkUseCase(repository, htmlParser, gitHubParser)(42L)

        assertTrue(result.isFailure)
        assertEquals(0, htmlParser.calls)
        assertEquals(0, gitHubParser.calls)
    }
}
