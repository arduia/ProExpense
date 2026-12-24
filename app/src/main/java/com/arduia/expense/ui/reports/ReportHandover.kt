package com.arduia.expense.ui.reports

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.arduia.expense.feature.reports.DownloadTarget
import com.arduia.expense.feature.reports.MadeReport
import com.arduia.expense.feature.reports.ReportFile
import com.arduia.expense.feature.reports.file.ReportFolder
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import com.arduia.expense.feature.reports.R as ReportsR

/**
 * Takes a finished report out of the app. The save window belongs to Android and locks the app behind it, so this
 * lives above the lock: the copy finishes there, and what came of it is told after unlocking (REQ-REP-2 R21, C24).
 */
@Stable
class ReportHandover internal constructor(
    pending: ReportFile? = null,
    chosen: String? = null,
    outcome: Outcome? = null,
) {
    /** Where a report went, or that it did not. */
    internal data class Outcome(
        val name: String,
        /** Null when it was not saved. */
        val place: String?,
        val mimeType: String,
    )

    /** Kept until it is copied, so nothing has to be made again when a folder is full or missing. */
    internal var pending by mutableStateOf(pending)
    internal var chosen by mutableStateOf(chosen)
    internal var outcome by mutableStateOf(outcome)
    internal var onSave: (ReportFile) -> Unit = {}
    internal var onSend: (ReportFile) -> Unit = {}

    fun take(made: MadeReport) {
        outcome = null
        if (made.target == DownloadTarget.Save) save(made.file) else onSend(made.file)
    }

    internal fun save(file: ReportFile) {
        pending = file
        onSave(file)
    }

    internal companion object {
        /** A file and an outcome are both kept as three words. */
        private const val PARTS = 3

        val saver =
            listSaver<ReportHandover, String>(
                save = { state ->
                    val file = state.pending
                    val outcome = state.outcome
                    val kept = listOf(file?.path, file?.name, file?.mimeType, state.chosen)
                    (kept + listOf(outcome?.name, outcome?.place, outcome?.mimeType)).map(String?::orEmpty)
                },
                restore = { saved ->
                    val words = saved.map { it.ifEmpty { null } }
                    val (path, name, type) = words
                    val (told, place, toldType) = words.takeLast(PARTS)
                    ReportHandover(
                        pending = path?.let { ReportFile(it, name.orEmpty(), type.orEmpty()) },
                        chosen = words[PARTS],
                        outcome = told?.let { Outcome(it, place, toldType.orEmpty()) },
                    )
                },
            )
    }
}

/** [onSaveEnded] is called when a copy succeeded or failed, not when the save window was closed without a place. */
@Composable
fun rememberReportHandover(
    onSaveEnded: () -> Unit,
    worker: CoroutineDispatcher = Dispatchers.IO,
): ReportHandover {
    val context = LocalContext.current
    val folder = remember(context) { ReportFolder.of(context) }
    val handover = rememberSaveable(saver = ReportHandover.saver) { ReportHandover() }
    val ended by rememberUpdatedState(onSaveEnded)
    val saveWindow =
        rememberLauncherForActivityResult(SaveReport) { place ->
            if (place != null) {
                handover.chosen = place.toString()
            } else {
                // Closed without choosing: the builder still has every choice, so the file is not needed.
                handover.pending?.let(folder::discard)
                handover.pending = null
            }
        }
    handover.onSave = { file ->
        try {
            saveWindow.launch(file)
        } catch (_: ActivityNotFoundException) {
            handover.outcome = ReportHandover.Outcome(file.name, place = null, mimeType = file.mimeType)
            ended()
        }
    }
    handover.onSend = { file -> context.send(file) }
    LaunchedEffect(Unit) { withContext(worker) { folder.clearOnce(keep = handover.pending) } }
    // Started from what is kept, so a copy interrupted by a restart of the screen is done again.
    LaunchedEffect(handover.chosen) {
        val place = handover.chosen ?: return@LaunchedEffect
        val file = handover.pending
        if (file != null) {
            val isSaved = withContext(worker) { context.copy(file, place.toUri()) }
            handover.outcome = ReportHandover.Outcome(file.name, place.takeIf { isSaved }, file.mimeType)
            if (isSaved) {
                folder.discard(file)
                handover.pending = null
            }
            ended()
        }
        handover.chosen = null
    }
    return handover
}

/** Belongs inside the unlocked shell. */
@Composable
fun ReportHandoverToast(handover: ReportHandover) {
    val context = LocalContext.current
    var problem by remember { mutableStateOf<ProToastData?>(null) }
    val noViewer = stringResource(ReportsR.string.reports_no_viewer)
    val outcome = handover.outcome
    val open = stringResource(ReportsR.string.reports_open)
    val again = stringResource(ReportsR.string.reports_try_again)
    val notSaved = stringResource(ReportsR.string.reports_not_saved)
    val saved = stringResource(ReportsR.string.reports_saved, outcome?.name.orEmpty())
    val toast =
        remember(outcome) {
            when {
                outcome == null -> null
                outcome.place != null ->
                    ProToastData(
                        kind = ProToastKind.Done,
                        text = saved,
                        action =
                            ProToastAction(open) {
                                handover.outcome = null
                                if (!context.view(outcome)) problem = ProToastData(ProToastKind.Problem, noViewer)
                            },
                    )
                else ->
                    ProToastData(
                        kind = ProToastKind.Problem,
                        text = notSaved,
                        action =
                            ProToastAction(again) {
                                handover.outcome = null
                                handover.pending?.let(handover::save)
                            },
                    )
            }
        }
    ProToastHost(
        toast = problem ?: toast,
        onDismiss = {
            if (problem == null) {
                // Not tried again: the file goes with the next start of the app.
                handover.outcome = null
                handover.pending = null
            }
            problem = null
        },
    )
}

/** Android's own window for choosing a place, with the report's name filled in. */
private object SaveReport : ActivityResultContract<ReportFile, Uri?>() {
    override fun createIntent(
        context: Context,
        input: ReportFile,
    ): Intent =
        Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType(input.mimeType)
            .putExtra(Intent.EXTRA_TITLE, input.name)

    override fun parseResult(
        resultCode: Int,
        intent: Intent?,
    ): Uri? = intent?.data
}

private fun Context.copy(
    file: ReportFile,
    place: Uri,
): Boolean =
    try {
        val out = contentResolver.openOutputStream(place, "wt") ?: throw IOException("No place to write to")
        out.use { to -> File(file.path).inputStream().use { it.copyTo(to) } }
        true
    } catch (_: IOException) {
        removeHalf(place)
        false
    } catch (_: SecurityException) {
        false
    }

/** A half-written report would look like a real one; not every place lets the app remove it. */
private fun Context.removeHalf(place: Uri) {
    runCatching { DocumentsContract.deleteDocument(contentResolver, place) }
}

private fun Context.send(file: ReportFile) {
    val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", File(file.path))
    val intent =
        Intent(Intent.ACTION_SEND)
            .setType(file.mimeType)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    startActivity(Intent.createChooser(intent, null))
}

private fun Context.view(saved: ReportHandover.Outcome): Boolean =
    try {
        val intent =
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(saved.place?.toUri(), saved.mimeType)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        // The right to a chosen place ends with the app's process; the toast may outlive it.
        false
    }
