package com.arduia.expense.feature.logging.capture

/** One file of the On-device AI model, checked against [sha256] before use (R26, R28). */
data class AiModelFile(
    val name: String,
    val url: String,
    val sizeBytes: Long,
    val sha256: String,
)

/** A published, versioned model (TD-PRD-1 Q6, D19). */
data class AiModelRelease(
    val version: String,
    val files: List<AiModelFile>,
    val whatChanged: String = "",
) {
    val sizeBytes: Long get() = files.sumOf { it.sizeBytes }

    /** True when every file names a URL and a 64-hex SHA-256 (an unfilled catalog hides capture). */
    val isComplete: Boolean get() = files.isNotEmpty() && files.all { it.url.isNotBlank() && SHA256.matches(it.sha256) }

    fun isNewerThan(other: String): Boolean = compareVersions(version, other) > 0

    private companion object {
        val SHA256 = Regex("^[0-9a-f]{64}$")
    }
}

/** "1.10" > "1.9"; missing parts count as 0. */
fun compareVersions(
    a: String,
    b: String,
): Int {
    val left = a.split('.').map { it.toIntOrNull() ?: 0 }
    val right = b.split('.').map { it.toIntOrNull() ?: 0 }
    val size = maxOf(left.size, right.size)
    return (0 until size)
        .map { (left.getOrElse(it) { 0 }).compareTo(right.getOrElse(it) { 0 }) }
        .firstOrNull { it != 0 } ?: 0
}

/** The installed, verified model. */
data class InstalledModel(
    val version: String,
    val sizeBytes: Long,
)

/** The download job as background work reports it. */
sealed interface ModelJob {
    data object None : ModelJob

    /** Queued until the network the user allowed is there (C30). */
    data class Waiting(
        val totalBytes: Long,
    ) : ModelJob

    data class Running(
        val doneBytes: Long,
        val totalBytes: Long,
    ) : ModelJob

    /** Lost connection or checksum mismatch; partial files already deleted (C31). */
    data class Stopped(
        val doneBytes: Long,
        val totalBytes: Long,
    ) : ModelJob
}

/** What the On-device AI screen shows (spec 19, R26–R28). */
sealed interface AiModelStatus {
    data object Unsupported : AiModelStatus

    data class NotDownloaded(
        val sizeBytes: Long,
    ) : AiModelStatus

    data class Waiting(
        val sizeBytes: Long,
        val installed: InstalledModel?,
    ) : AiModelStatus

    data class Downloading(
        val doneBytes: Long,
        val totalBytes: Long,
        val installed: InstalledModel?,
    ) : AiModelStatus

    data class Stopped(
        val doneBytes: Long,
        val totalBytes: Long,
        val installed: InstalledModel?,
    ) : AiModelStatus

    data class Ready(
        val installed: InstalledModel,
        val update: AiModelRelease? = null,
    ) : AiModelStatus

    /** True when Voice and Scan may run: a verified model is installed, whatever an update does (R27). */
    val canCapture: Boolean
        get() =
            when (this) {
                is Ready -> true
                is Waiting -> installed != null
                is Downloading -> installed != null
                is Stopped -> installed != null
                else -> false
            }
}

/**
 * Status from the phone's support, the pinned catalog, the installed model, the job and an update
 * found by the user's own check. Pure, so every row of spec 19's state table is testable.
 */
fun aiModelStatus(
    supported: Boolean,
    catalog: AiModelRelease?,
    installed: InstalledModel?,
    job: ModelJob,
    update: AiModelRelease? = null,
): AiModelStatus =
    when {
        !supported || catalog?.isComplete != true -> AiModelStatus.Unsupported
        job is ModelJob.Waiting -> AiModelStatus.Waiting(job.totalBytes, installed)
        job is ModelJob.Running -> AiModelStatus.Downloading(job.doneBytes, job.totalBytes, installed)
        job is ModelJob.Stopped -> AiModelStatus.Stopped(job.doneBytes, job.totalBytes, installed)
        installed == null -> AiModelStatus.NotDownloaded(catalog.sizeBytes)
        else -> AiModelStatus.Ready(installed, update?.takeIf { it.isNewerThan(installed.version) })
    }

/** Home capture row (spec 03 ❶, R9, R9a, R25). */
enum class CaptureAvailability { Unknown, Hidden, TurnOn, Ready }

/** [status] null → not resolved yet: the row renders nothing until it is known (no flash). */
fun captureAvailability(status: AiModelStatus?): CaptureAvailability =
    when {
        status == null -> CaptureAvailability.Unknown
        status == AiModelStatus.Unsupported -> CaptureAvailability.Hidden
        status.canCapture -> CaptureAvailability.Ready
        else -> CaptureAvailability.TurnOn
    }

/** The model size **Turn on Voice & Scan** shows (R9a). */
fun AiModelStatus.modelSizeBytes(): Long =
    when (this) {
        AiModelStatus.Unsupported -> 0
        is AiModelStatus.NotDownloaded -> sizeBytes
        is AiModelStatus.Waiting -> sizeBytes
        is AiModelStatus.Downloading -> totalBytes
        is AiModelStatus.Stopped -> totalBytes
        is AiModelStatus.Ready -> installed.sizeBytes
    }
