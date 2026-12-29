package com.arduia.expense.feature.importexport.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudBackupFiles
import com.arduia.expense.feature.importexport.CloudImportController
import com.arduia.expense.feature.importexport.ImportBackupUseCase
import com.arduia.expense.feature.importexport.ImportController
import com.arduia.expense.feature.importexport.PreviewBackupUseCase
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.preview.previewCloudBackups
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportEmpty
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.koin.compose.koinInject

@Composable
fun ImportDataFlow(
    onBack: () -> Unit,
    onOpenSync: () -> Unit,
    modifier: Modifier = Modifier,
    previewBackup: PreviewBackupUseCase = koinInject(),
    importBackup: ImportBackupUseCase = koinInject(),
    cloud: CloudBackup = koinInject(),
    cloudFiles: CloudBackupFiles = koinInject(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember { ImportController(scope, previewBackup, importBackup) }
    val state by controller.state.collectAsState()
    val backups =
        remember {
            CloudImportController(scope, cloud, cloudFiles) { name, content ->
                controller.choose(name) { content.inputStream() }
            }
        }
    val cloudState by backups.state.collectAsState()
    val pickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            val fileName = queryDisplayName(context, uri) ?: uri.lastPathSegment.orEmpty()
            backups.stopOpening()
            controller.choose(fileName) { context.contentResolver.openInputStream(uri) }
        }

    // A file that was opened, or imported, is left before the page.
    val isInFile = state.fileName != null && state.summary == null
    val back = { if (isInFile) controller.leaveFile() else onBack() }
    BackHandler(enabled = isInFile, onBack = back)

    Box(modifier = modifier.fillMaxSize()) {
        MoreImportScreen(
            state = state,
            cloud = cloudState,
            actions =
                ImportActions(
                    onChooseFile = { pickerLauncher.launch(IMPORT_MIME_TYPES) },
                    onPassword = controller::setPassword,
                    onUnlock = controller::unlock,
                    onWithSettings = controller::setWithSettings,
                    onImport = controller::import,
                    onBack = back,
                    cloud =
                        CloudImportActions(
                            onSignIn = backups::signIn,
                            onTryAgain = backups::tryAgain,
                            onOpenSync = onOpenSync,
                            onOpen = backups::open,
                            onAskToDelete = backups::askToDelete,
                            onDelete = backups::delete,
                        ),
                ),
        )
        DeleteBackupDialog(cloudState.asked, onDelete = backups::delete, onKeep = { backups.askToDelete(null) })
        NewerBackupDialog(
            visible = state.isNewerVersion,
            onChooseFile = {
                controller.leaveFile()
                pickerLauncher.launch(IMPORT_MIME_TYPES)
            },
            onDismiss = controller::leaveFile,
        )
    }
}

@Composable
private fun NewerBackupDialog(
    visible: Boolean,
    onChooseFile: () -> Unit,
    onDismiss: () -> Unit,
) {
    ProAlertDialog(
        visible = visible,
        icon = ProIconGlyph.Warning,
        iconTint = ProExpenseTheme.colors.warning,
        iconBackground = ProExpenseTheme.colors.warningTint,
        title = stringResource(R.string.more_import_newer_title),
        body = AnnotatedString(stringResource(R.string.more_import_newer_body)),
        confirmLabel = stringResource(R.string.more_import_newer_choose),
        onConfirm = onChooseFile,
        dismissLabel = stringResource(R.string.more_import_newer_close),
        onDismiss = onDismiss,
    )
}

private val IMPORT_MIME_TYPES =
    arrayOf("text/csv", "text/comma-separated-values", "application/json", "application/zip", "*/*")

private fun queryDisplayName(
    context: Context,
    uri: Uri,
): String? =
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameIndex >= 0 && cursor.moveToFirst()) cursor.getString(nameIndex) else null
    }

@Preview(
    name = "Import data flow",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ImportDataFlowPreview() {
    ProExpenseTheme {
        MoreImportScreen(previewMoreImportEmpty, ImportActions(), cloud = previewCloudBackups)
    }
}
