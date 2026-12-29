package com.arduia.expense.data

import kotlinx.coroutines.flow.Flow

/** What keeps the records from being saved in the cloud now; each has one action that solves it (REQ-MORE-5 R21). */
enum class CloudNeed {
    /** The app's own Online mode is off. */
    ONLINE_MODE,
    CONNECTION,

    /** Google asks for the permission again. */
    ACCESS,

    /** The copy is locked with a PIN this phone was not given. */
    COPY_PIN,
    APP_UPDATE,

    /** Signed in, but records are not kept there. */
    RECORDS,
}

/** The user's place in the cloud as a backup (REQ-MORE-5 R5). */
sealed interface CloudPlace {
    /** Not on this phone or in this build, so it is not offered. */
    data object Unavailable : CloudPlace

    data object Loading : CloudPlace

    data class SignedOut(
        val isSigningIn: Boolean = false,
        val need: CloudNeed? = null,
        /** The sign-in ended without an account. */
        val hasFailed: Boolean = false,
    ) : CloudPlace

    data class SignedIn(
        val email: String,
        val need: CloudNeed? = null,
        /** Changes that are not in the copy yet. */
        val waiting: Int = 0,
        /** The copy opens only with a PIN of its own. */
        val hasCopyPin: Boolean = false,
        /** Name and picture are kept there too. */
        val isProfileKept: Boolean = false,
    ) : CloudPlace
}

sealed interface CloudSave {
    /** Everything on this phone is in the copy, and every file of it can be read. */
    data object Saved : CloudSave

    data class NotPossible(
        val need: CloudNeed,
    ) : CloudSave

    /** A file of the copy cannot be read, so it is no proof. */
    data object Damaged : CloudSave

    data object Failed : CloudSave
}

enum class CloudDeletion {
    DONE,

    /** Nothing was changed. */
    OFFLINE,

    /** Google Drive did not take it; nothing was changed. */
    REFUSED,

    /** A part may be left; deleting again goes on from there. */
    NOT_FINISHED,
}

/** Saving to and deleting the user's copy in the cloud, for the screens that remove data (REQ-MORE-5 R5, R15, R21). */
interface CloudBackup {
    val place: Flow<CloudPlace>

    /** Without [keepRecords] only the account is there afterwards; nothing is synced because of it. */
    suspend fun signIn(keepRecords: Boolean = true)

    /** Turns records on when they are off, brings an existing copy here first and sends everything. */
    suspend fun saveNow(): CloudSave

    /** Names of the other phones that used the copy. */
    suspend fun otherPhones(): List<String>

    /** Deletes the records in the cloud for good and turns sync off; the entries on every phone stay (R15, R16). */
    suspend fun deleteCopy(): CloudDeletion
}
