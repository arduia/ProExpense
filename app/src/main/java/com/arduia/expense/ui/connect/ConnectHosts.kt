package com.arduia.expense.ui.connect

import android.content.res.Resources
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.arduia.expense.data.CardKind
import com.arduia.expense.data.CardProfile
import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.ReadCard
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendLinkState
import com.arduia.expense.feature.loan.PeopleData
import com.arduia.expense.feature.loan.entry.PeopleConnect
import com.arduia.expense.feature.loan.entry.line
import com.arduia.expense.feature.loan.sharedWith
import com.arduia.expense.ui.account.AccountUi
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.shell.ShellBackStack
import com.arduia.expense.ui.shell.ShellRoute
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

/** A code is good for two minutes; a new one each minute leaves time to hold the phone up. */
private const val NEW_CODE_MILLIS = 60_000L

/** Call it above the lock gate: the scanner and the file picker send the app to the background, which locks it. */
@Composable
internal fun rememberConnectSession(me: AccountUi): ConnectSession {
    val repository: ConnectRepository = koinInject()
    val context = LocalContext.current
    val scanner: CodeScanner = koinInject { parametersOf(context) }
    val files: ContactFiles = koinInject { parametersOf(context) }
    val scope = rememberCoroutineScope()
    val session = remember(repository) { ConnectSession(repository, scanner, files, scope) }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) session.openFile(uri)
        }
    SideEffect {
        session.profile = me.cardProfile()
        // No app knows the type of the file, so the picker shows every file.
        session.launchPicker = { runCatching { picker.launch(arrayOf("*/*")) } }
    }
    return session
}

/** Null without a name, and while it is not known who is signed in. */
private fun AccountUi.cardProfile(): CardProfile? {
    val isGoogle = isSignedIn ?: return null
    if (name.isBlank()) return null
    return CardProfile(
        name = name,
        avatarIndex = picture.avatarIndex,
        isSignedIn = isGoogle,
        email = email.takeIf { isGoogle && account?.isEmailVisible == true },
    )
}

/** Opens the pages for what the session found. */
@Composable
internal fun ConnectNavigation(
    session: ConnectSession,
    stack: ShellBackStack,
) {
    LaunchedEffect(session, stack) {
        session.events.collect { event ->
            when (event) {
                ConnectEvent.Show -> stack.openOrReturn(ShellRoute.Connect)
                ConnectEvent.CannotScan -> {
                    stack.close(ShellRoute.Connect)
                    stack.openOrReturn(ShellRoute.YourCode)
                }
                is ConnectEvent.Connected -> {
                    val link = event.link
                    stack.leaveConnect(link.friendId, link.personKey, event.startedFromId)
                    if (link.state == FriendLinkState.WAITING) stack.open(ShellRoute.AlmostConnected(link.friendId))
                }
            }
        }
    }
    val isOpen = ShellRoute.Connect in stack
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isOpen) {
        if (wasOpen && !isOpen) session.close()
        wasOpen = isOpen
    }
}

/** To the friend's page, which is already there when everything started from it. */
internal fun ShellBackStack.leaveConnect(
    friendId: String,
    personKey: String,
    startedFromId: String?,
) {
    close(ShellRoute.Connect)
    close(ShellRoute.YourCode)
    if (startedFromId == friendId) return
    if (ShellRoute.People !in this) open(ShellRoute.People)
    openOrReturn(ShellRoute.Person(personKey))
}

/** What the friends pages can ask for. */
internal fun peopleConnect(
    session: ConnectSession,
    stack: ShellBackStack,
    me: AccountUi,
) = PeopleConnect(
    isUserSignedIn = me.isSignedIn == true,
    onCode = {
        session.startFrom(it)
        stack.openOrReturn(ShellRoute.YourCode)
    },
    onShowCode = { stack.open(ShellRoute.AlmostConnected(it)) },
    onScan = {
        session.startFrom(it)
        session.scan()
    },
    onSend = session::openSend,
)

