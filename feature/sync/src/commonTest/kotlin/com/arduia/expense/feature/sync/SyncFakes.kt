package com.arduia.expense.feature.sync

import com.arduia.expense.data.MergeReport
import com.arduia.expense.data.Result
import com.arduia.expense.data.SegmentCipher
import com.arduia.expense.data.SegmentRows
import com.arduia.expense.data.SyncDataRepository
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncFile
import com.arduia.expense.data.SyncRowRepository
import com.arduia.expense.data.SyncStatus
import com.arduia.expense.data.SyncStatusRepository
import com.arduia.expense.data.UnsentEntries
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow

/** Drive's private folder as the API shows it: IDs, a checksum per content, and a list of what happened. */
internal class FakeDrive : DriveRemoteDataSource {
    private class Stored(
        val name: String,
        val label: String?,
        val createdAt: String,
        var bytes: ByteArray,
        val backup: BackupMark? = null,
    )

    private val stored = linkedMapOf<String, Stored>()
    private val log = mutableListOf<String>()
    private var nextId = 1

    /** Names, in order; a replaced file is named by the name it was created with. */
    val uploads = mutableListOf<String>()
    val downloads = mutableListOf<String>()

    /** Bytes that went over the line in either direction, without the headers. */
    var traffic = 0
    var listings = 0
    var listError: Result.Error? = null
    var uploadError: Result.Error? = null
    var tokenError: Result.Error? = null
    var listGate: CompletableDeferred<Unit>? = null
    var beforeUpload: suspend () -> Unit = {}
    var beforeDownload: suspend () -> Unit = {}

    val names get() = stored.values.map { it.name }
    val everything get() = stored.values.map { Triple(it.name, it.label, it.bytes) }
    val segmentIds get() = stored.filterValues { it.label != null }.keys.toList()

    fun text(name: String) =
        stored.values
            .firstOrNull { it.name == name }
            ?.bytes
            ?.decodeToString()

    fun put(
        name: String,
        text: String,
    ) {
        remove(name)
        add(name, null, text.encodeToByteArray())
    }

    fun remove(name: String) =
        stored.filterValues { it.name == name }.keys.toList().forEach {
            stored -= it
            log += it
        }

    fun removeId(id: String) {
        stored -= id
        log += id
    }

    fun bytesOf(id: String) = stored.getValue(id).bytes

    fun damage(
        id: String,
        change: (ByteArray) -> ByteArray,
    ) {
        stored.getValue(id).let { it.bytes = change(it.bytes) }
        log += id
    }

    private fun add(
        name: String,
        label: String?,
        bytes: ByteArray,
        backup: BackupMark? = null,
    ): String {
        val id = "id${nextId++}"
        stored[id] = Stored(name, label, "2026-12-01T10:00:00.${nextId.toString().padStart(6, '0')}Z", bytes, backup)
        log += id
        return id
    }

    private fun Map.Entry<String, Stored>.toRemote() = remote(key, value)

    private fun remote(
        id: String,
        file: Stored,
    ) = RemoteFile(id, file.name, file.label, file.bytes.contentHashCode().toString(), file.createdAt, file.backup)

    override suspend fun listFiles(): Result<List<RemoteFile>> {
        listGate?.await()
        listings++
        return listError ?: Result.Success(stored.map { it.toRemote() }.also { traffic += it.size * ENTRY_BYTES })
    }

    override suspend fun download(fileId: String): Result<ByteArray> {
        beforeDownload()
        val file = stored[fileId] ?: return Result.Error("gone", DriveApiException(404))
        downloads += file.name
        traffic += file.bytes.size
        return Result.Success(file.bytes)
    }

    override suspend fun upload(
        name: String,
        existingFileId: String?,
        bytes: ByteArray,
        label: String?,
    ): Result<RemoteFile> {
        beforeUpload()
        uploadError?.let { return it }
        traffic += bytes.size + ENTRY_BYTES
        val id =
            if (existingFileId == null) {
                add(name, label, bytes)
            } else {
                val file = stored[existingFileId] ?: return Result.Error("gone", DriveApiException(404))
                file.bytes = bytes
                log += existingFileId
                existingFileId
            }
        val file = stored.getValue(id)
        uploads += file.name
        return Result.Success(remote(id, file))
    }

    /** What arrives instead of what was sent. */
    var spoil: (ByteArray) -> ByteArray = { it }

    override suspend fun uploadLarge(
        name: String,
        bytes: ByteArray,
        mark: BackupMark,
    ): Result<RemoteFile> {
        beforeUpload()
        uploadError?.let { return it }
        val id = add(name, null, spoil(bytes), mark)
        return Result.Success(remote(id, stored.getValue(id)))
    }

