package com.linkvault.data.enrichment

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.linkvault.domain.usecase.EnrichLinkUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.IOException

@HiltWorker
class LinkEnrichmentWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val enrichLinkUseCase: EnrichLinkUseCase,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val linkId = inputData.getLong(KEY_LINK_ID, -1L)
        if (linkId <= 0L) return Result.failure()

        val result = enrichLinkUseCase(linkId)
        return when {
            result.isSuccess -> Result.success()
            result.exceptionOrNull() !is IOException -> Result.success()
            runAttemptCount < MAX_RETRIES -> Result.retry()
            else -> Result.success()
        }
    }

    companion object {
        const val KEY_LINK_ID = "link_id"
        private const val MAX_RETRIES = 2
    }
}
