package com.arduia.expense.feature.sync

import com.arduia.expense.data.BASE_SEGMENT
import com.arduia.expense.data.Result
import com.arduia.expense.data.SegmentCipher
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncFile
import com.arduia.expense.data.SyncRowRepository
import com.arduia.expense.data.isMonthSegment
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** What a sync works with; one object for the whole app. */
class SyncParts(
    val rows: SyncRowRepository,
    val keys: SyncKeyStore,
    val cipher: SegmentCipher,
    val legacy: LegacyDriveImport,
    val phoneName: PhoneName,
)

/** What this phone is called; it only goes to Drive, encrypted with the records. */
fun interface PhoneName {
    fun get(): String
}

/** Months of a copy that is being brought to this phone for the first time (REQ-SYNC-3 R8). Newest first. */
data class RestoreProgress(
    val ready: List<String>,
    val total: Int,
)

private class CopyFormat(
    val version: Int,
    val isDeleted: Boolean = false,
)

internal data class SyncResult(
    val sent: Int,
    val received: Int,
    val damaged: Int,
    /** An account file was added, changed or removed, or the whole folder was read. */
    val hasAccountNews: Boolean,
)

/**
 * One sync (REQ-SYNC-3 R1): ask Drive what changed, read those files, send the own segments with a change.
 * Every phone writes only its own files, so no upload can overwrite what another phone sent.
 */
