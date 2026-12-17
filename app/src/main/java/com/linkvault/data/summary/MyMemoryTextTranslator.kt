package com.linkvault.data.summary

import com.linkvault.domain.summary.TextTranslator
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Translates short English text to Russian through the free MyMemory API.
 * The resulting summary is cached in Room, so an already enriched link keeps
 * working offline. Any network, quota or parsing failure returns `null` and
 * the original repository description stays visible.
 */
class MyMemoryTextTranslator(
    private val httpClient: OkHttpClient,
    endpoint: String = DEFAULT_ENDPOINT,
) : TextTranslator {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val endpointUrl = endpoint.toHttpUrl()

    override suspend fun translateToRussian(text: String): String? {
        val source = text.trim()
        if (source.isEmpty()) return null

        return withContext(Dispatchers.IO) {
            try {
                val url = endpointUrl.newBuilder()
                    .addQueryParameter("q", source)
                    .addQueryParameter("langpair", "en|ru")
                    .build()
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Translation failed with HTTP ${response.code}")
                    }
                    val body = response.body?.string()
                        ?: throw IOException("Empty translation response")
                    parseTranslation(body)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun parseTranslation(body: String): String? = runCatching {
        val root = json.parseToJsonElement(body).jsonObject
        val status = root["responseStatus"]?.jsonPrimitive?.intOrNull
        if (status != 200) return@runCatching null
        if (root["quotaFinished"]?.jsonPrimitive?.booleanOrNull == true) return@runCatching null
        val translated = root["responseData"]
            ?.jsonObject
            ?.get("translatedText")
            ?.jsonPrimitive
            ?.contentOrNull
            ?.trim()
        if (translated.isNullOrEmpty()) return@runCatching null
        if (translated.contains("MYMEMORY WARNING", ignoreCase = true)) return@runCatching null
        translated
    }.getOrNull()

    companion object {
        const val DEFAULT_ENDPOINT = "https://api.mymemory.translated.net/get"
        private const val USER_AGENT = "LinkVault"
    }
}
