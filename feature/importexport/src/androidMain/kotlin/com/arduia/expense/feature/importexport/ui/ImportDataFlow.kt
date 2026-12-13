package com.arduia.expense.feature.importexport.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.ExportFormat
import com.arduia.expense.data.Result
import com.arduia.expense.feature.importexport.ImportDataUseCase
import com.arduia.expense.feature.importexport.ImportPeopleDataUseCase
import com.arduia.expense.feature.importexport.ImportZipReader
import com.arduia.expense.feature.importexport.PreviewImportUseCase
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.preview.MoreImportUiState
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun ImportDataFlow(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    previewImport: PreviewImportUseCase = koinInject(),
    importData: ImportDataUseCase = koinInject(),
    importPeopleData: ImportPeopleDataUseCase = koinInject(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(MoreImportUiState()) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }
    var pendingContent by remember { mutableStateOf<String?>(null) }
    var pendingFormat by remember { mutableStateOf(ExportFormat.CSV) }
    var pendingPeopleFiles by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val readError = stringResource(R.string.more_import_read_error)
    val wrongPassword = stringResource(R.string.more_import_password_wrong)

    suspend fun readAndPreview(
        uri: Uri,
        fileName: String,
        password: String,
    ) {
        val isZip = fileName.endsWith(".zip", ignoreCase = true)
        // Only a fallback for non-zip files — a zip's actual expenses.csv/expenses.json entry
        // determines the real format (US-IE-1/2: JSON exports are always zipped, so a filename
        // check alone previously made JSON-export zips unreadable).
        val fallbackFormat = if (fileName.endsWith(".json", ignoreCase = true)) ExportFormat.JSON else ExportFormat.CSV
        var format = fallbackFormat
        var peopleFiles = emptyMap<String, String>()
        val content: String? =
            if (isZip) {
                val zipRead =
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            ImportZipReader.readExpensesCsv(stream, password)
                        }
                    }.getOrNull()
                when (zipRead) {
                    is ImportZipReader.ZipRead.Success -> {
                        format = zipRead.format
                        peopleFiles = zipRead.peopleFiles
                        zipRead.content
                    }
                    is ImportZipReader.ZipRead.NewerVersion -> {
                        state =
                            state.copy(
                                newerVersion = true,
                                previewCount = null,
                                needsPassword = false,
                                errorMessage = null,
                            )
                        return
                    }
                    is ImportZipReader.ZipRead.NeedsPassword -> {
                        state =
                            state.copy(
                                needsPassword = true,
                                previewCount = null,
                                errorMessage = if (password.isNotBlank()) wrongPassword else null,
                            )
                        return
                    }
                    else -> null
                }
            } else {
                runCatching {
                    context.contentResolver
                        .openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                }.getOrNull()
            }
        if (content == null) {
            state = state.copy(errorMessage = readError, needsPassword = false)
            return
        }
        when (val result = previewImport(content, format)) {
            is Result.Success -> {
                if (result.data.isEmpty()) {
                    state = state.copy(errorMessage = readError, needsPassword = false)
                } else {
                    pendingContent = content
                    pendingFormat = format
                    pendingPeopleFiles = peopleFiles
                    state = state.copy(previewCount = result.data.size, needsPassword = false, errorMessage = null)
                }
            }
            is Result.Error -> state = state.copy(errorMessage = readError, needsPassword = false)
        }
    }

    val pickerLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            val fileName = queryDisplayName(context, uri) ?: uri.lastPathSegment.orEmpty()
            pendingUri = uri
            pendingContent = null
            state = MoreImportUiState(fileName = fileName)
            scope.launch { readAndPreview(uri, fileName, password = "") }
        }

    Box(modifier = modifier.fillMaxSize()) {
        MoreImportScreen(
            state = state,
            onChooseFile = {
                pickerLauncher.launch(IMPORT_MIME_TYPES)
            },
            onPasswordChange = { state = state.copy(password = it) },
            onUnlock = {
                val uri = pendingUri ?: return@MoreImportScreen
                val fileName = state.fileName ?: return@MoreImportScreen
                scope.launch { readAndPreview(uri, fileName, password = state.password) }
            },
            onImport = {
                val content = pendingContent ?: return@MoreImportScreen
                state = state.copy(isImporting = true)
                scope.launch {
                    when (val result = importData(content, pendingFormat)) {
                        is Result.Success -> {
                            // Best effort: the expenses are already in; a people file that cannot be read adds nothing.
                            importPeopleData(pendingPeopleFiles)
                            pendingPeopleFiles = emptyMap()
                            state =
                                state.copy(
                                    isImporting = false,
                                    resultMessage =
                                        context.getString(
                                            R.string.more_import_result,
                                            result.data.importedCount,
                                            result.data.skippedCount,
                                        ),
                                )
                            pendingContent = null
                        }
                        is Result.Error -> state = state.copy(isImporting = false, errorMessage = readError)
                    }
                }
            },
            onBack = onBack,
        )
        val colors = ProExpenseTheme.colors
        ProAlertDialog(
            visible = state.newerVersion,
            icon = ProIconGlyph.Warning,
            iconTint = colors.warning,
            iconBackground = colors.warningTint,
            title = stringResource(R.string.more_import_newer_title),
            body = AnnotatedString(stringResource(R.string.more_import_newer_body)),
            confirmLabel = stringResource(R.string.more_import_newer_choose),
            onConfirm = {
                state = state.copy(newerVersion = false)
                pickerLauncher.launch(IMPORT_MIME_TYPES)
            },
            dismissLabel = stringResource(R.string.more_import_newer_close),
            onDismiss = { state = state.copy(newerVersion = false, fileName = null) },
        )
    }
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
        ImportDataFlow(onBack = {})
    }
}