    var beforeDelete: suspend (name: String?) -> Unit = {}
    var deleteError: Result.Error? = null

    override suspend fun delete(fileId: String): Result<Unit> {
        beforeDelete(stored[fileId]?.name)
        deleteError?.let { return it }
        removeId(fileId)
        return Result.Success(Unit)
    }

    override suspend fun startToken(): Result<String> = Result.Success(log.size.toString())

    override suspend fun changesSince(token: String): Result<RemoteChanges> {
        listGate?.await()
        (tokenError ?: listError)?.let { return it }
        val ids = log.drop(token.toInt()).toSet()
        traffic += (ids.size + 1) * ENTRY_BYTES
        val (there, gone) = ids.partition { it in stored }
        return Result.Success(RemoteChanges(there.map { remote(it, stored.getValue(it)) }, gone.toSet(), log.size.toString()))
    }

    private companion object {
        /** One file in an answer of Drive: ID, name, checksum, time and label as JSON. */
        const val ENTRY_BYTES = 350
    }
}

/** The readable files of the format before. */
internal class FakeOldCopy : SyncDataRepository {
    var merged: Map<String, String>? = null
    var mergeGate: CompletableDeferred<Unit>? = null

    override suspend fun exportFiles(): Result<Map<String, String>> = Result.Success(emptyMap())

    override suspend fun mergeRemote(files: Map<String, String>): Result<MergeReport> {
        mergeGate?.await()
        merged = files
        return Result.Success(MergeReport(received = files.size, toSend = 2))
    }

    override fun observeChangeToken(): Flow<Long> = emptyFlow()
}

/** A phone's rows as plain text per segment. */
internal class FakeRows(
    private val phone: String = "phone-a",
) : SyncRowRepository {
    val changes = MutableStateFlow(0L)
    val segments = mutableMapOf<String, MutableList<String>>()
    val received = mutableListOf<String>()
    val known = linkedMapOf<String, SyncFile>()
    private val unsent = mutableSetOf<String>()
    private var token: String? = null

    fun add(
        segment: String,
        row: String,
    ) {
        segments.getOrPut(segment) { mutableListOf() } += row
        unsent += segment
        changes.value++
    }

    override fun observeChanges(): Flow<Long> = changes

    override suspend fun phoneId() = phone

    var name: String? = null

    override suspend fun nameThisPhone(name: String) {
        this.name = name
    }

    override suspend fun driveToken() = token

    override suspend fun setDriveToken(token: String?) {
        this.token = token
    }

    override suspend fun files() = known.values.toList()

    override suspend fun saveFile(file: SyncFile) {
        known[file.id] = file
        if (file.owner == phone && file.sentThrough > 0) unsent -= file.segment
    }

    override suspend fun forgetFile(fileId: String) {
        known.remove(fileId)?.takeIf { it.owner == phone }?.let { unsent += it.segment }
    }

    override suspend fun forgetFiles() {
        known.clear()
        token = null
        unsent += segments.keys
    }

    override suspend fun merge(
        file: SyncFile,
        rows: List<String>,
    ): Result<Int> {
        if (rows.any { it == BAD_ROW }) return Result.Error("bad row")
        received += rows
        saveFile(file)
        return Result.Success(rows.size)
    }

    override suspend fun settle() = Unit

    override suspend fun segmentsToSend() =
        (unsent + files().filter { it.owner == phone && it.sentThrough == 0L }.map { it.segment }).toList()

    /** The answer takes as long as a test wants, so the states in between exist. */
    var askGate: CompletableDeferred<Unit>? = null
    var askError: Exception? = null
    var asked = 0

    override suspend fun hasSomethingToSend(): Boolean {
        asked++
        askGate?.await()
        askError?.let { throw it }
        return segmentsToSend().isNotEmpty()
    }

    override suspend fun read(segment: String) =
        segments[segment].orEmpty().let { SegmentRows(it.toList(), through = 1, changes = it.size) }

    override suspend fun unsent() = UnsentEntries(segmentsToSend().sumOf { segments[it].orEmpty().size })

    var others = listOf<String>()

    override suspend fun otherPhones() = others

    companion object {
        const val BAD_ROW = "bad"
    }
}

