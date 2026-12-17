package com.linkvault.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkFilterTest {

    private val kotlinTag = Tag(id = 1L, name = "kotlin")
    private val link = LinkItem(
        id = 1L,
        url = "https://github.com/square/okhttp",
        title = "OkHttp",
        type = ResourceType.GITHUB_REPO,
        status = ReadingStatus.READING,
        isFavorite = true,
        notes = "HTTP client for Android",
        domain = "github.com",
        collectionId = 5L,
        tags = listOf(kotlinTag),
        summary = "HTTP-клиент для Android",
    )

    @Test
    fun `empty filter matches any link`() {
        assertTrue(LinkFilter().matches(link))
        assertFalse(LinkFilter().isActive)
    }

    @Test
    fun `query matches title url notes tags and domain case-insensitively`() {
        assertTrue(LinkFilter(query = "okhttp").matches(link))
        assertTrue(LinkFilter(query = "SQUARE").matches(link))
        assertTrue(LinkFilter(query = "android").matches(link))
        assertTrue(LinkFilter(query = "KOT").matches(link))
        assertTrue(LinkFilter(query = "github.com").matches(link))
        assertTrue(LinkFilter(query = "клиент").matches(link))
        assertFalse(LinkFilter(query = "retrofit").matches(link))
        assertTrue(LinkFilter(query = "  okhttp  ").isActive)
    }

    @Test
    fun `filters by type status favorite tag and collection`() {
        assertTrue(LinkFilter(type = ResourceType.GITHUB_REPO).matches(link))
        assertFalse(LinkFilter(type = ResourceType.ARTICLE).matches(link))

        assertTrue(LinkFilter(status = ReadingStatus.READING).matches(link))
        assertFalse(LinkFilter(status = ReadingStatus.ARCHIVED).matches(link))

        assertTrue(LinkFilter(favoriteOnly = true).matches(link))
        assertFalse(LinkFilter(favoriteOnly = true).matches(link.copy(isFavorite = false)))

        assertTrue(LinkFilter(tagId = 1L).matches(link))
        assertFalse(LinkFilter(tagId = 2L).matches(link))

        assertTrue(LinkFilter(collectionId = 5L).matches(link))
        assertFalse(LinkFilter(collectionId = 6L).matches(link))
    }

    @Test
    fun `all active criteria are combined with and`() {
        assertTrue(
            LinkFilter(
                query = "okhttp",
                type = ResourceType.GITHUB_REPO,
                status = ReadingStatus.READING,
                favoriteOnly = true,
                tagId = 1L,
                collectionId = 5L,
            ).matches(link),
        )
        assertFalse(
            LinkFilter(
                query = "okhttp",
                type = ResourceType.GITHUB_REPO,
                status = ReadingStatus.ARCHIVED,
            ).matches(link),
        )
        assertFalse(
            LinkFilter(
                query = "okhttp",
                favoriteOnly = true,
                collectionId = 6L,
            ).matches(link),
        )
    }
}
