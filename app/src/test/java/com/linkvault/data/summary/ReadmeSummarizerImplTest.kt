package com.linkvault.data.summary

import com.linkvault.domain.summary.TextTranslator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadmeSummarizerImplTest {

    private class FakeTranslator(
        private val result: String? = null,
        private val error: Exception? = null,
    ) : TextTranslator {
        val requests = mutableListOf<String>()

        override suspend fun translateToRussian(text: String): String? {
            requests += text
            error?.let { throw it }
            return result
        }
    }

    @Test
    fun `translates english readme purpose to russian`() = runTest {
        val translator = FakeTranslator(result = "HTTP-клиент для Android и JVM.")
        val summarizer = ReadmeSummarizerImpl(translator)

        val summary = summarizer.summarize(
            readmeMarkdown = "# OkHttp\n\nHTTP client for Android and JVM.",
            fallbackDescription = "HTTP client",
        )

        assertEquals("HTTP-клиент для Android и JVM.", summary)
        assertEquals(listOf("HTTP client for Android and JVM."), translator.requests)
    }

    @Test
    fun `uses repository description when readme has no prose`() = runTest {
        val translator = FakeTranslator(result = "Библиотека для кеширования изображений.")
        val summarizer = ReadmeSummarizerImpl(translator)

        val summary = summarizer.summarize(
            readmeMarkdown = "# Library\n\n- one\n- two",
            fallbackDescription = "Image caching library",
        )

        assertEquals("Библиотека для кеширования изображений.", summary)
        assertEquals(listOf("Image caching library"), translator.requests)
    }

    @Test
    fun `returns russian readme text without calling translator`() = runTest {
        val translator = FakeTranslator(result = "unused")
        val summarizer = ReadmeSummarizerImpl(translator)

        val summary = summarizer.summarize(
            readmeMarkdown = "# LinkVault\n\nЛокальный менеджер ссылок для разработчика. Работает офлайн.",
            fallbackDescription = null,
        )

        assertEquals("Локальный менеджер ссылок для разработчика. Работает офлайн.", summary)
        assertEquals(emptyList<String>(), translator.requests)
    }

    @Test
    fun `returns null when translator is unavailable`() = runTest {
        val summarizer = ReadmeSummarizerImpl(FakeTranslator(error = IllegalStateException("no model")))

        val summary = summarizer.summarize("# OkHttp\n\nHTTP client for Android.", "HTTP client")

        assertNull(summary)
    }

    @Test
    fun `returns null when translator returns blank text`() = runTest {
        val summarizer = ReadmeSummarizerImpl(FakeTranslator(result = "   "))

        val summary = summarizer.summarize("# OkHttp\n\nHTTP client for Android.", "HTTP client")

        assertNull(summary)
    }

    @Test
    fun `returns null when there is no source text`() = runTest {
        val translator = FakeTranslator(result = "unused")
        val summarizer = ReadmeSummarizerImpl(translator)

        assertNull(summarizer.summarize(null, null))
        assertEquals(emptyList<String>(), translator.requests)
    }

    @Test
    fun `condenses long translation to short summary`() = runTest {
        val translator = FakeTranslator(
            result = "Первый факт о проекте. Второй факт о проекте. Третий факт о проекте.",
        )
        val summarizer = ReadmeSummarizerImpl(translator)

        val summary = summarizer.summarize("# Tool\n\nA tool for developers.", null)

        assertEquals("Первый факт о проекте. Второй факт о проекте.", summary)
    }
}
