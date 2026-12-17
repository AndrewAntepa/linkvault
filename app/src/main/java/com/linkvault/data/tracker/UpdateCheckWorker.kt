package com.linkvault.data.tracker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.linkvault.data.notifications.UpdateNotifier
import com.linkvault.domain.repository.SettingsRepository
import com.linkvault.domain.tracker.LinkUpdateChecker
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class UpdateCheckWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val updateChecker: LinkUpdateChecker,
    private val settingsRepository: SettingsRepository,
    private val notifier: UpdateNotifier,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val result = updateChecker.checkForUpdates()
        if (result.updatesFound > 0 && settingsRepository.notificationsEnabled.first()) {
            notifier.notifyUpdates(result.updatesFound)
        }
        return if (result.checked > 0 && result.failed == result.checked) {
            Result.retry()
        } else {
            Result.success()
        }
    }
}
