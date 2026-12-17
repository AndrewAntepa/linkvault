package com.linkvault.domain.util

import com.linkvault.domain.model.ResourceType
import org.junit.Assert.assertEquals
import org.junit.Test

class ResourceTypeDetectorTest {

    @Test
    fun `detects github repositories`() {
        assertEquals(ResourceType.GITHUB_REPO, ResourceTypeDetector.detect("https://github.com/square/okhttp"))
        assertEquals(ResourceType.GITHUB_REPO, ResourceTypeDetector.detect("https://www.github.com/square/okhttp"))
    }

    @Test
    fun `detects video hosts`() {
        assertEquals(ResourceType.VIDEO, ResourceTypeDetector.detect("https://youtu.be/abc123"))
        assertEquals(ResourceType.VIDEO, ResourceTypeDetector.detect("https://www.youtube.com/watch?v=abc123"))
        assertEquals(ResourceType.VIDEO, ResourceTypeDetector.detect("https://vimeo.com/12345"))
    }

    @Test
    fun `detects documentation pages`() {
        assertEquals(ResourceType.DOCS, ResourceTypeDetector.detect("https://developer.android.com/guide"))
        assertEquals(ResourceType.DOCS, ResourceTypeDetector.detect("https://docs.github.com/en/actions"))
        assertEquals(ResourceType.DOCS, ResourceTypeDetector.detect("https://kotlinlang.readthedocs.io/en/latest/"))
        assertEquals(ResourceType.DOCS, ResourceTypeDetector.detect("https://example.com/docs/getting-started"))
    }

    @Test
    fun `defaults to article for other pages`() {
        assertEquals(ResourceType.ARTICLE, ResourceTypeDetector.detect("https://example.com/blog/post"))
        assertEquals(ResourceType.ARTICLE, ResourceTypeDetector.detect("https://medium.com/@author/story"))
    }
}
