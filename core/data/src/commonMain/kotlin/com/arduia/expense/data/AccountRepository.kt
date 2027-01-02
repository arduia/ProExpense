package com.arduia.expense.data

import com.arduia.expense.domain.Account
import com.arduia.expense.domain.PhotoVisibility
import kotlinx.coroutines.flow.Flow

/** The account as it goes into a backup that is locked with a password. */
interface AccountBackup {
    /** Null without an account. It holds the secret key: never write it anywhere that is not locked. */
    suspend fun export(): String?

    /** Makes the saved account the one of this phone. False when it is damaged; then nothing changes. */
    suspend fun adopt(saved: String): Boolean
}

/** One file of an account in the cloud, opened. */
data class AccountFile(
    val id: String,
    val text: String,
)

/** [replaces] is the file this one takes the place of; null for a new one. */
data class AccountUpload(
    val replaces: String?,
    val text: String,
)

/**
 * The account as files in the user's own cloud: one for each key, so that two phones never overwrite each other. They
 * hold secret keys and have to be locked before they leave the phone. Files come in the order they were made.
 */
interface AccountCopies {
    /** The id of the account the files belong to; null when none of them can be used. */
    fun accountIn(files: List<AccountFile>): String?

    /**
     * What the cloud still needs from this phone. When the files belong to another account, this phone's key joins that
     * one, with a proof of both keys; [summary] says what was recorded here. Nothing changes on the phone yet.
     */
    suspend fun missing(
        files: List<AccountFile>,
        summary: String? = null,
    ): AccountUpload?

    /** Makes the account in [files] the one of this phone. False when they hold none. Repeating it changes nothing. */
    suspend fun take(files: List<AccountFile>): Boolean

    /** The cloud does not have it any more, or it is another cloud now. */
    suspend fun markUnsaved()
}

/** The account of this app's user. It exists from the first start, with or without a login. */
interface AccountRepository {
    /** Null only until [ensure] made it. */
    fun observe(): Flow<Account?>

    /** The account of this phone's key; makes both when there are none. */
    suspend fun ensure(): Result<Account>

    /**
     * Another account with a key of its own; the one before is not kept on this phone. [keptFrom] is the saved account
     * whose records stay here, [keptAmounts] how much that is ([AmountsText]).
     */
    suspend fun startNew(
        keptFrom: String? = null,
        keptAmounts: String? = null,
    ): Result<Account>

    /** Empty removes it. */
    suspend fun setAccountName(name: String): Result<Unit>

    suspend fun setVisible(
        photo: PhotoVisibility,
        isEmailVisible: Boolean,
    ): Result<Unit>
}