internal class SyncRun(
    private val drive: DriveRemoteDataSource,
    parts: SyncParts,
    private val onPhase: (SyncPhase.Running) -> Unit,
) {
    private val rows = parts.rows
    private val keys = parts.keys
    private val legacy = parts.legacy
    private val cipher = parts.cipher
    private val phoneName = parts.phoneName
    private val codec = SegmentCodec(parts.cipher)

    private class Folder(
        val files: List<RemoteFile>,
        /** Everything is listed, not only what changed. */
        val isWhole: Boolean,
        val removed: Set<String>,
        val token: String,
    ) {
        val segments get() = files.filter { it.label != null }
        val old get() = files.filter(LegacyDriveImport::isLegacy)
        val format get() = files.firstOrNull { it.name == FORMAT_FILE }
        val hasAccountNews get() = isWhole || files.any { AccountFolder.numberIn(it.name) != null }
    }

    suspend fun run(): SyncResult {
        val found = look()
        val format = if (found.isWhole) formatOf(found) else CopyFormat(FORMAT_VERSION)
        val folder = if (format.isDeleted) emptied(found) else found
        val version = format.version.takeUnless { format.isDeleted } ?: NO_VERSION
        if (version > FORMAT_VERSION) throw SyncStopped(SyncFailureKind.NEWER_VERSION)
        val key = key(folder)
        folder.removed.forEach { rows.forgetFile(it) }

        val isUpdating = folder.old.isNotEmpty()
        if (isUpdating) onPhase(SyncPhase.Running(updatePercent = 0))
        val imported = if (isUpdating) legacy.run(drive, folder.old) else null
        val received = read(folder, key)
        nameThisPhone()
        rows.settle()
        // Before the first row: an app that does not know this version must not read one (REQ-SHC-3 R19).
        if (version in FIRST_SEGMENTS until FORMAT_VERSION) writeFormat(folder)
        val changes = send(key) { if (isUpdating) onPhase(SyncPhase.Running(updatePercent = it)) }
        if (version < FIRST_SEGMENTS) writeFormat(folder)
        folder.old.forEach { drive.delete(it.id).orStop() }
        rows.setDriveToken(folder.token)
        return SyncResult(
            // After the change of format everything is sent again, which is not news to anybody.
            sent = imported?.toSend ?: changes,
            received = received + (imported?.received ?: 0),
            damaged = rows.files().count { it.isDamaged },
            hasAccountNews = folder.hasAccountNews,
        )
    }

    private suspend fun nameThisPhone() {
        val name = phoneName.get().trim().take(MAX_PHONE_NAME)
        if (name.isNotEmpty()) rows.nameThisPhone(name)
    }

    private suspend fun writeFormat(folder: Folder) {
        drive.upload(FORMAT_FILE, folder.format?.id, FORMAT_JSON.encodeToByteArray()).orStop()
    }

    private suspend fun look(): Folder {
        val since = rows.driveToken()?.takeIf { keys.current() != null }
        val changes = since?.let { changesOrNull(it) }
        val known = rows.files().mapTo(mutableSetOf()) { it.id }
        val isOnlyRows =
            changes != null && changes.files.all { it.label != null || it.isOfAccount() || it.isBackup }
        if (changes != null && isOnlyRows) {
            return Folder(changes.files, isWhole = false, changes.removed intersect known, changes.token)
        }
        // Asked for first, so that nothing uploaded during the listing is missed.
        val token = drive.startToken().orStop()
        val files = drive.listFiles().orStop()
        return Folder(files, isWhole = true, known - files.mapTo(mutableSetOf()) { it.id }, token)
    }

    /** Null when Drive does not know the token any more. */
    private suspend fun changesOrNull(token: String): RemoteChanges? {
        val answer = drive.changesSince(token)
        val status = ((answer as? Result.Error)?.cause as? DriveApiException)?.status
        return if (status in TOKEN_REFUSED) null else answer.orStop()
    }

    /** Whoever still knows the copy learns that it is gone; whoever does not makes a new one in its place. */
    private suspend fun emptied(folder: Folder): Folder {
        // A key alone may be from the account, which goes on without the records.
        if (rows.driveToken() != null || rows.files().isNotEmpty()) throw SyncStopped(SyncFailureKind.COPY_DELETED)
        deleteRecords(drive, withAccount = false)
        val left = drive.listFiles().orStop().filter { it.label == null && !LegacyDriveImport.isLegacy(it) }
        return Folder(left, isWhole = true, folder.removed, folder.token)
    }

    private suspend fun formatOf(folder: Folder): CopyFormat {
        val file = folder.format ?: return CopyFormat(NO_VERSION)
        val text = drive.download(file.id).orStop().decodeToString()
        val version =
            VERSION_PATTERN
                .find(text)
                ?.groupValues
                ?.get(1)
                ?.toIntOrNull() ?: throw SyncStopped(SyncFailureKind.UNREADABLE)
        return CopyFormat(version, isDeleted = DELETED_PATTERN.containsMatchIn(text))
    }

    private suspend fun key(folder: Folder): ByteArray {
        if (!folder.isWhole) keys.current()?.let { return it.dataKey }
        val isKeyLost = keys.current() == null
        return when (val answer = keys.settle(drive, folder.files)) {
            is KeyAnswer.PinNeeded -> throw SyncStopped(SyncFailureKind.PIN_NEEDED)
            is KeyAnswer.Ready -> {
                if (answer.isAnother) leaveFilesOfAnotherKey(drive, rows, isKeyLost)
                answer.dataKey
            }
        }
    }

    private class Found(
        val file: RemoteFile,
        val label: SegmentLabel,
    )

    private suspend fun read(
        folder: Folder,
        key: ByteArray,
    ): Int {
        val me = rows.phoneId()
        val known = rows.files().associateBy { it.id }
        val changed = folder.segments.filter { known[it.id]?.checksum != it.checksum }
        val found =
            changed.mapNotNull { file ->
                val label = codec.openLabel(checkNotNull(file.label), key)
                if (label == null) rows.saveFile(SyncFile(file.id, "", "", checksum = file.checksum))
                label?.let { Found(file, it) }
            }
        found.filter { it.label.owner == me }.forEach { adopt(it, known) }
        val others = found.filter { it.label.owner != me }
        val isFirst = rows.driveToken() == null
        val here = known.values.filter { file -> file.owner != me && others.none { it.file.id == file.id } }
        return receive(others, here.map { it.segment }.takeIf { isFirst }, key)
    }

    /** An own file that is not as this phone left it is written again; a second one for the same rows goes. */
    private suspend fun adopt(
        found: Found,
        known: Map<String, SyncFile>,
    ) {
        val other =
            known.values.any {
                it.id != found.file.id && it.owner == found.label.owner && it.segment == found.label.segment
            }
        if (other) {
            drive.delete(found.file.id).orStop()
        } else {
            rows.saveFile(found.toFile())
        }
    }

    private suspend fun receive(
        files: List<Found>,
        /** Segments an earlier try already brought; null when this is not the first sync with this copy. */
        here: List<String>?,
        key: ByteArray,
    ): Int {
        val bySegment = files.groupBy { it.label.segment }
        val months = bySegment.keys.filter(::isMonthSegment).sortedDescending()
        // Photos last: the records are what the user waits for, so only months are counted.
        val rest = bySegment.keys - BASE_SEGMENT - months.toSet()
        val ready = (here.orEmpty() - months.toSet()).filter(::isMonthSegment).toMutableSet()
        val total = months.size + ready.size

        fun tell() {
            if (here == null || files.isEmpty()) return
            onPhase(SyncPhase.Running(RestoreProgress(ready.sortedDescending(), total)))
        }
        tell()
        var received = 0
        (listOf(BASE_SEGMENT) + months + rest).forEach { segment ->
            bySegment[segment].orEmpty().forEach { received += take(it, key) }
            if (isMonthSegment(segment)) ready += segment
            tell()
        }
        return received
    }

    private suspend fun take(
        found: Found,
        key: ByteArray,
    ): Int {
        currentCoroutineContext().ensureActive()
        val bytes = drive.download(found.file.id).orStop()
        return when (val opened = codec.open(bytes, found.label, key)) {
            OpenedSegment.NewerVersion -> throw SyncStopped(SyncFailureKind.NEWER_VERSION)
            OpenedSegment.OtherKey -> skip(found, isDamaged = false)
            OpenedSegment.Damaged -> skip(found, isDamaged = true)
            is OpenedSegment.Rows ->
                when (val merged = rows.merge(found.toFile(), opened.rows)) {
                    is Result.Success -> merged.data
                    is Result.Error -> skip(found, isDamaged = true)
                }
        }
    }

    /** Not asked for again until its owner has written it anew (R14). */
    private suspend fun skip(
        found: Found,
        isDamaged: Boolean,
    ): Int {
        rows.saveFile(found.toFile().copy(isDamaged = isDamaged))
        return 0
    }

    private fun RemoteFile.isOfAccount() = name == PROFILE_FILE || AccountFolder.numberIn(name) != null

    private fun Found.toFile() = SyncFile(file.id, label.owner, label.segment, label.part, file.checksum)

    private suspend fun send(
        key: ByteArray,
        onPercent: (Int) -> Unit,
    ): Int {
        val me = rows.phoneId()
        var sent = 0
        val segments = rows.segmentsToSend()
        segments.forEachIndexed { index, segment ->
            currentCoroutineContext().ensureActive()
            onPercent(index * PERCENT / segments.size)
            val content = rows.read(segment)
            val old = rows.files().firstOrNull { it.owner == me && it.segment == segment }
            if (content.rows.isEmpty()) {
                old?.let {
                    drive.delete(it.id).orStop()
                    rows.forgetFile(it.id)
                }
            } else {
                val label = SegmentLabel(me, segment)
                val name = randomName()
                val file =
                    drive
                        .upload(
                            name,
                            old?.id,
                            codec.seal(content.rows, label, key),
                            codec.sealLabel(label, key),
                        ).orStop()
                rows.saveFile(SyncFile(file.id, me, segment, checksum = file.checksum, sentThrough = content.through))
                sent += content.changes
            }
        }
        return sent
    }

    @OptIn(ExperimentalStdlibApi::class)
    private fun randomName() = cipher.random(NAME_BYTES).toHexString()

    companion object {
        const val FORMAT_FILE = "format.json"
        const val FORMAT_VERSION = 7
        const val PROFILE_FILE = "profile.enc"
        private const val FORMAT_JSON = "{\"version\":$FORMAT_VERSION}"

        /** A version earlier apps do not know: they stop and write nothing (REQ-MORE-5 R16). */
        const val DELETED_JSON = "{\"version\":8,\"deleted\":true}"
        private val DELETED_PATTERN = Regex("\"deleted\"\\s*:\\s*true")
        private const val NO_VERSION = 0

        /** From here on a copy is in segments; an older one is only finished once everything is written anew. */
        private const val FIRST_SEGMENTS = 4
        private const val NAME_BYTES = 16
        private const val PERCENT = 100
        private const val MAX_PHONE_NAME = 40
        private val VERSION_PATTERN = Regex("\"version\"\\s*:\\s*(\\d+)")

        /** Bad request, not found, gone. */
        private val TOKEN_REFUSED = setOf(400, 404, 410)
    }
}

/** The own files cannot be read with the key the copy has now; they are written again under new names. */
internal suspend fun leaveFilesOfAnotherKey(
    drive: DriveRemoteDataSource,
    rows: SyncRowRepository,
    isKeyLost: Boolean,
) {
    val me = rows.phoneId()
    // Without any key it may well be the same copy, whose files are read like everybody's.
    if (!isKeyLost) rows.files().filter { it.owner == me }.forEach { drive.delete(it.id) }
    rows.forgetFiles()
}
