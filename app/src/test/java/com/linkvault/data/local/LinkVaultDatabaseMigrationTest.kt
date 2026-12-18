package com.linkvault.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.linkvault.data.local.LinkVaultDatabase.Companion.MIGRATION_1_2
import com.linkvault.data.local.LinkVaultDatabase.Companion.MIGRATION_2_3
import com.linkvault.data.local.LinkVaultDatabase.Companion.MIGRATION_3_4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LinkVaultDatabaseMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        LinkVaultDatabase::class.java,
        emptyList(),
        AbsolutePathSupportSQLiteOpenHelperFactory(),
    )

    /**
     * AndroidX sqlite 2.6.1 compares the helper database name with the absolute
     * database path by splitting on '/', which fails on Windows paths.
     * Returning the absolute path from the wrapped helper keeps both values
     * identical on every platform while delegating all real work to the
     * framework helper.
     */
    private class AbsolutePathSupportSQLiteOpenHelperFactory(
        private val delegate: SupportSQLiteOpenHelper.Factory = FrameworkSQLiteOpenHelperFactory(),
    ) : SupportSQLiteOpenHelper.Factory {
        override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
            val databasePath = configuration.context.getDatabasePath(configuration.name).absolutePath
            val helper = delegate.create(configuration)
            return object : SupportSQLiteOpenHelper by helper {
                override val databaseName: String get() = databasePath
            }
        }
    }

    private val databaseName = "migration-test.db"

    private fun insertBaseData(db: SupportSQLiteDatabase) {
        db.execSQL("INSERT INTO collections (id, name) VALUES (?, ?)", arrayOf(10L, "Kotlin"))
        db.execSQL("INSERT INTO collections (id, name) VALUES (?, ?)", arrayOf(11L, "Reading"))
        db.execSQL("INSERT INTO tags (id, name) VALUES (?, ?)", arrayOf(20L, "coroutines"))
        db.execSQL("INSERT INTO tags (id, name) VALUES (?, ?)", arrayOf(21L, "android"))
        db.execSQL(
            """
            INSERT INTO links
                (id, url, title, type, status, isFavorite, notes, domain, collectionId, createdAt, updatedAt)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            arrayOf(
                100L,
                "https://github.com/example/repo",
                "Saved Link",
                "GITHUB_REPO",
                "READING",
                1,
                "my notes",
                "github.com",
                10L,
                1_000L,
                2_000L,
            ),
        )
        db.execSQL(
            """
            INSERT INTO links
                (id, url, title, type, status, isFavorite, notes, domain, collectionId, createdAt, updatedAt)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            arrayOf(
                101L,
                "https://example.com/article",
                "Unfiled Article",
                "ARTICLE",
                "UNREAD",
                0,
                "",
                "example.com",
                null,
                3_000L,
                4_000L,
            ),
        )
        db.execSQL("INSERT INTO link_tags (linkId, tagId) VALUES (?, ?)", arrayOf(100L, 20L))
        db.execSQL("INSERT INTO link_tags (linkId, tagId) VALUES (?, ?)", arrayOf(100L, 21L))
    }

    private fun insertV2Data(db: SupportSQLiteDatabase) {
        insertBaseData(db)
        db.execSQL(
            """
            UPDATE links
            SET description = ?, faviconUrl = ?, repoOwner = ?, repoName = ?, stars = ?,
                language = ?, topics = ?, pushedAt = ?, latestRelease = ?, readmeMarkdown = ?,
                metadataUpdatedAt = ?
            WHERE id = 100
            """.trimIndent(),
            arrayOf(
                "Repo description",
                "https://github.com/favicon.ico",
                "example",
                "repo",
                123,
                "Kotlin",
                "android,kotlin",
                "2026-01-02T03:04:05Z",
                "v1.2.3",
                "# README",
                5_000L,
            ),
        )
    }

    private fun insertV3Data(db: SupportSQLiteDatabase) {
        insertV2Data(db)
        db.execSQL("UPDATE links SET hasUpdates = ? WHERE id = 100", arrayOf(1))
    }

    private inline fun <T> SupportSQLiteDatabase.withCursor(
        sql: String,
        vararg args: Any?,
        block: (android.database.Cursor) -> T,
    ): T {
        val cursor = query(sql, args)
        return try {
            block(cursor)
        } finally {
            cursor.close()
        }
    }

    private fun SupportSQLiteDatabase.assertBaseDataPreserved() {
        withCursor(
            "SELECT id, url, title, type, status, isFavorite, notes, domain, collectionId, createdAt, updatedAt FROM links WHERE id = 100",
        ) { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(100L, cursor.getLong(cursor.getColumnIndexOrThrow("id")))
            assertEquals("https://github.com/example/repo", cursor.getString(cursor.getColumnIndexOrThrow("url")))
            assertEquals("Saved Link", cursor.getString(cursor.getColumnIndexOrThrow("title")))
            assertEquals("GITHUB_REPO", cursor.getString(cursor.getColumnIndexOrThrow("type")))
            assertEquals("READING", cursor.getString(cursor.getColumnIndexOrThrow("status")))
            assertEquals(1L, cursor.getLong(cursor.getColumnIndexOrThrow("isFavorite")))
            assertEquals("my notes", cursor.getString(cursor.getColumnIndexOrThrow("notes")))
            assertEquals("github.com", cursor.getString(cursor.getColumnIndexOrThrow("domain")))
            assertEquals(10L, cursor.getLong(cursor.getColumnIndexOrThrow("collectionId")))
            assertEquals(1_000L, cursor.getLong(cursor.getColumnIndexOrThrow("createdAt")))
            assertEquals(2_000L, cursor.getLong(cursor.getColumnIndexOrThrow("updatedAt")))
        }
        withCursor("SELECT collectionId FROM links WHERE id = 101") { cursor ->
            assertTrue(cursor.moveToFirst())
            assertTrue(cursor.isNull(cursor.getColumnIndexOrThrow("collectionId")))
        }
        withCursor("SELECT COUNT(*) FROM links") { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(2L, cursor.getLong(0))
        }
        withCursor("SELECT id, name FROM collections ORDER BY id") { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(10L, cursor.getLong(0))
            assertEquals("Kotlin", cursor.getString(1))
            assertTrue(cursor.moveToNext())
            assertEquals(11L, cursor.getLong(0))
            assertEquals("Reading", cursor.getString(1))
            assertFalse(cursor.moveToNext())
        }
        withCursor("SELECT id, name FROM tags ORDER BY id") { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(20L, cursor.getLong(0))
            assertEquals("coroutines", cursor.getString(1))
            assertTrue(cursor.moveToNext())
            assertEquals(21L, cursor.getLong(0))
            assertEquals("android", cursor.getString(1))
            assertFalse(cursor.moveToNext())
        }
        withCursor("SELECT linkId, tagId FROM link_tags ORDER BY tagId") { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(100L, cursor.getLong(0))
            assertEquals(20L, cursor.getLong(1))
            assertTrue(cursor.moveToNext())
            assertEquals(100L, cursor.getLong(0))
            assertEquals(21L, cursor.getLong(1))
            assertFalse(cursor.moveToNext())
        }
    }

    private fun SupportSQLiteDatabase.assertV2Columns() {
        withCursor(
            """
            SELECT description, faviconUrl, repoOwner, repoName, stars, language, topics,
                   pushedAt, latestRelease, readmeMarkdown, metadataUpdatedAt
            FROM links WHERE id = 100
            """.trimIndent(),
        ) { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Repo description", cursor.getString(cursor.getColumnIndexOrThrow("description")))
            assertEquals("https://github.com/favicon.ico", cursor.getString(cursor.getColumnIndexOrThrow("faviconUrl")))
            assertEquals("example", cursor.getString(cursor.getColumnIndexOrThrow("repoOwner")))
            assertEquals("repo", cursor.getString(cursor.getColumnIndexOrThrow("repoName")))
            assertEquals(123L, cursor.getLong(cursor.getColumnIndexOrThrow("stars")))
            assertEquals("Kotlin", cursor.getString(cursor.getColumnIndexOrThrow("language")))
            assertEquals("android,kotlin", cursor.getString(cursor.getColumnIndexOrThrow("topics")))
            assertEquals("2026-01-02T03:04:05Z", cursor.getString(cursor.getColumnIndexOrThrow("pushedAt")))
            assertEquals("v1.2.3", cursor.getString(cursor.getColumnIndexOrThrow("latestRelease")))
            assertEquals("# README", cursor.getString(cursor.getColumnIndexOrThrow("readmeMarkdown")))
            assertEquals(5_000L, cursor.getLong(cursor.getColumnIndexOrThrow("metadataUpdatedAt")))
        }
    }

    private fun SupportSQLiteDatabase.assertV1DefaultsForV2Columns() {
        withCursor(
            """
            SELECT description, faviconUrl, repoOwner, repoName, stars, language, topics,
                   pushedAt, latestRelease, readmeMarkdown, metadataUpdatedAt
            FROM links WHERE id = 100
            """.trimIndent(),
        ) { cursor ->
            assertTrue(cursor.moveToFirst())
            listOf(
                "description", "faviconUrl", "repoOwner", "repoName", "stars", "language",
                "pushedAt", "latestRelease", "readmeMarkdown", "metadataUpdatedAt",
            ).forEach { column ->
                assertTrue("expected $column to be NULL", cursor.isNull(cursor.getColumnIndexOrThrow(column)))
            }
            assertEquals("", cursor.getString(cursor.getColumnIndexOrThrow("topics")))
        }
    }

    @Test
    fun `migration 1 to 2 preserves data and adds metadata columns with defaults`() {
        helper.createDatabase(databaseName, 1).apply {
            insertBaseData(this)
            close()
        }

        val migrated = helper.runMigrationsAndValidate(databaseName, 2, true, MIGRATION_1_2)
        try {
            migrated.assertBaseDataPreserved()
            migrated.assertV1DefaultsForV2Columns()
        } finally {
            migrated.close()
        }
    }

    @Test
    fun `migration 2 to 3 preserves data and defaults hasUpdates to zero`() {
        helper.createDatabase(databaseName, 2).apply {
            insertV2Data(this)
            close()
        }

        val migrated = helper.runMigrationsAndValidate(databaseName, 3, true, MIGRATION_2_3)
        try {
            migrated.assertBaseDataPreserved()
            migrated.assertV2Columns()
            migrated.withCursor("SELECT hasUpdates FROM links WHERE id = 100") { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0L, cursor.getLong(cursor.getColumnIndexOrThrow("hasUpdates")))
            }
        } finally {
            migrated.close()
        }
    }

    @Test
    fun `migration 3 to 4 preserves data and adds nullable summary`() {
        helper.createDatabase(databaseName, 3).apply {
            insertV3Data(this)
            close()
        }

        val migrated = helper.runMigrationsAndValidate(databaseName, 4, true, MIGRATION_3_4)
        try {
            migrated.assertBaseDataPreserved()
            migrated.assertV2Columns()
            migrated.withCursor("SELECT hasUpdates, summary FROM links WHERE id = 100") { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1L, cursor.getLong(cursor.getColumnIndexOrThrow("hasUpdates")))
                assertTrue(cursor.isNull(cursor.getColumnIndexOrThrow("summary")))
            }
        } finally {
            migrated.close()
        }
    }

    @Test
    fun `full migration from 1 to 4 preserves all data and fills defaults`() {
        helper.createDatabase(databaseName, 1).apply {
            insertBaseData(this)
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            databaseName,
            4,
            true,
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
        )
        try {
            migrated.assertBaseDataPreserved()
            migrated.assertV1DefaultsForV2Columns()
            migrated.withCursor("SELECT hasUpdates, summary FROM links WHERE id = 100") { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0L, cursor.getLong(cursor.getColumnIndexOrThrow("hasUpdates")))
                assertTrue(cursor.isNull(cursor.getColumnIndexOrThrow("summary")))
            }
        } finally {
            migrated.close()
        }
    }
}
