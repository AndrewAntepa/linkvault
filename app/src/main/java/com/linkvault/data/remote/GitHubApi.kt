package com.linkvault.data.remote

interface GitHubApi {

    /** Throws [java.io.IOException] if the repository cannot be fetched. */
    suspend fun getRepository(owner: String, repo: String): GitHubRepository

    /** Returns the latest release tag, or `null` if the repository has no releases. */
    suspend fun getLatestReleaseTag(owner: String, repo: String): String?

    /** Returns the README markdown, or `null` if the repository has no README. */
    suspend fun getReadme(owner: String, repo: String): String?
}
