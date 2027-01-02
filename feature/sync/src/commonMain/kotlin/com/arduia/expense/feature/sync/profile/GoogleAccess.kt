package com.arduia.expense.feature.sync.profile

import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.Result
import com.arduia.expense.feature.sync.DriveRemoteDataSource

/** Who signed in. [id] is Google's stable account id; [photoUrl] is used once and never stored. */
data class GoogleIdentity(
    val email: String,
    val id: String,
    val givenName: String? = null,
    val displayName: String? = null,
    val photoUrl: String? = null,
)

sealed interface IdentityResult {
    data class Success(
        val identity: GoogleIdentity,
    ) : IdentityResult

    data class Stopped(
        val problem: GoogleSignInProblem,
    ) : IdentityResult
}

/** The answer to a request for Google Drive's hidden app folder; the permission is never assumed. */
sealed interface DriveAccessResult {
    class Granted(
        val token: String,
    ) : DriveAccessResult

    /** Refused, left, only partly given, interrupted, or needing a screen when none may be shown. */
    data object NotGiven : DriveAccessResult

    data object Offline : DriveAccessResult

    data object Failed : DriveAccessResult
}

/** Platform seam for Google. Sign-in and the Drive permission are two separate requests (REQ-ONB-2 R4). */
interface GoogleAccess {
    val available: Boolean

    suspend fun identify(): IdentityResult

    /** Asks for this account's app folder only. [mayAsk] false never shows a screen. */
    suspend fun driveAccess(
        email: String?,
        mayAsk: Boolean,
    ): DriveAccessResult

    /** Drops a token Drive has rejected, so the next request gets a fresh one. */
    suspend fun discard(token: String)

    suspend fun forgetSignIn()
}

/** Opens Drive's app folder with a token that lives in memory only. */
fun interface DriveFolder {
    fun open(token: String): DriveRemoteDataSource
}

sealed interface OpenedCopy {
    class Content(
        val bytes: ByteArray,
    ) : OpenedCopy

    data object NewerVersion : OpenedCopy

    data object Unreadable : OpenedCopy
}

/** Encrypts the copy on the phone; [accountId] belongs to the signed-in account. */
interface ProfileCipher {
    fun seal(
        plain: ByteArray,
        accountId: String,
    ): ByteArray

    fun open(
        sealed: ByteArray,
        accountId: String,
    ): OpenedCopy
}

/** Whether the user has settled what happens to the records that were on this phone before the sign-in. */
enum class SignInStep {
    /** Also every account of an earlier version. */
    SETTLED,

    /** Drive was not read yet. */
    NEW,

    /** The question is open. Closing the app then leaves everything as before the sign-in. */
    ASKED,
}

data class StoredGoogleAccount(
    val email: String,
    val id: String,
    val copyOn: Boolean,
    /** Records are kept in Drive too. The user turns this on, never a sign-in for the profile (REQ-SYNC-2 R4). */
    val recordsOn: Boolean = false,
    /** Drive was read once for this account. Until then nothing in Drive is replaced. */
    val checked: Boolean = false,
    /** The phone has something the copy does not have yet. */
    val pending: Boolean = false,
    val choices: ProfileChoices = ProfileChoices(),
    /** False while a record connection of an earlier version may still have to be taken over (REQ-SYNC-2 R14). */
    val converted: Boolean = true,
    val step: SignInStep = SignInStep.SETTLED,
)

interface GoogleAccountStore {
    suspend fun read(): StoredGoogleAccount?

    suspend fun write(account: StoredGoogleAccount): Result<Unit>

    suspend fun clear()
}

/** The account's photo, already square and small; null when there is none or it cannot be used. */
fun interface GooglePhotoSource {
    suspend fun fetch(url: String): ByteArray?
}
