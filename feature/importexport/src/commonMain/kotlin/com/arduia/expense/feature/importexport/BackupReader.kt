package com.arduia.expense.feature.importexport

/** Where a backup that is to be restored comes from. */
sealed interface BackupSource {
    val name: String

    /** A place the user chose in the phone's file window. */
    data class ChosenFile(
        override val name: String,
        val place: String,
    ) : BackupSource

    /** Fetched from the cloud. */
    class Fetched(
        override val name: String,
        val savedAtEpochMillis: Long,
        val content: ByteArray,
    ) : BackupSource
}

sealed interface BackupRead {
    data class Opened(
        /** By file name ([com.arduia.expense.data.BackupEntries]). */
        val files: Map<String, String>,
    ) : BackupRead

    /** Also when the given one is wrong. */
    data object NeedsPassword : BackupRead

    data object NewerApp : BackupRead

    /** Damaged, or not a backup of this app. */
    data object Unreadable : BackupRead
}

/** Unpacks a backup on this phone; nothing of it is kept. */
interface BackupReader {
    suspend fun read(
        source: BackupSource,
        password: String,
    ): BackupRead
}
