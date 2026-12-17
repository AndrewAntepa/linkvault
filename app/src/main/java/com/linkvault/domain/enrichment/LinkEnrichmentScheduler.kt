package com.linkvault.domain.enrichment

/**
 * Enqueues background metadata enrichment for a saved link.
 * Scheduling must be cheap and safe to call while the app is offline.
 */
interface LinkEnrichmentScheduler {
    fun schedule(linkId: Long)
}
