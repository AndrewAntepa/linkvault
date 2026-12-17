package com.linkvault.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class GitHubRepoDto(
    val name: String? = null,
    @SerialName("full_name") val fullName: String? = null,
    val description: String? = null,
    val language: String? = null,
    @SerialName("stargazers_count") val stars: Int? = null,
    val topics: List<String> = emptyList(),
    @SerialName("pushed_at") val pushedAt: String? = null,
    val owner: GitHubOwnerDto? = null,
)

@Serializable
internal data class GitHubOwnerDto(
    val login: String? = null,
)

@Serializable
internal data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String? = null,
    val name: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
)

@Serializable
internal data class GitHubReadmeDto(
    val content: String? = null,
    val encoding: String? = null,
)

/** Repository data as exposed by the GitHub API layer. */
data class GitHubRepository(
    val fullName: String?,
    val name: String?,
    val owner: String?,
    val description: String?,
    val language: String?,
    val stars: Int?,
    val topics: List<String>,
    val pushedAt: String?,
)
