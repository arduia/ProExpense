package com.arduia.expense.ui.connect

import android.net.Uri
import androidx.compose.runtime.Stable
import com.arduia.expense.data.CardKind
import com.arduia.expense.data.CardNames
import com.arduia.expense.data.CardProfile
import com.arduia.expense.data.CardText
import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.ReadCard
import com.arduia.expense.data.Result
import com.arduia.expense.domain.FriendLink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/** What Connect shows. */
sealed interface ConnectStep {
    val isFile: Boolean

    data class Opening(
        /** From the name of the file; whether it is theirs is not known yet. */
        val name: String?,
    ) : ConnectStep {
        override val isFile get() = true
    }

    data class Found(
        val friend: ReadCard.Friend,
        override val isFile: Boolean,
        /** Who it is for the user; null is a new friend. */
        val targetId: String?,
        /** The friend offered first, or the one chosen from the list. */
        val offeredId: String?,
        val isChoosing: Boolean = false,
        val isConnecting: Boolean = false,
        val hasFailed: Boolean = false,
    ) : ConnectStep {
        /** An ended connection can only be taken up by the same friend. */
        val isFixed: Boolean get() = friend.endedFriendId != null
    }

    /** Nothing to decide: it is somebody known already, or it was refused. Null when it could not be checked. */
    data class Ended(
        val card: ReadCard?,
        override val isFile: Boolean,
    ) : ConnectStep
}

/** The user's own file, asked for with Send. */
data class Sending(
    /** For a friend who should get the profile again. */
    val friendId: String?,
    val file: File? = null,
    val hasFailed: Boolean = false,
)

/** Connect found something to show, or a friend was connected. */
sealed interface ConnectEvent {
    data object Show : ConnectEvent

    /** Your code says so, and offers the other ways. */
    data object CannotScan : ConnectEvent

    data class Connected(
        val link: FriendLink,
        /** The friend whose page this was started from. */
        val startedFromId: String?,
    ) : ConnectEvent
}

/**
 * The user's code, what was scanned or opened, and the connecting. It lives above the PIN lock, because Google's
 * scanner and the file picker send the app to the background (REQ-PRD-5 R21–R28, R31).
 */
