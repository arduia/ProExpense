package com.arduia.expense.feature.importexport

import com.arduia.expense.data.BackupContents
import com.arduia.expense.data.BackupEntries
import com.arduia.expense.data.ImportSummary
import com.arduia.expense.data.Result
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream

data class ImportUiState(
    val fileName: String? = null,
    val isReading: Boolean = false,
    /** Null until the file was read. */
    val contents: BackupContents? = null,
    val withSettings: Boolean = true,
    val needsPassword: Boolean = false,
    val isPasswordWrong: Boolean = false,
    val password: String = "",
    /** The file was opened with a password. */
    val isUnlocked: Boolean = false,
    val isUnreadable: Boolean = false,
    val isNewerVersion: Boolean = false,
    val isImporting: Boolean = false,
    val summary: ImportSummary? = null,
) {
    val canImport: Boolean get() = contents != null && summary == null && !isUnreadable
}

/** Reads a chosen backup, shows what it holds, and brings it back when asked to (REQ-MORE-5 R17, R18). */
class ImportController(
    private val scope: CoroutineScope,
    private val previewBackup: PreviewBackupUseCase,
    private val importBackup: ImportBackupUseCase,
    private val worker: CoroutineDispatcher = Dispatchers.IO,
) {
    private val mutableState = MutableStateFlow(ImportUiState())
    val state: StateFlow<ImportUiState> = mutableState.asStateFlow()

    private var open: () -> InputStream? = { null }
    private var files: Map<String, String> = emptyMap()
    private var reading: Job? = null

    fun choose(
        fileName: String,
        open: () -> InputStream?,
    ) {
        if (state.value.isImporting) return
        this.open = open
        files = emptyMap()
        mutableState.value = ImportUiState(fileName = fileName)
        read(fileName, password = "")
    }

    fun setPassword(password: String) = mutableState.update { it.copy(password = password) }

    fun unlock() {
        val shown = state.value
        shown.fileName?.let { read(it, shown.password) }
    }

    fun setWithSettings(withSettings: Boolean) = mutableState.update { it.copy(withSettings = withSettings) }

    /** Back to where a backup is chosen. */
    fun leaveFile() {
        if (state.value.isImporting) return
        reading?.cancel()
        files = emptyMap()
        mutableState.value = ImportUiState()
    }

    fun import() {
        val shown = state.value
        if (!shown.canImport || shown.isImporting) return
        mutableState.value = shown.copy(isImporting = true)
        scope.launch {
            val withSettings = shown.withSettings && shown.contents?.hasSettings == true
            val result = importBackup(files, withSettings)
            mutableState.update {
                when (result) {
                    is Result.Success -> it.copy(isImporting = false, summary = result.data)
                    is Result.Error -> it.copy(isImporting = false, isUnreadable = true)
                }
            }
        }
    }

    private fun read(
        fileName: String,
        password: String,
    ) {
        reading?.cancel()
        mutableState.update { it.copy(isReading = true, isPasswordWrong = false) }
        reading = scope.launch { show(readFile(fileName, password), password) }
    }

    private suspend fun show(
        read: ImportZipReader.ZipRead,
        password: String,
    ) {
        val found = (read as? ImportZipReader.ZipRead.Success)?.files
        val contents = found?.let { (previewBackup(it) as? Result.Success)?.data }
        val isUsable = contents != null && (contents.entries > 0 || contents.hasSettings)
        if (isUsable) files = found.orEmpty()
        val needsPassword = read == ImportZipReader.ZipRead.NeedsPassword
        val isNewerVersion = read is ImportZipReader.ZipRead.NewerVersion
        mutableState.update {
            it.copy(
                isReading = false,
                contents = contents.takeIf { isUsable },
                needsPassword = needsPassword,
                isPasswordWrong = needsPassword && password.isNotBlank(),
                password = if (isUsable) "" else it.password,
                isUnlocked = isUsable && password.isNotBlank(),
                isNewerVersion = isNewerVersion,
                isUnreadable = !isUsable && !needsPassword && !isNewerVersion,
            )
        }
    }

    private suspend fun readFile(
        fileName: String,
        password: String,
    ): ImportZipReader.ZipRead =
        withContext(worker) {
            try {
                open()?.use { stream ->
                    if (fileName.endsWith(".zip", ignoreCase = true)) {
                        ImportZipReader.read(stream, password)
                    } else {
                        val isJson = fileName.endsWith(".json", ignoreCase = true)
                        val entry = if (isJson) BackupEntries.EXPENSES_JSON else BackupEntries.EXPENSES
                        ImportZipReader.ZipRead.Success(mapOf(entry to stream.bufferedReader().readText()))
                    }
                }
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            } ?: ImportZipReader.ZipRead.Unreadable
        }
}
