package com.arduia.expense.feature.reports

import com.arduia.expense.data.Result
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A finished file in the app's private folder. */
data class ReportFile(
    val path: String,
    /** What the user calls it, with its ending. */
    val name: String,
    val mimeType: String,
)

data class MadeReport(
    val file: ReportFile,
    val target: DownloadTarget,
)

interface ReportFileWriter {
    /**
     * [form] has its language filled in; without a name the file gets the suggested one.
     * Leaves nothing behind when it fails or is stopped.
     */
    suspend fun write(
        content: DownloadContent,
        form: DownloadForm,
    ): ReportFile

    fun discard(file: ReportFile)
}

/** Puts a file into a container that opens only with the password; the open file is gone afterwards. */
fun interface ReportFileProtector {
    suspend fun protect(
        file: ReportFile,
        password: String,
    ): ReportFile
}

/** Makes one file from the entries as they are now and the choices as they were when it was asked for (R25). */
class ReportMaker(
    private val writer: ReportFileWriter,
    private val protector: ReportFileProtector,
    private val worker: CoroutineDispatcher = Dispatchers.Default,
) {
    /** Takes at least [SHOWN_MILLIS], so the message about it can be read and never flickers. */
    suspend fun make(
        inputs: ReportInputs,
        form: DownloadForm,
    ): Result<ReportFile> =
        coroutineScope {
            val shown = launch { delay(SHOWN_MILLIS) }
            val made = begin(inputs, form)
            try {
                shown.join()
            } catch (stopped: CancellationException) {
                (made as? Result.Success)?.let { writer.discard(it.data) }
                throw stopped
            }
            made
        }

    fun discard(file: ReportFile) = writer.discard(file)

    @Suppress("TooGenericExceptionCaught")
    private suspend fun begin(
        inputs: ReportInputs,
        form: DownloadForm,
    ): Result<ReportFile> {
        var file: ReportFile? = null
        return try {
            withContext(worker) {
                val content = inputs.downloadContent(form.period, form.options)
                val open = writer.write(content, form).also { file = it }
                file = form.password?.let { protector.protect(open, it) } ?: open
            }
            Result.Success(checkNotNull(file))
        } catch (stopped: CancellationException) {
            file?.let(writer::discard)
            throw stopped
        } catch (problem: Exception) {
            file?.let(writer::discard)
            Result.Error(problem::class.simpleName.orEmpty(), problem)
        }
    }

    companion object {
        const val SHOWN_MILLIS = 500L
    }
}
