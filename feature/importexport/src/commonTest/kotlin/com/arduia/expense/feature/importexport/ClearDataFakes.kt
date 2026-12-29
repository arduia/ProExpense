package com.arduia.expense.feature.importexport

import com.arduia.expense.data.ClearDataRepository
import com.arduia.expense.data.CloudBackup
import com.arduia.expense.data.CloudDeletion
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.CloudRecords
import com.arduia.expense.data.CloudSave
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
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

    override suspend fun clear(kinds: Set<DataKind>): Result<Unit> {
        hold?.await()
        error?.let { return it }
        log += "clear ${kinds.joinToString()}"
        amounts.value = amounts.value?.let { now -> now.copy(kinds = now.kinds.mapValues { if (it.key in kinds) 0 else it.value }) }
        change()
        return Result.Success(Unit)
    }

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

    override suspend fun signIn() {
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

internal class FakeBackupFiles : BackupFiles {
    var canMake = true
    var isSameAtPlace = true
    var hold: CompletableDeferred<Unit>? = null
    val passwords = mutableListOf<String>()
    val discarded = mutableListOf<BackupFile>()

    override suspend fun make(
        files: Map<String, String>,
        password: String,
        version: String,
    ): BackupFile? {
        passwords += password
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

    override fun discard(file: BackupFile) {
        discarded += file
    }
}

internal class FakeMark(
    override var isSet: Boolean = false,
) : StartOverMark
