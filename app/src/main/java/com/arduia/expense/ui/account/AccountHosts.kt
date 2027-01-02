package com.arduia.expense.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.arduia.expense.data.AccountCloud
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.SignInQuestion
import com.arduia.expense.data.SignOut
import com.arduia.expense.data.SignOutState
import com.arduia.expense.feature.importexport.BackupPageState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** Signing out, as the shell holds it: the choice above the PIN lock, the sheet inside the unlocked app. */
@Stable
class SignOutHolder(
    private val signOut: SignOut,
    val state: SignOutState,
    private val choice: SignOutChoice,
) {
    val isOpen: Boolean get() = state != SignOutState.Closed

    fun open() = signOut.open()

    @Composable
    fun Sheet(onBackup: () -> Unit) =
        SignOutSheet(
            state = state,
            choice = choice,
            actions =
                SignOutActions(
                    onClose = signOut::close,
                    onSave = signOut::save,
                    onBackup = {
                        signOut.close()
                        onBackup()
                    },
                    onSignOut = signOut::signOut,
                ),
        )
}

@Composable
fun rememberSignOutHolder(onDone: () -> Unit): SignOutHolder {
    val signOut: SignOut = koinInject()
    val state by signOut.state.collectAsState()
    val choice = rememberSignOutChoice(state)
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(signOut) { signOut.done.collect { done() } }
    return SignOutHolder(signOut, state, choice)
}

/** The answers so far to what the sign-in asked. */
@Stable
class SignInQuestionHolder(
    isApart: Boolean = false,
    isHidden: Boolean = false,
    isSavingFirst: Boolean = false,
) {
    var isApart by mutableStateOf(isApart)
    var isHidden by mutableStateOf(isHidden)

    /** The records leave this phone as soon as this backup is saved. */
    var isSavingFirst by mutableStateOf(isSavingFirst)

    fun reset() {
        isApart = false
        isHidden = false
        isSavingFirst = false
    }

    companion object {
        val Saver =
            listSaver<SignInQuestionHolder, Boolean>(
                save = { listOf(it.isApart, it.isHidden, it.isSavingFirst) },
                restore = { (isApart, isHidden, isSavingFirst) ->
                    SignInQuestionHolder(isApart, isHidden, isSavingFirst)
                },
            )
    }
}

/** Above the PIN lock: a backup that was asked for before signing in also ends while the app is locked. */
@Composable
fun rememberSignInQuestionHolder(backup: BackupPageState): SignInQuestionHolder {
    val cloud: AccountCloud = koinInject()
    val question by cloud.question.collectAsState()
    val holder = rememberSaveable(saver = SignInQuestionHolder.Saver) { SignInQuestionHolder() }
    LaunchedEffect(question == null) { if (question == null) holder.reset() }
    LaunchedEffect(question) { if (question != SignInQuestion.Adding) holder.isHidden = false }
    // Only a backup of exactly what is here now; anything added since would be lost.
    val isSaved = backup.saved != null && backup.saved?.file?.version == backup.version
    LaunchedEffect(holder.isSavingFirst, isSaved, question != null) {
        if (holder.isSavingFirst && isSaved && question != null) {
            cloud.goOnWithoutRecords()
            holder.isSavingFirst = false
        }
    }
    var wasOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(backup.isOpen) {
        if (wasOpen && !backup.isOpen) holder.isSavingFirst = false
        wasOpen = backup.isOpen
    }
    return holder
}

@Composable
fun SignInQuestionHost(
    holder: SignInQuestionHolder,
    email: String?,
    isBackupOpen: Boolean,
    onBackup: () -> Unit,
    scope: CoroutineScope = rememberCoroutineScope(),
) {
    val cloud: AccountCloud = koinInject()
    val friends: FriendRepository = koinInject()
    val question by cloud.question.collectAsState()
    val names by remember(friends) { friends.observeAll() }.collectAsState(emptyList())
    SignInQuestionSheet(
        question = question.takeIf { !isBackupOpen && !holder.isHidden },
        isApart = holder.isApart,
        friendNames = names.map { it.name },
        email = email,
        actions =
            SignInQuestionActions(
                onAdd = { scope.launch { cloud.add() } },
                onNotMe = { holder.isApart = true },
                onInBackground = { holder.isHidden = true },
                onBackup = {
                    holder.isSavingFirst = true
                    onBackup()
                },
                onDecline = { scope.launch { cloud.decline() } },
            ),
    )
}
