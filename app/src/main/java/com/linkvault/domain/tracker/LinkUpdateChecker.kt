package com.linkvault.domain.tracker

/**
 * Checks saved GitHub repositories for new releases or fresh pushes and
 * flags the corresponding links with `hasUpdates`.
 */
interface LinkUpdateChecker {
    suspend fun checkForUpdates(): UpdateCheckResult
}
