package com.arduia.expense.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** What the user has to say before what is on this phone and a saved profile become one. */
sealed interface SignInQuestion {
    /** A profile was found, and [amounts] were recorded here without it. [name] is the one in the profile. */
    data class Add(
        val name: String?,
        val amounts: DataAmounts,
    ) : SignInQuestion

    /** The records here stayed from another profile; they are never added to this one. */
    data class OtherProfile(
        val name: String?,
        val amounts: DataAmounts,
    ) : SignInQuestion

    data object Adding : SignInQuestion

    /** Nothing was changed yet. [need] is what the user can do about it. */
    data class NotAdded(
        val need: CloudNeed?,
    ) : SignInQuestion
}

/** Whether the account itself is in the user's cloud. */
enum class AccountKept {
    /** Not known yet, which is not the same as not saved. */
    LOOKING,
    SAVED,

    /** Nothing is kept in the cloud, by choice or without a sign-in. */
    OFF,
    NO_ACCESS,
    PIN_NEEDED,

    /** Waits for a connection. */
    WAITING,
    FAILED,
}

/** The account in the user's own cloud, and how a phone joins one that is there already. */
interface AccountCloud {
    /** Null while there is nothing to ask. */
    val question: StateFlow<SignInQuestion?>

    val kept: Flow<AccountKept>

    /** Adds what was recorded here to the profile; also the next try after [SignInQuestion.NotAdded]. */
    suspend fun add()

    /** Goes on with the profile alone: the records leave this phone. Only after the user has a backup of them. */
    suspend fun goOnWithoutRecords()

    /** Stays without the profile, as before the sign-in. */
    suspend fun decline()

    /** Keeps every sync of the records from running until [release]; the records stay chosen for the cloud. */
    suspend fun hold()

    suspend fun release()

    /** Saves the account and reads it back from the cloud; only then it is [CloudSave.Saved]. */
    suspend fun save(): CloudSave
}
