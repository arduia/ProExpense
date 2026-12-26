package com.arduia.expense.feature.sync.profile

import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.data.Result
import com.arduia.expense.domain.FRIEND_AVATAR_COUNT
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.feature.sync.DriveApiException
import com.arduia.expense.feature.sync.DriveConnection
import com.arduia.expense.feature.sync.DriveOfflineException
import com.arduia.expense.feature.sync.DriveRemoteDataSource
import com.arduia.expense.feature.sync.DriveSignInExpiredException

const val PROFILE_COPY_FILE = "profile.enc"

/** One round with the encrypted copy in the person's own Drive: read it, then replace it if the phone differs. */
internal class ProfileCopyExchange(
    private val connection: DriveConnection,
    private val google: GoogleServices,
    private val local: LocalProfile,
    private val onAllowed: suspend () -> Unit,
    private val onFirstRead: suspend (FoundProfile) -> Unit,
    private val onWritten: suspend () -> Unit,
) {
    /** A rejected token is dropped and asked for once more; that second answer is final. */
    suspend fun update(mayAsk: Boolean): ProfileCopyStatus {
        val answer = tryOnce(mayAsk) ?: tryOnce(mayAsk)
        return answer ?: ProfileCopyStatus.FAILED
    }

    /** Null when Drive did not accept the token Google gave. */
    private suspend fun tryOnce(mayAsk: Boolean): ProfileCopyStatus? =
        when (val answer = connection.access(mayAsk)) {
            DriveAccessResult.NotGiven -> ProfileCopyStatus.NEEDS_PERMISSION
            DriveAccessResult.Offline -> ProfileCopyStatus.OFFLINE
            DriveAccessResult.Failed -> ProfileCopyStatus.FAILED
            is DriveAccessResult.Granted -> {
                onAllowed()
                val done = exchange(google.drive.open(answer.token))
                if (done == null) connection.discard(answer.token)
                done
            }
        }

    /** Null when Drive did not accept the token. */
    private suspend fun exchange(folder: DriveRemoteDataSource): ProfileCopyStatus? {
        val accountId = connection.account?.id ?: return ProfileCopyStatus.OFF
        val stored = readCopy(folder, accountId)
        return when (stored) {
            is Stored.Problem -> stored.status
            Stored.Newer -> ProfileCopyStatus.NEWER_VERSION
            is Stored.Copy -> {
                val firstCheck = connection.account?.checked == false
                if (firstCheck) {
                    onFirstRead(stored.profile)
                }
                val restored = firstCheck && !stored.profile.isEmpty()
                val problem = if (local.isSetUp()) writeCopy(folder, accountId, stored) else null
                when {
                    problem == null -> if (restored) ProfileCopyStatus.RESTORED else ProfileCopyStatus.ON
                    else -> problem.status
                }
            }
        }
    }

    private suspend fun readCopy(
        folder: DriveRemoteDataSource,
        accountId: String,
    ): Stored =
        when (val files = folder.listFiles()) {
            is Result.Error -> files.asProblem()
            is Result.Success -> {
                val file = files.data.firstOrNull { it.name == PROFILE_COPY_FILE }
                val content = file?.let { folder.download(it.id) }
                when (content) {
                    null -> Stored.Copy(fileId = null)
                    is Result.Error -> content.asProblem()
                    is Result.Success -> opened(file.id, google.cipher.open(content.data, accountId))
                }
            }
        }

    /** A damaged file holds nothing to keep, so it counts as empty and the next save replaces it (D4). */
    private fun opened(
        fileId: String,
        copy: OpenedCopy,
    ): Stored =
        when (copy) {
            OpenedCopy.NewerVersion -> Stored.Newer
            OpenedCopy.Unreadable -> Stored.Copy(fileId)
            is OpenedCopy.Content -> {
                val profile = ProfileFile.decode(copy.bytes)?.usable() ?: FoundProfile()
                Stored.Copy(fileId, profile, copy.bytes)
            }
        }

    private suspend fun writeCopy(
        folder: DriveRemoteDataSource,
        accountId: String,
        stored: Stored.Copy,
    ): Stored.Problem? {
        val plain = local.read()?.let(ProfileFile::encode)
        val problem =
            when {
                plain == null -> Stored.Problem(ProfileCopyStatus.FAILED)
                plain.contentEquals(stored.plain) -> null
                else -> {
                    val sealed = google.cipher.seal(plain, accountId)
                    (folder.upload(PROFILE_COPY_FILE, stored.fileId, sealed) as? Result.Error)?.asProblem()
                }
            }
        if (problem == null) onWritten()
        return problem
    }

    private sealed interface Stored {
        class Copy(
            val fileId: String?,
            val profile: FoundProfile = FoundProfile(),
            val plain: ByteArray? = null,
        ) : Stored

        data object Newer : Stored

        /** [status] is null when Drive did not accept the token. */
        class Problem(
            val status: ProfileCopyStatus?,
        ) : Stored
    }

    private fun Result.Error.asProblem(): Stored.Problem {
        val error = cause
        val forbidden = error is DriveApiException && error.status == HTTP_FORBIDDEN
        val status =
            when {
                forbidden || error is DriveSignInExpiredException -> null
                error is DriveOfflineException -> ProfileCopyStatus.OFFLINE
                else -> ProfileCopyStatus.FAILED
            }
        return Stored.Problem(status)
    }

    private companion object {
        const val HTTP_FORBIDDEN = 403
    }
}

private fun FoundProfile.isEmpty(): Boolean = name.isBlank() && picture == ProfilePicture.None && currencyCode == null

/** Values this app could not have saved itself are left out. */
private fun FoundProfile.usable(): FoundProfile {
    val avatar = picture as? ProfilePicture.Avatar
    return copy(
        name = name.trim().takeIf { it.length <= PROFILE_NAME_LIMIT }.orEmpty(),
        picture = if (avatar != null && avatar.index !in 0 until FRIEND_AVATAR_COUNT) ProfilePicture.None else picture,
    )
}
