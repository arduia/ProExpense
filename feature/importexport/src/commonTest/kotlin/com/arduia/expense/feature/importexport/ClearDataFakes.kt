package com.arduia.expense.feature.importexport

import com.arduia.expense.data.AccountBackup
import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudBackupFiles
import com.arduia.expense.data.CloudBackups
import com.arduia.expense.data.CloudCheck
import com.arduia.expense.data.CloudClearing
import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudRecords
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.LastBackup
import com.arduia.expense.data.LastBackupStore
import com.arduia.expense.data.NewCloudBackup
import com.arduia.expense.data.Result
import com.arduia.expense.data.StartOverMark
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

internal val SOME =
    DataAmounts(kinds = mapOf(DataKind.EXPENSES to 412, DataKind.LOANS to 6, DataKind.PLANS to 0), friends = 9)

/** What was done, in order, by all the fakes of one phone. */
internal class FakePhoneData(
    amounts: DataAmounts? = SOME,
) : ClearDataRepository {
    val log = mutableListOf<String>()
    val amounts = MutableStateFlow(amounts)
    val version = MutableStateFlow(1)
    var hold: CompletableDeferred<Unit>? = null
    var error: Result.Error? = null

    fun change() {
        version.value++
    }

    override fun observeAmounts(): Flow<DataAmounts> = amounts.filterNotNull()

    override fun observeVersion(): Flow<String> = version.map { "v$it" }

    override suspend fun clear(
        kinds: Set<DataKind>,
        inCloudToo: Boolean,
    ): Result<Unit> {
        hold?.await()
        error?.let { return it }
        log += "clear ${kinds.joinToString()}" + if (inCloudToo) ", in the cloud too" else ""
        amounts.value = amounts.value?.let { now -> now.copy(kinds = now.kinds.mapValues { if (it.key in kinds) 0 else it.value }) }
        change()
        return Result.Success(Unit)
    }

    override suspend fun clearRecords(unchangedSince: Long?): Result<Boolean> = Result.Success(true)

    override suspend fun clearAll(): Result<Unit> {
        hold?.await()
        error?.let { return it }
        log += "clear all"
        amounts.value = DataAmounts()
        change()
        return Result.Success(Unit)
    }
}

internal class FakeRecordsCopy(
    private val log: MutableList<String>,
    var on: Boolean = true,
) : CloudRecords {
    override suspend fun isOn() = on

    override suspend fun hasAccount() = true

    override suspend fun turnOff() {
        on = false
        log += "sync off"
    }

    override suspend fun removeAccount() {
        on = false
        log += "signed out"
    }
}

internal class FakeCloudBackup : CloudBackup {
    override val place = MutableStateFlow<CloudPlace>(CloudPlace.SignedIn("maya@example.com", waiting = 3))
    var answer: CloudSave = CloudSave.Saved
    var deletion = CloudDeletion.DONE
    var hold: CompletableDeferred<Unit>? = null
    var whileSaving: () -> Unit = {}
    var saves = 0
    var deletions = 0
    var signIns = 0

    var isRecordsAsked: Boolean? = null

    override suspend fun signIn(keepRecords: Boolean) {
        isRecordsAsked = keepRecords
        signIns++
    }

    override suspend fun saveNow(): CloudSave {
        saves++
        hold?.await()
        whileSaving()
        return answer
    }

    override suspend fun otherPhones() = listOf("Pixel 7")

    override suspend fun deleteCopy(): CloudDeletion {
        deletions++
        hold?.await()
        return deletion
    }
}

internal class FakeAccountBackup(
    var saved: String? = null,
) : AccountBackup {
    val adopted = mutableListOf<String>()

    override suspend fun export(): String? = saved

    override suspend fun adopt(saved: String): Boolean = adopted.add(saved)
}

internal class FakeBackupFiles : BackupFiles {
    var canMake = true
    var isSameAtPlace = true
    var hold: CompletableDeferred<Unit>? = null
    val passwords = mutableListOf<String>()
    val locked = mutableListOf<Boolean>()
    val discarded = mutableListOf<BackupFile>()

    override suspend fun make(
        files: Map<String, String>,
        password: String,
        version: String,
        isLocked: Boolean,
    ): BackupFile? {
        passwords += password
        locked += isLocked
        hold?.await()
        return BackupFile("/cache/a.zip", "a.zip", "abc", password.isNotEmpty(), version).takeIf { canMake }
    }

    override suspend fun save(
        file: BackupFile,
        place: String,
    ): Boolean {
        hold?.await()
        return isSameAtPlace
    }

    override suspend fun read(file: BackupFile) = file.name.encodeToByteArray()

    override fun discard(file: BackupFile) {
        discarded += file
    }
}

internal class FakeCloudFiles : CloudBackupFiles {
    var answer: CloudSave = CloudSave.Saved
    var hold: CompletableDeferred<Unit>? = null
    val saved = mutableListOf<NewCloudBackup>()
    var found: CloudBackups = CloudBackups.Found(emptyList())
    var content: Result<ByteArray> = Result.Success(byteArrayOf(1))
    var canDelete = true
    val asked = mutableListOf<Boolean>()

    override suspend fun list(mayAsk: Boolean): CloudBackups {
        asked += mayAsk
        hold?.await()
        return found
    }

    override suspend fun save(backup: NewCloudBackup): CloudSave {
        hold?.await()
        if (answer == CloudSave.Saved) saved += backup
        return answer
    }

    override suspend fun open(id: String): Result<ByteArray> {
        hold?.await()
        return content
    }

    override suspend fun delete(id: String): Boolean {
        hold?.await()
        if (canDelete) (found as? CloudBackups.Found)?.let { now -> found = CloudBackups.Found(now.files.filter { it.id != id }) }
        return canDelete
    }
}

internal class FakeClearing(
    private val log: MutableList<String>,
) : CloudClearing {
    var check: CloudCheck = CloudCheck.Ready(listOf("Galaxy A54"))
    var deletion = CloudDeletion.DONE
    var isSent = true
    var hold: CompletableDeferred<Unit>? = null
    var whilePreparing: () -> Unit = {}

    override suspend fun prepare(): CloudCheck {
        val answer = check
        log += "prepare"
        hold?.await()
        whilePreparing()
        return answer
    }

    override suspend fun clearEverything(): CloudDeletion {
        log += "clear the cloud"
        hold?.await()
        return deletion
    }

    override suspend fun sendDeletions(): Boolean {
        log += "send"
        hold?.await()
        return isSent
    }
}

internal class FakeLastBackup(
    backup: LastBackup? = null,
) : LastBackupStore {
    val backup = MutableStateFlow(backup)

    override fun observe(): Flow<LastBackup?> = backup

    override suspend fun save(backup: LastBackup): Result<Unit> {
        this.backup.value = backup
        return Result.Success(Unit)
    }

    override suspend fun forget(): Result<Unit> {
        backup.value = null
        return Result.Success(Unit)
    }
}

/** Opens a backup with "s3cret", or without a password when it has none. */
internal class FakeReader(
    var read: BackupRead = BackupRead.Opened(mapOf("expenses.csv" to "a")),
    var password: String = "",
) : BackupReader {
    val sources = mutableListOf<BackupSource>()
    var hold: CompletableDeferred<Unit>? = null

    override suspend fun read(
        source: BackupSource,
        password: String,
    ): BackupRead {
        sources += source
        hold?.await()
        return if (password == this.password) read else BackupRead.NeedsPassword
    }
}

internal class FakeMark(
    override var isSet: Boolean = false,
) : StartOverMark
