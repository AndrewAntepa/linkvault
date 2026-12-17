package com.linkvault.data.enrichment

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.linkvault.domain.enrichment.LinkEnrichmentScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkManagerLinkEnrichmentScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : LinkEnrichmentScheduler {

    override fun schedule(linkId: Long) {
        if (linkId <= 0L) return

        val request = OneTimeWorkRequestBuilder<LinkEnrichmentWorker>()
            .setInputData(workDataOf(LinkEnrichmentWorker.KEY_LINK_ID to linkId))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .addTag(TAG)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "enrich-link-$linkId",
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    companion object {
        const val TAG = "link-enrichment"
    }
}
