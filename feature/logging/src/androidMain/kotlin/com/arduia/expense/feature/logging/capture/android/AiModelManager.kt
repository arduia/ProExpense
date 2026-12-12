package com.arduia.expense.feature.logging.capture.android

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.arduia.expense.feature.logging.capture.AiModelRelease
import com.arduia.expense.feature.logging.capture.AiModelStatus
import com.arduia.expense.feature.logging.capture.ModelJob
import com.arduia.expense.feature.logging.capture.aiModelStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import org.json.JSONObject
import java.io.File

/** Result of the user's own "Check for update" tap (R27). */
enum class UpdateCheck { Found, UpToDate, Failed }

/**
 * Owns the On-device AI model: status for the screen and Home, download/cancel/remove, and the
 * update check the user starts. Makes no network call on its own (R2, C33).
 */
class AiModelManager(
    private val context: Context,
    private val store: ModelStore = ModelStore(context),
    private val catalog: AiModelCatalogJson.Catalog = AiModelCatalogJson.load(context),
    private val supported: () -> Boolean = { DeviceCapability.isSupported(context) },
    private val fetchText: suspend (String) -> String = { KtorModelFileSource().text(it) },
) {
    private val workManager by lazy { WorkManager.getInstance(context) }
    private val refresh = MutableStateFlow(0)
    private val update = MutableStateFlow<AiModelRelease?>(null)
    private val wifiOnlyState = MutableStateFlow(store.wifiOnly)

    val wifiOnly: StateFlow<Boolean> = wifiOnlyState

    val status: Flow<AiModelStatus> by lazy {
        combine(refresh, workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME), update) { _, infos, found ->
            aiModelStatus(
                supported = supported(),
                catalog = catalog.release,
                installed = store.installed(),
                job = jobOf(infos.lastOrNull()),
                update = found,
            )
        }
    }

    fun download() {
        val release = update.value ?: catalog.release ?: return
        val network = if (wifiOnlyState.value) NetworkType.UNMETERED else NetworkType.CONNECTED
        val request =
            OneTimeWorkRequestBuilder<ModelDownloadWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(network).build())
                .setInputData(ModelDownloadWorker.input(release))
                .addTag(TOTAL_TAG + release.sizeBytes)
                .build()
        workManager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel() {
        workManager.cancelUniqueWork(WORK_NAME)
    }

    fun remove() {
        cancel()
        store.remove()
        update.value = null
        refresh.value++
    }

    fun setWifiOnly(on: Boolean) {
        store.wifiOnly = on
        wifiOnlyState.value = on
    }

    suspend fun checkForUpdate(): UpdateCheck {
        val url = catalog.updateManifestUrl ?: return UpdateCheck.Failed
        val installed = store.installed()
        return runCatching { AiModelCatalogJson.releaseOf(JSONObject(fetchText(url))) }.fold(
            onSuccess = { release ->
                val newer = release?.takeIf { it.isComplete && installed != null && it.isNewerThan(installed.version) }
                update.value = newer
                if (newer != null) UpdateCheck.Found else UpdateCheck.UpToDate
            },
            onFailure = { UpdateCheck.Failed },
        )
    }

    /** Folder of the Vosk model (the one holding `conf/`), or null when none is installed. */
    fun speechModelDir(): File? =
        store.installed()?.let { store.dirOf(it.version) }?.walkTopDown()?.maxDepth(SEARCH_DEPTH)?.firstOrNull {
            File(it, "conf").isDirectory
        }

    /** Folder that holds `tessdata/eng.traineddata`, or null. */
    fun textDataDir(): File? =
        store.installed()?.let { store.dirOf(it.version) }?.takeIf {
            File(
                it,
                "tessdata",
            ).isDirectory
        }

    private fun jobOf(info: WorkInfo?): ModelJob {
        val total =
            info
                ?.tags
                ?.firstOrNull { it.startsWith(TOTAL_TAG) }
                ?.removePrefix(TOTAL_TAG)
                ?.toLongOrNull() ?: 0
        return when (info?.state) {
            WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> {
                val waitsForWifi = wifiOnlyState.value && !onUnmeteredNetwork()
                if (waitsForWifi) ModelJob.Waiting(total) else ModelJob.Running(0, total)
            }
            WorkInfo.State.RUNNING ->
                ModelJob.Running(info.progress.getLong(ModelDownloadWorker.KEY_DONE, 0), total)
            WorkInfo.State.FAILED ->
                ModelJob.Stopped(info.outputData.getLong(ModelDownloadWorker.KEY_DONE, 0), total)
            else -> ModelJob.None
        }
    }

    private fun onUnmeteredNetwork(): Boolean {
        val connectivity = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = connectivity.getNetworkCapabilities(connectivity.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    companion object {
        const val WORK_NAME: String = "ai-model-download"
        private const val TOTAL_TAG = "ai-model-total:"
        private const val SEARCH_DEPTH = 3
    }
}
