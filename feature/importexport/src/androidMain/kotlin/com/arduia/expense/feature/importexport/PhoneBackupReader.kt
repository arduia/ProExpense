package com.arduia.expense.feature.importexport

import com.arduia.expense.feature.importexport.ImportZipReader.ZipRead
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream

internal class PhoneBackupReader(
    private val places: ChosenPlaces,
    private val worker: CoroutineDispatcher = Dispatchers.IO,
) : BackupReader {
    override suspend fun read(
        source: BackupSource,
        password: String,
    ): BackupRead =
        withContext(worker) {
            val read =
                try {
                    open(source)?.use { ImportZipReader.read(it, password) }
                } catch (_: IOException) {
                    null
                } catch (_: SecurityException) {
                    null
                }
            when (read) {
                is ZipRead.Success -> BackupRead.Opened(read.files)
                is ZipRead.NewerVersion -> BackupRead.NewerApp
                ZipRead.NeedsPassword -> BackupRead.NeedsPassword
                ZipRead.NoBackup, ZipRead.Unreadable, null -> BackupRead.Unreadable
            }
        }

    private fun open(source: BackupSource): InputStream? =
        when (source) {
            is BackupSource.ChosenFile -> places.open(source.place)
            is BackupSource.Fetched -> source.content.inputStream()
        }
}