@Stable
class ConnectSession(
    private val repository: ConnectRepository,
    private val scanner: CodeScanner,
    private val files: ContactFiles,
    private val scope: CoroutineScope,
) {
    /** The user as friends see them; null while it is not known, or without a name. */
    var profile: CardProfile? = null

    /** Opens the phone's file picker; its answer comes back through [openFile]. */
    var launchPicker: () -> Unit = {}

    private val _canScan = MutableStateFlow(scanner.isAvailable())
    val canScan: StateFlow<Boolean> = _canScan.asStateFlow()

    private val _step = MutableStateFlow<ConnectStep?>(null)
    val step: StateFlow<ConnectStep?> = _step.asStateFlow()

    private val _sending = MutableStateFlow<Sending?>(null)
    val sending: StateFlow<Sending?> = _sending.asStateFlow()

    private val _events = Channel<ConnectEvent>(Channel.BUFFERED)
    val events: Flow<ConnectEvent> = _events.receiveAsFlow()

    private var reading: Job? = null
    private var connecting: Job? = null
    private var writing: Job? = null
    private var startedFromId: String? = null

    /** The code for the next moments; null when it could not be made. */
    suspend fun code(
        profile: CardProfile,
        friendId: String?,
    ): String? =
        when (val card = repository.ownCard(profile, CardKind.CODE, friendId)) {
            is Result.Success -> CardText.encode(card.data)
            is Result.Error -> null
        }

    /** [friendId] is the friend whose page this comes from. */
    fun startFrom(friendId: String?) {
        startedFromId = friendId
    }

    fun scan() {
        if (reading?.isActive == true) return
        reading =
            scope.launch {
                when (val scan = scanner.scan()) {
                    is ScanResult.Scanned -> check(CardText.decode(scan.text), isFile = false)
                    ScanResult.Closed -> Unit
                    ScanResult.Failed -> {
                        _canScan.value = false
                        _events.trySend(ConnectEvent.CannotScan)
                    }
                }
            }
    }

    fun openFile(uri: Uri) {
        reading?.cancel()
        reading =
            scope.launch {
                // A file that opens at once shows who it is from, without a page in between.
                val slow =
                    launch {
                        val name = nameInFileName(files.nameOf(uri))?.takeIf(CardNames::isUsable)
                        delay(OPENING_AFTER)
                        show(ConnectStep.Opening(name))
                    }
                val bytes = files.read(uri)
                check(bytes, isFile = true) { slow.cancel() }
            }
    }

    private suspend fun check(
        bytes: ByteArray?,
        isFile: Boolean,
        onChecked: () -> Unit = {},
    ) {
        val answer = if (bytes == null) Result.Success(ReadCard.NotTrusted) else repository.read(bytes, !isFile)
        onChecked()
        val card = (answer as? Result.Success)?.data
        show(if (card is ReadCard.Friend) found(card, isFile) else ConnectStep.Ended(card, isFile))
    }

    private suspend fun found(
        card: ReadCard.Friend,
        isFile: Boolean,
    ): ConnectStep {
        val offered = card.endedFriendId ?: startedFromId?.takeIf { isFree(it) } ?: card.suggestedFriendId
        return ConnectStep.Found(card, isFile, targetId = offered, offeredId = offered)
    }

    private suspend fun isFree(friendId: String): Boolean = repository.observe().first().none { it.friendId == friendId }

    private fun show(step: ConnectStep) {
        _step.value = step
        _events.trySend(ConnectEvent.Show)
    }

    /** Null is a new friend. */
    fun choose(friendId: String?) =
        update { step ->
            step.copy(
                targetId = friendId,
                offeredId = friendId ?: step.offeredId,
                isChoosing = false,
                hasFailed = false,
            )
        }

    fun openList() = update { it.copy(isChoosing = true) }

    fun closeList() = update { it.copy(isChoosing = false) }

    private fun update(change: (ConnectStep.Found) -> ConnectStep.Found) =
        _step.update { if (it is ConnectStep.Found && !it.isConnecting) change(it) else it }

    fun connect() {
        val step = _step.value as? ConnectStep.Found ?: return
        if (connecting?.isActive == true) return
        _step.value = step.copy(isConnecting = true, hasFailed = false)
        connecting =
            scope.launch {
                when (val link = repository.connect(step.friend.card, step.targetId, isSignedIn)) {
                    is Result.Success -> _events.send(ConnectEvent.Connected(link.data, startedFromId))
                    is Result.Error -> _step.value = step.copy(hasFailed = true)
                }
            }
    }

    /** Left with back: nothing that is still being read may open the page again. */
    fun close() {
        reading?.cancel()
        _step.value = null
    }

    fun openSend(friendId: String?) {
        _sending.value = Sending(friendId)
        prepareFile()
    }

    /** When the name or who is signed in becomes known after Send was tapped. */
    fun prepareWaitingFile() {
        if (writing?.isActive != true) prepareFile()
    }

    fun prepareFile() {
        val asked = _sending.value ?: return
        val own = profile ?: return
        val earlier = writing
        _sending.value = asked.copy(hasFailed = false)
        writing =
            scope.launch {
                // Both write to one folder, which each empties first.
                earlier?.cancelAndJoin()
                val card = repository.ownCard(own, CardKind.FILE, asked.friendId)
                val file = (card as? Result.Success)?.let { files.write(own.name, it.data) }
                _sending.update { it?.copy(file = file, hasFailed = file == null) }
            }
    }

    fun closeSend() {
        writing?.cancel()
        _sending.value = null
    }

    fun chooseApp() {
        val asked = _sending.value ?: return
        val file = asked.file ?: return
        val isNewProfile = isSignedIn
        files.send(file) {
            if (asked.friendId != null && isNewProfile) scope.launch { repository.markSent(asked.friendId) }
            _sending.value = null
        }
    }

    fun markScanned(friendId: String) {
        scope.launch { repository.markScanned(friendId, isSignedIn) }
    }

    private val isSignedIn get() = profile?.isSignedIn == true

    private companion object {
        /** Shorter than this, a page that says "opening" would only flash. */
        const val OPENING_AFTER = 300L
    }
}
