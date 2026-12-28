package com.arduia.expense.feature.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.concurrent.TimeUnit

/** The application, which may have been started by the system for this work alone, without any screen. */
interface StartsOnDemand {
    fun ensureStarted()
}

/**
 * Runs one automatic sync; a failure is recorded by the engine and never notifies (REQ-SYNC-1 R13). One that may
 * pass is tried again, each time after a longer wait (REQ-SYNC-3 R44).
 */
class AutoSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {
    private val engine: SyncEngine by inject()

    override suspend fun doWork(): Result {
        (applicationContext as? StartsOnDemand)?.ensureStarted()
        return if (engine.sync().isWorthARetry(runAttemptCount)) Result.retry() else Result.success()
    }
}

class WorkManagerAutoSync(
    private val context: Context,
) : AutoSyncControl {
    override fun apply(
        autoEnabled: Boolean,
        wifiOnly: Boolean,
    ) {
        if (!autoEnabled) WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    override fun scheduleSoon(wifiOnly: Boolean) {
        val network = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val request =
            OneTimeWorkRequestBuilder<AutoSyncWorker>()
                .setInitialDelay(DEBOUNCE_SECONDS, TimeUnit.SECONDS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(network).build())
                .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    private companion object {
        const val WORK_NAME = "drive-auto-sync"
        const val DEBOUNCE_SECONDS = 30L
    }
}
