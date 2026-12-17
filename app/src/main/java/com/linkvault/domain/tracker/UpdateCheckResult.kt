package com.linkvault.domain.tracker

/** Summary of a single update check run across all saved GitHub repositories. */
data class UpdateCheckResult(
    val checked: Int = 0,
    val updatesFound: Int = 0,
    val failed: Int = 0,
)
