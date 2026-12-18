package com.linkvault.data.backup

import com.linkvault.data.local.entity.LinkEntity
import com.linkvault.data.local.entity.LinkWithTags
import com.linkvault.data.local.entity.TagEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    private fun fullLinkRow() = LinkWithTags(
        link = LinkEntity(
            id = 7L,
            url = "https://github.com/square/okhttp",
            title = "square/okhttp",
            type = "GITHUB_REPO",
            status = "READING",
            isFavorite = true,
            notes = "Great client — заметка",
            domain = "github.com",
            collectionId = 3L,
            createdAt = 100L,
            updatedAt = 200L,
            description = "HTTP client",
            faviconUrl = "https://github.com/favicon.ico",
            repoOwner = "square",
            repoName = "okhttp",
            stars = 12345,
            language = "Kotlin",
            topics = """["android","http","kotlin"]""",
            pushedAt = "2026-01-02T03:04:05Z",
            latestRelease = "v4.12.0",
            readmeMarkdown = "# OkHttp\n\n```kotlin\nval x = 1\n```",
            summary = "HTTP-клиент для Android и JVM",
            metadataUpdatedAt = 300L,
            hasUpdates = true,
        ),
        tags = listOf(TagEntity(id = 1L, name = "http"), TagEntity(id = 2L, name = "kotlin")),
    )

    @Test
    fun `maps link row with tags and topics to backup dto`() {
        val dto = BackupCodec.linkToDto(fullLinkRow())

        assertEquals(7L, dto.id)
        assertEquals("https://github.com/square/okhttp", dto.url)
        assertEquals("GITHUB_REPO", dto.type)
        assertEquals("READING", dto.status)
        assertTrue(dto.isFavorite)
        assertEquals("Great client — заметка", dto.notes)
        assertEquals(3L, dto.collectionId)
        assertEquals(listOf("http", "kotlin"), dto.tags)
        assertEquals(listOf("android", "http", "kotlin"), dto.topics)
        assertEquals("v4.12.0", dto.latestRelease)
        assertEquals("HTTP-клиент для Android и JVM", dto.summary)
        assertEquals(300L, dto.metadataUpdatedAt)
        assertTrue(dto.hasUpdates)
    }

    @Test
    fun `encode and decode roundtrip preserves unicode and markdown`() {
        val backup = BackupDto(
            version = BACKUP_VERSION,
            exportedAt = 1234L,
            collections = listOf(BackupCollectionDto(id = 3L, name = "Чтение")),
            tags = listOf("http", "kotlin"),
            links = listOf(BackupCodec.linkToDto(fullLinkRow())),
        )

        val decoded = BackupCodec.decode(BackupCodec.encode(backup))

        assertEquals(backup, decoded)
    }

    @Test
    fun `maps dto back to entity with remapped collection`() {
        val dto = BackupCodec.linkToDto(fullLinkRow())
        val entity = BackupCodec.linkToEntity(dto, collectionId = 42L)

        assertEquals(0L, entity.id)
        assertEquals("https://github.com/square/okhttp", entity.url)
        assertEquals(42L, entity.collectionId)
        assertEquals("""["android","http","kotlin"]""", entity.topics)
        assertEquals(dto.readmeMarkdown, entity.readmeMarkdown)
        assertEquals("HTTP-клиент для Android и JVM", entity.summary)
        assertTrue(entity.hasUpdates)
    }

    @Test
    fun `decode accepts minimal backup and ignores unknown fields`() {
        val decoded = BackupCodec.decode(
            """{"version":1,"futureField":true,"links":[{"url":"https://example.com","unknown":1}]}""",
        )

        assertEquals(1, decoded.links.size)
        assertEquals("https://example.com", decoded.links.single().url)
        assertEquals("UNREAD", decoded.links.single().status)
        assertNull(decoded.links.single().description)
        assertNull(decoded.links.single().summary)
        assertTrue(decoded.collections.isEmpty())
    }

    @Test
    fun `decode rejects malformed json`() {
        val error = runCatching { BackupCodec.decode("{not json") }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test
    fun `decode rejects unsupported future version`() {
        val error = runCatching { BackupCodec.decode("""{"version":99}""") }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertTrue(error?.message.orEmpty().contains("version"))
    }

    @Test
    fun `secrets are never exported and unknown secret fields are dropped on import`() {
        val secret = "ghp_should_never_leak"
        val backup = BackupDto(
            version = BACKUP_VERSION,
            exportedAt = 1234L,
            links = listOf(BackupCodec.linkToDto(fullLinkRow())),
        )
        val exported = BackupCodec.encode(backup)
        assertFalse(exported.contains("ghp"))
        assertFalse(exported.contains("githubToken", ignoreCase = true))
        assertFalse(exported.contains("token", ignoreCase = true))

        val decoded = BackupCodec.decode(
            """
            {
              "version": 1,
              "githubToken": "$secret",
              "token": "$secret",
              "links": [{"url": "https://example.com", "githubToken": "$secret"}]
            }
            """.trimIndent(),
        )
        assertEquals(1, decoded.links.size)
        assertFalse(BackupCodec.encode(decoded).contains(secret))
    }
}
