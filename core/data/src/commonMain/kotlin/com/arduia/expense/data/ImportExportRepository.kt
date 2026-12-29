package com.arduia.expense.data

interface ImportExportRepository {
    /** Everything the app keeps, as one CSV per kind, by file name ([BackupEntries]); one ZIP on the platform. */
    suspend fun exportGrouped(): Result<Map<String, String>>

    /** What a restore of [files], by file name, would add to this phone. Changes nothing. */
    suspend fun compare(files: Map<String, String>): Result<BackupComparison>

    /**
     * Adds every record of [files] that is not on this phone, or nothing: an error or a cancelled caller leaves
     * everything as it was (REQ-IE-2 R14, R15). A summary comes back only when everything was written, also when the
     * caller was cancelled too late to stop it. Settings and profile are replaced only [withSettings] (R16).
     */
    suspend fun restore(
        files: Map<String, String>,
        withSettings: Boolean,
    ): Result<RestoreSummary>
}
