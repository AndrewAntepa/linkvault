package com.linkvault.data.parser

import com.linkvault.domain.model.LinkMetadata
import com.linkvault.domain.parser.HtmlMetadataParser
import com.linkvault.domain.util.UrlDisplay
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup

@Singleton
class JsoupHtmlMetadataParser @Inject constructor(
    private val httpClient: OkHttpClient,
) : HtmlMetadataParser {

    override suspend fun parse(url: String): LinkMetadata = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} while fetching $url")
            }
            val body = response.body ?: throw IOException("Empty response for $url")
            val finalUrl = response.request.url
            val domain = UrlDisplay.domainOf(finalUrl.toString())
            val fallbackFavicon = finalUrl.resolve("/favicon.ico")?.toString()
                ?: "${finalUrl.scheme}://${finalUrl.host}/favicon.ico"
            val contentType = body.contentType()?.toString().orEmpty()

            if (contentType.isNotBlank() &&
                !contentType.contains("html", ignoreCase = true) &&
                !contentType.contains("xml", ignoreCase = true)
            ) {
                return@use LinkMetadata(domain = domain, faviconUrl = fallbackFavicon)
            }

            val html = response.peekBody(MAX_HTML_BYTES).string()
            val document = Jsoup.parse(html, finalUrl.toString())

            val title = firstNonBlank(
                document.selectFirst("meta[property=og:title]")?.attr("content"),
                document.selectFirst("meta[name=twitter:title]")?.attr("content"),
                document.title(),
            )?.take(MAX_TITLE_CHARS)

            val description = firstNonBlank(
                document.selectFirst("meta[property=og:description]")?.attr("content"),
                document.selectFirst("meta[name=description]")?.attr("content"),
                document.selectFirst("meta[name=twitter:description]")?.attr("content"),
            )?.take(MAX_DESCRIPTION_CHARS)

            val favicon = document.select("link[href]").firstOrNull { element ->
                val rels = element.attr("rel").lowercase().split(Regex("\\s+"))
                rels.any { it == "icon" || it == "apple-touch-icon" }
            }?.absUrl("href")?.takeIf { it.isNotBlank() } ?: fallbackFavicon

            LinkMetadata(
                title = title,
                description = description,
                faviconUrl = favicon,
                domain = domain,
            )
        }
    }

    private fun firstNonBlank(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() }?.trim()

    companion object {
        const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) LinkVault/0.1"
        private const val MAX_HTML_BYTES = 512L * 1024
        private const val MAX_TITLE_CHARS = 300
        private const val MAX_DESCRIPTION_CHARS = 1000
    }
}
