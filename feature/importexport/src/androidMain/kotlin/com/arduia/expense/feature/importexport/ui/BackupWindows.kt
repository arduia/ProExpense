package com.arduia.expense.feature.importexport.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.feature.importexport.BackupFile
import com.arduia.expense.feature.importexport.BackupSession
import com.arduia.expense.feature.importexport.BackupSource
import com.arduia.expense.feature.importexport.ClearDataSession
import com.arduia.expense.feature.importexport.DriveCopySession
import com.arduia.expense.feature.importexport.RestoreSession
import com.arduia.expense.ui.platform.NewDocument
import com.arduia.expense.ui.platform.SaveWindow

/**
 * Android's own windows for these flows. It covers the app and so locks it: this has to be composed above the PIN
 * lock, or the chosen place would come back to nobody. What was going on is kept here for the same reason.
 */
@Composable
internal fun BackupWindows(
    clearData: ClearDataSession,
    driveCopy: DriveCopySession,
    own: BackupSession,
) {
    rememberSaveable(
        saver =
            listSaver(
                save = { it.snapshot() },
                restore = { saved -> clearData.also { it.restore(saved) } },
            ),
    ) { clearData }
    rememberSaveable(
        saver =
            listSaver(
                save = { it.snapshot() },
                restore = { saved -> driveCopy.also { it.restore(saved) } },
            ),
    ) { driveCopy }
    rememberSaveable(
        saver =
            listSaver(
                save = { it.snapshot() },
                restore = { saved -> own.also { it.restore(saved) } },
            ),
    ) { own }
    listOf(clearData.backup, driveCopy.backup).forEach { backup ->
        val state by backup.state.collectAsState()
        BackupWindow(state.toPlace, backup::placeChosen, backup::placeNotOffered)
    }
    val ownState by own.state.collectAsState()
    BackupWindow(ownState.toPlace, own::placeChosen, own::placeNotOffered)
    OpenWindow(own.restore)
}

/** The file to restore; reading it locks the app just as saving does. */
@Composable
private fun OpenWindow(restore: RestoreSession) {
    val state by restore.state.collectAsState()
    val context = LocalContext.current
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val window =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { place ->
            isOpen = false
            restore.fileChosen(place?.let { BackupSource.ChosenFile(context.nameOf(it), it.toString()) })
        }
    LaunchedEffect(state.isChoosingFile) {
        if (state.isChoosingFile && !isOpen) {
            isOpen = true
            try {
                window.launch(ZIP_TYPES)
            } catch (_: ActivityNotFoundException) {
                isOpen = false
                restore.fileChosen(null)
            }
        }
    }
}

private const val ZIP = "application/zip"

/** Some apps give a ZIP another name, or none. */
private val ZIP_TYPES = arrayOf(ZIP, "application/x-zip", "application/x-zip-compressed", "application/octet-stream")

private fun Context.nameOf(place: Uri): String {
    val name =
        contentResolver.query(place, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    return name ?: place.lastPathSegment.orEmpty()
}

@Composable
private fun BackupWindow(
    file: BackupFile?,
    onChosen: (place: String?) -> Unit,
    onNotOffered: () -> Unit,
) {
    val currentOnChosen by rememberUpdatedState(onChosen)
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val window =
        rememberLauncherForActivityResult(SaveWindow) { place ->
            isOpen = false
            currentOnChosen(place?.toString())
        }
    LaunchedEffect(file == null) {
        if (file == null) {
            isOpen = false
        } else if (!isOpen) {
            isOpen = true
            try {
                window.launch(NewDocument(file.name, ZIP))
            } catch (_: ActivityNotFoundException) {
                onNotOffered()
            }
        }
    }
}