/** A file another app handed over. Friends is under it, and an entry being typed stays where it is. */
internal fun openContactFile(
    uri: Uri,
    session: ConnectSession,
    stack: ShellBackStack,
) {
    stack.closeIf { it != ShellRoute.QuickLog && it !is ShellRoute.EditRecord }
    stack.open(ShellRoute.People)
    session.startFrom(null)
    session.openFile(uri)
}

/** The code as of now, renewed while it is on screen; the old one stays until the new one is there. */
@Composable
private fun rememberCode(
    session: ConnectSession,
    me: AccountUi,
    friendId: String?,
): String? {
    val profile = me.cardProfile()
    val lifecycle = LocalLifecycleOwner.current
    var code by remember(friendId) { mutableStateOf<String?>(null) }
    LaunchedEffect(session, profile, me.account?.id, friendId, lifecycle) {
        if (profile == null || me.account == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                session.code(profile, friendId)?.let { code = it }
                delay(NEW_CODE_MILLIS)
            }
        }
    }
    return code
}

@Composable
internal fun YourCodePage(
    session: ConnectSession,
    me: AccountUi,
    onBack: () -> Unit,
) {
    val canScan by session.canScan.collectAsState()
    YourCodeScreen(
        state = CodeUi(me.name, me.picture, rememberCode(session, me, friendId = null), canScan),
        actions =
            CodeActions(
                onBack = onBack,
                onScan = session::scan,
                onSend = { session.openSend(null) },
                onOpenFile = { session.launchPicker() },
            ),
    )
}

@Composable
internal fun ConnectPage(
    session: ConnectSession,
    people: PeopleData?,
    onBack: () -> Unit,
    onOpenFriend: (friendId: String, personKey: String) -> Unit,
) {
    val step by session.step.collectAsState()
    val canScan by session.canScan.collectAsState()
    val resources = LocalContext.current.resources
    // Restored by Android without what was scanned: there is nothing to show.
    LaunchedEffect(Unit) { if (step == null) onBack() }
    val shown = rememberLast(step) ?: return
    ConnectScreen(
        state = connectUi(shown, people, canScan, resources),
        actions =
            ConnectActions(
                onBack = onBack,
                onChoose = session::choose,
                onOpenList = session::openList,
                onCloseList = session::closeList,
                onConnect = session::connect,
                onOpenFriend = {
                    val known = (shown as? ConnectStep.Ended)?.card as? ReadCard.AlreadyConnected
                    if (known != null) onOpenFriend(known.friendId, known.personKey)
                },
                onScan = session::scan,
                onOpenFile = { session.launchPicker() },
            ),
    )
}

internal fun connectUi(
    step: ConnectStep,
    people: PeopleData?,
    canScan: Boolean,
    resources: Resources,
): ConnectUi =
    when (step) {
        is ConnectStep.Opening -> ConnectUi.Opening(step.name)
        is ConnectStep.Found -> {
            val profile = step.friend.card.profile
            val linked =
                people
                    ?.links
                    .orEmpty()
                    .map { it.friendId }
                    .toSet()
            val offered = people?.friends?.firstOrNull { it.id == step.offeredId }
            ConnectUi.Found(
                name = profile.name,
                avatarIndex = profile.avatarIndex,
                isSignedIn = profile.isSignedIn,
                isScanned = step.friend.card.isScanned,
                isAnother = step.friend.isAnotherOfThisName,
                offered = offered?.toConnectPerson(people, resources),
                isNew = step.targetId == null,
                isFixed = step.isFixed,
                people =
                    people
                        ?.friends
                        .orEmpty()
                        .filter { it.id !in linked }
                        .sortedBy { it.name.lowercase() }
                        .map { it.toConnectPerson(people, resources) },
                isChoosing = step.isChoosing,
                isConnecting = step.isConnecting,
                hasFailed = step.hasFailed,
            )
        }
        is ConnectStep.Ended -> endedUi(step, canScan)
    }

