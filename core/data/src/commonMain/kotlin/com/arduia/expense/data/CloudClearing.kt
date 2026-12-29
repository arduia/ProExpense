package com.arduia.expense.data

/** Whether the cloud can be cleared together with this phone (REQ-MORE-5 R22, R26). */
sealed interface CloudCheck {
    /** Everything in the cloud is on this phone too. [otherPhones] used the copy; there may be none. */
    data class Ready(
        val otherPhones: List<String> = emptyList(),
    ) : CloudCheck

    /** [CloudNeed.RECORDS]: nothing is kept there. */
    data class NotPossible(
        val need: CloudNeed,
    ) : CloudCheck

    /** A part of the copy cannot be read, so it could not be saved first. */
    data object Damaged : CloudCheck

    data object Failed : CloudCheck
}

/** Clearing the cloud together with this phone (REQ-MORE-5 R22-R28). Backups there always stay. */
interface CloudClearing {
    /** Brings everything in the cloud to this phone. Nothing is removed anywhere. */
    suspend fun prepare(): CloudCheck

    /** Deletes the records and the profile in the cloud for good. This phone keeps everything. */
    suspend fun clearEverything(): CloudDeletion

    /** Takes the deletions of this phone to the cloud; false when they follow at a later sync. */
    suspend fun sendDeletions(): Boolean
}
