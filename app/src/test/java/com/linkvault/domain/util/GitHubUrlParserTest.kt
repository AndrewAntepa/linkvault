package com.linkvault.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubUrlParserTest {

    @Test
    fun `parses canonical repository url`() {
        assertRepo("https://github.com/square/okhttp", "square", "okhttp")
        assertRepo("http://github.com/square/okhttp", "square", "okhttp")
        assertRepo("https://www.github.com/square/okhttp", "square", "okhttp")
    }

    @Test
    fun `parses repository url with subpath trailing slash query or hash`() {
        assertRepo("https://github.com/square/okhttp/issues/123", "square", "okhttp")
        assertRepo("https://github.com/square/okhttp/", "square", "okhttp")
        assertRepo("https://github.com/square/okhttp?tab=readme", "square", "okhttp")
        assertRepo("https://github.com/square/okhttp#readme", "square", "okhttp")
        assertRepo("https://github.com/square/okhttp.git", "square", "okhttp")
        assertRepo("https://github.com/square/okhttp.", "square", "okhttp.")
    }

    @Test
    fun `keeps dots and hyphens in names`() {
        assertRepo("https://github.com/foo-bar/my.repo-name", "foo-bar", "my.repo-name")
    }

    @Test
    fun `rejects non-repository github pages`() {
        assertNull(GitHubUrlParser.parse("https://github.com/topics/android"))
        assertNull(GitHubUrlParser.parse("https://github.com/trending"))
        assertNull(GitHubUrlParser.parse("https://github.com/orgs/square/repositories"))
        assertNull(GitHubUrlParser.parse("https://github.com/settings/profile"))
        assertNull(GitHubUrlParser.parse("https://github.com/square"))
        assertNull(GitHubUrlParser.parse("https://github.com/"))
    }

    @Test
    fun `rejects non-github urls`() {
        assertNull(GitHubUrlParser.parse("https://gitlab.com/square/okhttp"))
        assertNull(GitHubUrlParser.parse("https://example.com/square/okhttp"))
        assertNull(GitHubUrlParser.parse("https://github.com.evil.test/square/okhttp"))
    }

    private fun assertRepo(url: String, owner: String, name: String) {
        val ref = GitHubUrlParser.parse(url)
        assertEquals(GitHubRepoRef(owner = owner, name = name), ref)
    }
}
