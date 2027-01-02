package com.arduia.expense.data

import kotlinx.coroutines.flow.Flow

/** The part of a phone's rows that is not dated; the others are months, "2026-12", and single photos. */
const val BASE_SEGMENT = "base"

private val month = Regex("\\d{4}-\\d{2}")

fun isMonthSegment(segment: String): Boolean = month.matches(segment)

/**
 * One file in Drive as this phone last saw it. Only the phone [owner] writes it (REQ-SYNC-3).
 * [sentThrough] is the newest change of this phone that is in an own file; 0 means it has to be written again.
 */
data class SyncFile(
    val id: String,
    val owner: String,
    val segment: String,
    val part: Int = 0,
    val checksum: String = "",
    val sentThrough: Long = 0,
    val isDamaged: Boolean = false,
)

/** What one own segment holds now, one JSON text per row. [changes] entries of it are not in Drive yet. */
data class SegmentRows(
    val rows: List<String>,
    val through: Long,
    val changes: Int,
)

/** What is only on this phone. [changes] also counts what was deleted here; [amounts] names what is there. */
data class UnsentEntries(
    val changes: Int = 0,
    val amounts: DataAmounts = DataAmounts(),
)

/** The phone's rows as Drive sync reads and writes them (REQ-SYNC-3): every table alike, unknown ones included. */
interface SyncRowRepository {
    /** Moves with every change made on this phone, never with one received (R13). */
    fun observeChanges(): Flow<Long>

    suspend fun phoneId(): String

    /** What this phone is called on the others, when they ask where an entry was added (R17). */
    suspend fun nameThisPhone(name: String)

    /** Where Drive's list of changes was read up to; null reads everything again. */
    suspend fun driveToken(): String?

    suspend fun setDriveToken(token: String?)

    suspend fun files(): List<SyncFile>

    suspend fun saveFile(file: SyncFile)

    suspend fun forgetFile(fileId: String)

    /**
     * The copy in Drive is another one now: all of it is read again, and rows it does not have are sent, whoever
     * wrote them.
     */
    suspend fun forgetFiles()

    /**
     * Merges one file as a whole, or nothing of it: the newest change of a row wins (R3). Returns how many
     * entries changed on this phone. An error means that the file cannot be used.
     */
    suspend fun merge(
        file: SyncFile,
        rows: List<String>,
    ): Result<Int>

    /** After every file was merged: rows nobody owns become this phone's, and people of the same name one person. */
    suspend fun settle()

    /** Segments with a change of this phone, and own ones that are missing in Drive. */
    suspend fun segmentsToSend(): List<String>

    /** Whether a sync now would send anything, also what no change on this phone tells: rows from before an update. */
    suspend fun hasSomethingToSend(): Boolean

    suspend fun read(segment: String): SegmentRows

    /** The entries that no file in Drive has yet. */
    suspend fun unsent(): UnsentEntries

    /** What the other phones of this copy are called. */
    suspend fun otherPhones(): List<String>
}
