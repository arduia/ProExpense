package com.arduia.expense.data

import kotlinx.coroutines.flow.Flow

/** What the user can clear by itself (REQ-MORE-5 R1). Each one removes exactly what it names (R2). */
enum class DataKind { EXPENSES, REPEATING_BILLS, PLANS, LOANS, SHARED_COSTS }

/** How much is recorded on this phone. */
data class DataAmounts(
    val kinds: Map<DataKind, Int> = emptyMap(),
    /** Part of the plans; the others are events. */
    val trips: Int = 0,
    val groups: Int = 0,
    /** Part of the shared costs; the others are splits. */
    val paybacks: Int = 0,
    val firstExpenseAt: Long? = null,
    val lastExpenseAt: Long? = null,
    val friends: Int = 0,
    /** Only the user's own. */
    val categories: Int = 0,
) {
    operator fun get(kind: DataKind): Int = kinds[kind] ?: 0

    val events: Int get() = this[DataKind.PLANS] - trips - groups
    val splits: Int get() = this[DataKind.SHARED_COSTS] - paybacks

    /** As the import counts what is in a backup of all this ([BackupContents.entries]). */
    val entries: Int get() = kinds.values.sum() + friends + categories

    /** Friends and own categories can only go with everything else, but they are worth a backup too. */
    val isNothingRecorded: Boolean get() = entries == 0
}

/** Removes data from this phone. Each call removes everything it is asked to, or nothing (REQ-MORE-5 R11). */
interface ClearDataRepository {
    fun observeAmounts(): Flow<DataAmounts>

    /** Another value after every change of what a backup holds (REQ-MORE-5 R7). It says nothing about the data. */
    fun observeVersion(): Flow<String>

    /**
     * [inCloudToo] records what goes as deletions, so that the next sync takes them to Drive and to every other phone
     * (R24). Without it this phone alone forgets the entries, and sync has to be off before.
     */
    suspend fun clear(
        kinds: Set<DataKind>,
        inCloudToo: Boolean = false,
    ): Result<Unit>

    /**
     * Every entry, friend and own category, but no setting, name, picture or PIN. What Drive and other phones have
     * stays; this phone goes on as a new one. Sync has to be off before. With [unchangedSince], a moment of
     * [SyncRowRepository.observeChanges], nothing is removed when something was changed later; the answer is false then.
     */
    suspend fun clearRecords(unchangedSince: Long? = null): Result<Boolean>

    /** Every entry, friend, own category, setting, the profile and the PIN. */
    suspend fun clearAll(): Result<Unit>
}
