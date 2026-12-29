package com.arduia.expense.feature.importexport.ui

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.arduia.expense.feature.importexport.BackupCheck
import com.arduia.expense.feature.importexport.ClearDataSession
import com.arduia.expense.feature.importexport.DriveCopySession
import com.arduia.expense.ui.platform.NewDocument
import com.arduia.expense.ui.platform.SaveWindow

/**
 * Android's save window for both flows. It covers the app and so locks it: this has to be composed above the PIN
 * lock, or the chosen place would come back to nobody. What was going on is kept here for the same reason.
 */
@Composable
internal fun BackupWindows(
    clearData: ClearDataSession,
    driveCopy: DriveCopySession,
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
    BackupWindow(clearData.backup)
    BackupWindow(driveCopy.backup)
}

@Composable
private fun BackupWindow(backup: BackupCheck) {
    val state by backup.state.collectAsState()
    val file = state.toPlace
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val window =
        rememberLauncherForActivityResult(SaveWindow) { place ->
            isOpen = false
            backup.placeChosen(place?.toString())
        }
    LaunchedEffect(file == null) {
        if (file == null) {
            isOpen = false
        } else if (!isOpen) {
            isOpen = true
            try {
                window.launch(NewDocument(file.name, ZIP))
            } catch (_: ActivityNotFoundException) {
                backup.placeNotOffered()
            }
        }
    }
}

private const val ZIP = "application/zip"
