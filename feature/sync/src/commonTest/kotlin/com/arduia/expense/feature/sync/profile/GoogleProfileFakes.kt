package com.arduia.expense.feature.sync.profile

import com.arduia.expense.data.CurrencySettingsRepository
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.feature.sync.DriveRemoteDataSource
import com.arduia.expense.feature.sync.RemoteFile
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeAccess(
    override val available: Boolean = true,
) : GoogleAccess {
    var identity: IdentityResult = IdentityResult.Success(MAYA)
    var identityGate: CompletableDeferred<Unit>? = null
    var grants = ArrayDeque<DriveAccessResult>()
    var standing: DriveAccessResult = DriveAccessResult.Granted("token")
    val asked = mutableListOf<Boolean>()
    val emails = mutableListOf<String?>()
    val discarded = mutableListOf<String>()
    var identifyCalls = 0

    /** Answers after a moment, so the state before the answer exists. */
    var answersLater = false
    var forgotten = false

    override suspend fun identify(): IdentityResult {
        identifyCalls++
        identityGate?.await()
        return identity
    }

    override suspend fun driveAccess(
        email: String?,
        mayAsk: Boolean,
    ): DriveAccessResult {
        asked += mayAsk
        emails += email
        if (answersLater) delay(1)
        return grants.removeFirstOrNull() ?: standing
    }

    override suspend fun discard(token: String) {
        discarded += token
    }

    override suspend fun forgetSignIn() {
        forgotten = true
    }

    companion object {
        val MAYA = GoogleIdentity("maya@example.com", "1001", "Maya", "Maya Chen", "https://lh3.googleusercontent.com/a/x=s96-c")
    }
}

internal class FakeFolder : DriveRemoteDataSource {
    val files = mutableMapOf<String, ByteArray>()
    val uploads = mutableListOf<String>()
    var requests = 0
    var listGate: CompletableDeferred<Unit>? = null
    val listErrors = ArrayDeque<Throwable>()
    var uploadError: Throwable? = null

    override suspend fun listFiles(): Result<List<RemoteFile>> {
        requests++
        listGate?.await()
        listErrors.removeFirstOrNull()?.let { return Result.Error("list", it) }
        return Result.Success(files.keys.map { RemoteFile("id-$it", it) })
    }

    override suspend fun download(fileId: String): Result<ByteArray> = Result.Success(files.getValue(fileId.removePrefix("id-")))

    override suspend fun upload(
        name: String,
        existingFileId: String?,
        bytes: ByteArray,
    ): Result<RemoteFile> {
        uploadError?.let { return Result.Error("upload", it) }
        uploads += name
        files[name] = bytes
        return Result.Success(RemoteFile("id-$name", name))
    }
}

/** Marks the bytes so a test sees whether something left the phone without the cipher. */
internal object MarkingCipher : ProfileCipher {
    const val SEALED: Byte = 1
    const val NEWER: Byte = 9

    override fun seal(
        plain: ByteArray,
        accountId: String,
    ): ByteArray = byteArrayOf(SEALED) + plain

    override fun open(
        sealed: ByteArray,
        accountId: String,
    ): OpenedCopy =
        when (sealed.firstOrNull()) {
            SEALED -> OpenedCopy.Content(sealed.copyOfRange(1, sealed.size))
            NEWER -> OpenedCopy.NewerVersion
            else -> OpenedCopy.Unreadable
        }
}

internal class FakeAccounts(
    var stored: StoredGoogleAccount? = null,
) : GoogleAccountStore {
    override suspend fun read(): StoredGoogleAccount? = stored

    var writeFails = false

    override suspend fun write(account: StoredGoogleAccount): Result<Unit> {
        if (writeFails) return Result.Error("write")
        stored = account
        return Result.Success(Unit)
    }

    override suspend fun clear() {
        stored = null
    }
}

internal class FakePhone(
    var name: String = "",
    picture: ProfilePicture = ProfilePicture.None,
    var setUp: Boolean = false,
) : ProfileRepository,
    CurrencySettingsRepository {
    val picture = MutableStateFlow(picture)
    var currency: CurrencyCode? = null

    override suspend fun setDisplayName(name: String): Result<Unit> = saveProfile(name, null)

    override suspend fun getDisplayName(): Result<String> = Result.Success(name)

    override fun observePicture() = picture

    override suspend fun saveProfile(
        name: String,
        picture: ProfilePicture?,
    ): Result<Unit> {
        this.name = name
        picture?.let { this.picture.value = it }
        return Result.Success(Unit)
    }

    override suspend fun fillEmpty(
        name: String,
        picture: ProfilePicture,
    ): Result<Boolean> {
        val fillsName = this.name.isBlank() && name.isNotBlank()
        val fillsPicture = this.picture.value == ProfilePicture.None && picture != ProfilePicture.None
        if (fillsName) this.name = name
        if (fillsPicture) this.picture.value = picture
        return Result.Success(fillsName || fillsPicture)
    }

    override suspend fun isOnboardingComplete(): Result<Boolean> = Result.Success(setUp)

    override suspend fun setOnboardingComplete(): Result<Unit> {
        setUp = true
        return Result.Success(Unit)
    }

    override suspend fun getHomeCurrency(): Result<CurrencyCode?> = Result.Success(currency)

    override suspend fun setHomeCurrency(currency: CurrencyCode): Result<Unit> {
        this.currency = currency
        return Result.Success(Unit)
    }
}
