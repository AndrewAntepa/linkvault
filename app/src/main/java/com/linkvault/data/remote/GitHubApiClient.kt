package com.linkvault.data.remote

import com.linkvault.domain.repository.SettingsRepository
import java.io.IOException
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

class GitHubApiClient(
    private val httpClient: OkHttpClient,
    private val settingsRepository: SettingsRepository,
    baseUrl: String = DEFAULT_BASE_URL,
) : GitHubApi {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }
    private val baseHttpUrl: HttpUrl = baseUrl.trimEnd('/').toHttpUrl()

    override suspend fun getRepository(owner: String, repo: String): GitHubRepository {
        val body = execute(newRequest("repos", owner, repo))
            ?: throw IOException("Repository $owner/$repo not found")
        val dto = json.decodeFromString<GitHubRepoDto>(body)
        return GitHubRepository(
            fullName = dto.fullName,
            name = dto.name,
            owner = dto.owner?.login,
            description = dto.description,
            language = dto.language,
            stars = dto.stars,
            topics = dto.topics,
            pushedAt = dto.pushedAt,
        )
    }

    override suspend fun getLatestReleaseTag(owner: String, repo: String): String? {
        val body = execute(newRequest("repos", owner, repo, "releases", "latest"), tolerateNotFound = true)
            ?: return null
        val dto = json.decodeFromString<GitHubReleaseDto>(body)
        return dto.tagName?.takeIf { it.isNotBlank() } ?: dto.name?.takeIf { it.isNotBlank() }
    }

    override suspend fun getReadme(owner: String, repo: String): String? {
        val body = execute(newRequest("repos", owner, repo, "readme"), tolerateNotFound = true)
            ?: return null
        val dto = json.decodeFromString<GitHubReadmeDto>(body)
        val content = dto.content ?: return null
        val decoded = if (dto.encoding.equals("base64", ignoreCase = true)) {
            runCatching { String(Base64.getMimeDecoder().decode(content), Charsets.UTF_8) }.getOrNull()
        } else {
            content
        }
        return decoded?.take(MAX_README_CHARS)?.takeIf { it.isNotBlank() }
    }

    private suspend fun newRequest(vararg pathSegments: String): Request {
        val url = baseHttpUrl.newBuilder().apply {
            pathSegments.forEach { addPathSegment(it) }
        }.build()

        val token = settingsRepository.githubToken.first().takeIf { it.isNotBlank() }
        return Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", GITHUB_API_VERSION)
            .header("User-Agent", USER_AGENT)
            .apply { token?.let { header("Authorization", "Bearer $it") } }
            .build()
    }

    private suspend fun execute(request: Request, tolerateNotFound: Boolean = false): String? =
        withContext(Dispatchers.IO) {
            httpClient.newCall(request).execute().use { response ->
                if (response.code == 404 && tolerateNotFound) return@use null
                if (!response.isSuccessful) {
                    throw IOException("GitHub API request failed with HTTP ${response.code}: ${request.url}")
                }
                response.body?.string() ?: throw IOException("Empty GitHub API response for ${request.url}")
            }
        }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.github.com"
        const val USER_AGENT = "LinkVault"
        const val GITHUB_API_VERSION = "2022-11-28"
        private const val MAX_README_CHARS = 256 * 1024
    }
}