/** Good enough to tell keys and contents apart; the real one is tested in `androidUnitTest`. */
internal class FakeCipher(
    private var seed: Int = 1,
) : SegmentCipher {
    override fun random(size: Int): ByteArray = ByteArray(size) { (seed + it).toByte() }.also { seed += 7 }

    override fun hash(
        key: ByteArray,
        data: ByteArray,
    ): ByteArray {
        val start = key.contentHashCode() * 31 + data.contentHashCode()
        return ByteArray(SegmentCipher.KEY_BYTES) { (start ushr it % 4 * 8).toByte() }
    }

    override fun stretch(
        pin: String,
        salt: ByteArray,
        rounds: Int,
    ): ByteArray = hash(pin.encodeToByteArray(), salt)

    override fun seal(
        plain: ByteArray,
        key: ByteArray,
        nonce: ByteArray,
        bound: ByteArray,
    ): ByteArray = plain.map { (it.toInt() xor MASK).toByte() }.toByteArray() + tag(plain, key, nonce, bound)

    override fun open(
        sealed: ByteArray,
        key: ByteArray,
        nonce: ByteArray,
        bound: ByteArray,
    ): ByteArray? {
        val plain = sealed.copyOf(sealed.size - SegmentCipher.TAG_BYTES).map { (it.toInt() xor MASK).toByte() }.toByteArray()
        val tag = sealed.copyOfRange(plain.size, sealed.size)
        return plain.takeIf { tag.contentEquals(tag(plain, key, nonce, bound)) }
    }

    private fun tag(
        plain: ByteArray,
        key: ByteArray,
        nonce: ByteArray,
        bound: ByteArray,
    ) = hash(key + nonce + bound, plain).copyOf(SegmentCipher.TAG_BYTES)

    override fun compress(plain: ByteArray): ByteArray = plain

    override fun expand(compressed: ByteArray): ByteArray = compressed

    private companion object {
        const val MASK = 0x5A
    }
}

internal class FakeLocalKeys(
    var held: HeldKey? = null,
) : LocalKeyStore,
    PinTryStore {
    var kept = PinTries()

    override suspend fun tries() = kept

    override suspend fun keepTries(tries: PinTries) {
        kept = tries
    }

    override suspend fun read() = held

    override suspend fun write(key: HeldKey): Boolean {
        held = key
        return true
    }

    override suspend fun clear() {
        held = null
    }
}

internal fun fakeParts(
    rows: SyncRowRepository = FakeRows().apply { add("2026-12", "lunch") },
    old: SyncDataRepository = FakeOldCopy(),
    local: LocalKeyStore = FakeLocalKeys(),
    cipher: SegmentCipher = FakeCipher(),
    accountId: String? = "1001",
    phoneName: String = "Pixel 9",
    onForgotten: suspend () -> Unit = {},
) = SyncParts(rows, SyncKeyStore(local, cipher, onForgotten) { accountId }, cipher, LegacyDriveImport(old)) { phoneName }

internal class FakeStatus : SyncStatusRepository {
    private val flow = MutableStateFlow(SyncStatus())
    override val status: StateFlow<SyncStatus> = flow
    var success: Triple<Int, Int, Long>? = null
    var failure: SyncFailureKind? = null

    override fun setAuto(enabled: Boolean) {
        flow.value = flow.value.copy(autoEnabled = enabled)
    }

    override fun setWifiOnly(wifiOnly: Boolean) {
        flow.value = flow.value.copy(wifiOnly = wifiOnly)
    }

    override fun recordSuccess(
        sent: Int,
        received: Int,
        atEpochMillis: Long,
        damagedFiles: Int,
    ) {
        success = Triple(sent, received, atEpochMillis)
        val isFirst = flow.value.lastSuccessAtEpochMillis == null && received > 0
        flow.value =
            flow.value.copy(
                lastSuccessAtEpochMillis = atEpochMillis,
                lastSent = sent,
                lastReceived = received,
                lastWasFirstSync = isFirst,
                damagedFiles = damagedFiles,
                lastFailure = null,
                pinNeeded = false,
            )
    }

    override fun recordFailure(
        kind: SyncFailureKind,
        atEpochMillis: Long,
    ) {
        failure = kind
        val pinNeeded = flow.value.pinNeeded || kind == SyncFailureKind.PIN_NEEDED
        flow.value =
            flow.value.copy(
                lastFailure = kind,
                lastFailureAtEpochMillis = atEpochMillis,
                pinNeeded = pinNeeded,
                isCopyDeleted = flow.value.isCopyDeleted || kind == SyncFailureKind.COPY_DELETED,
            )
    }

    override fun pinEntered() {
        val left = flow.value.lastFailure.takeIf { it != SyncFailureKind.PIN_NEEDED }
        flow.value = flow.value.copy(lastFailure = left, pinNeeded = false)
    }

    override fun copyWanted() {
        flow.value = flow.value.copy(isCopyDeleted = false, isDeletionOpen = false)
    }

    override fun copyDeletionSeen() {
        flow.value = flow.value.copy(isCopyDeleted = false)
    }

    override fun setDeletionOpen(isOpen: Boolean) {
        flow.value = flow.value.copy(isDeletionOpen = isOpen)
    }

    override fun reset() {
        flow.value = SyncStatus()
    }

    override fun keepEarlierDefaults() = Unit
}
