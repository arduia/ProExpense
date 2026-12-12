package com.arduia.expense.feature.logging.capture.android

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.arduia.expense.feature.logging.capture.AiModelRelease
import kotlinx.coroutines.CancellationException
import org.json.JSONObject

/** Downloads a model release in the background so it survives leaving the screen (R26, C29). */
class ModelDownloadWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val release =
            inputData.getString(KEY_RELEASE)?.let { AiModelCatalogJson.releaseOf(JSONObject(it)) }
                ?: return Result.failure()
        val store = ModelStore(applicationContext)
        var done = 0L
        return try {
            ModelDownloader(KtorModelFileSource()).download(release, store.rootDir) { bytes, total ->
                done = bytes
                if (bytes == total || bytes % PROGRESS_STEP_BYTES < BUFFER_SLACK) {
                    setProgressAsync(workDataOf(KEY_DONE to bytes, KEY_TOTAL to total))
                }
            }
            store.markInstalled(release.version, release.sizeBytes)
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (
            @Suppress("TooGenericExceptionCaught") failure: Exception,
        ) {
            Result.failure(
                workDataOf(KEY_DONE to done, KEY_TOTAL to release.sizeBytes, KEY_ERROR to failure.javaClass.simpleName),
            )
        }
    }

    companion object {
        const val KEY_RELEASE = "release"
        const val KEY_DONE = "done"
        const val KEY_TOTAL = "total"
        const val KEY_ERROR = "error"

        fun input(release: AiModelRelease) = workDataOf(KEY_RELEASE to AiModelCatalogJson.toJson(release))

        private const val PROGRESS_STEP_BYTES = 512L * 1024
        private const val BUFFER_SLACK = 64L * 1024
    }
}