private fun Friend.toConnectPerson(
    people: PeopleData?,
    resources: Resources,
) = ConnectPerson(
    friendId = id,
    name = name,
    line = people?.sharedWith(key)?.line(resources).orEmpty(),
    avatarIndex = avatarIndex,
    hasPhoto = hasPhoto,
)

private fun endedUi(
    step: ConnectStep.Ended,
    canScan: Boolean,
): ConnectUi {
    fun refused(
        why: ConnectRefusal,
        name: String? = null,
        isFile: Boolean = step.isFile,
    ) = ConnectUi.Refused(why, isFile, name, canScan)
    return when (val card = step.card) {
        is ReadCard.AlreadyConnected -> ConnectUi.Already(card.name)
        // A code sent as a picture or a file scanned as a code: what matters is which of the two it is.
        is ReadCard.TooOld -> refused(ConnectRefusal.TOO_OLD, card.name, isFile = card.kind == CardKind.FILE)
        ReadCard.Own -> refused(ConnectRefusal.OWN)
        ReadCard.NewerVersion -> refused(ConnectRefusal.NEWER_VERSION)
        ReadCard.NotTrusted -> refused(ConnectRefusal.NOT_TRUSTED)
        is ReadCard.Friend, null -> refused(ConnectRefusal.FAILED)
    }
}

@Composable
internal fun AlmostPage(
    session: ConnectSession,
    me: AccountUi,
    people: PeopleData?,
    friendId: String,
    onBack: () -> Unit,
) {
    val friend = people?.friends?.firstOrNull { it.id == friendId }
    val link = people?.link(friendId)
    val isGone = people != null && (friend == null || link?.isConnected != true)
    LaunchedEffect(isGone) { if (isGone) onBack() }
    val name = rememberLast(friend?.name) ?: return
    AlmostConnectedScreen(
        state =
            AlmostUi(
                friendName = name,
                code = rememberCode(session, me, friendId),
                isDone = link?.state == FriendLinkState.CONNECTED,
            ),
        actions =
            AlmostActions(
                onBack = onBack,
                onScanned = { session.markScanned(friendId) },
                onDone = onBack,
                onSend = { session.openSend(friendId) },
            ),
    )
}

/** Inside the unlocked shell: the file to send, and before it the name where there is none. */
@Composable
internal fun ConnectSheets(
    session: ConnectSession,
    me: AccountUi,
    stack: ShellBackStack,
    onNameSaved: (String) -> Unit,
) {
    val profiles: ProfileRepository = koinInject()
    val scope = rememberCoroutineScope()
    val sending by session.sending.collectAsState()
    val isCodeOpen = stack.top == ShellRoute.YourCode || stack.top is ShellRoute.AlmostConnected
    val asksName = me.name.isBlank() && (isCodeOpen || sending != null)
    var typed by rememberSaveable { mutableStateOf("") }
    var progress by remember { mutableStateOf(NameUi()) }
    LaunchedEffect(asksName) {
        if (!asksName) {
            typed = ""
            progress = NameUi()
        }
    }
    AddNameSheet(
        visible = asksName,
        state = progress.copy(name = typed),
        onName = {
            typed = it
            progress = NameUi()
        },
        onSave = {
            progress = NameUi(isSaving = true)
            scope.launch {
                when (profiles.saveProfile(typed.trim(), null)) {
                    is Result.Success -> onNameSaved(typed.trim())
                    is Result.Error -> progress = NameUi(hasFailed = true)
                }
            }
        },
        onClose = {
            session.closeSend()
            if (isCodeOpen) stack.pop()
        },
    )
    // The file waited for the name, or for who is signed in.
    val canMake = me.cardProfile() != null
    LaunchedEffect(canMake, sending != null) {
        if (canMake && sending != null && sending?.file == null) session.prepareWaitingFile()
    }
    SendSheet(
        state = sending?.takeIf { !asksName }?.let { SendUi(it.file?.name, it.hasFailed) },
        actions =
            SendActions(
                onChooseApp = session::chooseApp,
                onTryAgain = session::prepareFile,
                onClose = session::closeSend,
            ),
    )
}
