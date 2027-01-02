package com.arduia.expense.feature.loan.entry

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendError
import com.arduia.expense.domain.FriendField
import com.arduia.expense.domain.UnnamedPerson
import com.arduia.expense.feature.loan.CreateFriend
import com.arduia.expense.feature.loan.FriendFormController
import com.arduia.expense.feature.loan.FriendFormOutcome
import com.arduia.expense.feature.loan.FriendFormSnapshot
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.photo.AndroidPhotoProcessor
import com.arduia.expense.feature.loan.photo.openPickedPhoto
import com.arduia.expense.feature.loan.ui.people.FriendFormActions
import com.arduia.expense.feature.loan.ui.people.FriendFormUi
import com.arduia.expense.feature.loan.ui.people.FriendPictureSheet
import com.arduia.expense.feature.loan.ui.people.NewFriendSheet
import com.arduia.expense.ui.design.CloseKeyboardOnOpen
import com.arduia.expense.ui.design.PictureCropActions
import com.arduia.expense.ui.design.PictureCropWording
import com.arduia.expense.ui.design.ProPictureCropHost
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
internal fun rememberFriendFormSessionImpl(): FriendFormSession {
    val repository: FriendRepository = koinInject()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current.applicationContext
    val processor = remember { AndroidPhotoProcessor() }
    val session = remember(repository, scope) { FriendFormSession(repository, scope) }
    LaunchedEffect(session) { repository.observeAll().collect(session::friendsChanged) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri != null) session.photoPicked { processor.openPickedPhoto(context, uri) }
        }
    SideEffect {
        session.launchPhotoPicker = {
            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
    return session
}

/** How New friend saves when it was opened from a person of a split; the plain form has none of it (REQ-SHC-3 R10). */
internal class NewFriendLink(
    val create: CreateFriend,
    /** The friend a typed name belongs to, where they can be used instead. */
    val offered: (typed: String, friends: List<Friend>) -> Friend?,
    val isOnBill: (typed: String) -> Boolean,
    val onUse: (Friend) -> Unit,
)

/** The New friend sheet, then the picture sheet and the crop page of whichever form [session] holds. */
@Composable
internal fun NewFriendFormHost(
    session: FriendFormSession,
    visible: Boolean,
    opening: Int,
    initialName: String,
    onSaved: (Friend) -> Unit,
    onClose: () -> Unit,
    selectsName: Boolean = false,
    onFailed: () -> Unit = {},
    link: NewFriendLink? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository: FriendRepository = koinInject()
    val key = "new:$opening"
    // While it is closed the session may hold another form; this one is then only an empty, hidden sheet.
    val controller =
        remember(session, key, visible) {
            if (visible) {
                session.newFriend(key, initialName, link?.create ?: repository::create)
            } else {
                session.held(key) ?: FriendFormController(repository)
            }
        }
    var friends by remember { mutableStateOf(emptyList<Friend>()) }
    LaunchedEffect(controller) {
        repository.observeAll().collect {
            friends = it
            controller.updateFriends(it)
        }
    }
    // Keyed, or the form before would show for a frame, with its empty name.
    val form by key(controller) { controller.state.collectAsState() }
    val offered = link?.offered?.invoke(form.name, friends)?.takeIf { !form.saving }
    val photo = remember(form.newPhoto) { form.newPhoto?.toBitmap() }
    val pictureOpen by session.pictureOpen.collectAsState()
    val crop by session.crop.collectAsState()
    NewFriendSheet(
        visible = visible,
        form =
            form
                .toUi(context, null, null)
                .copy(photo = photo, isNameSelected = selectsName && form.name == initialName)
                .offering(context, offered, link),
        actions =
            FriendFormActions(
                onUseFriend = {
                    if (offered != null) {
                        session.leave()
                        link.onUse(offered)
                    }
                },
                onName = controller::setName,
                onPhone = controller::setPhone,
                onEmail = controller::setEmail,
                onNote = controller::setNote,
                onExpand = controller::expand,
                onPicture = session::openPicture,
                onSave = {
                    scope.launch {
                        val outcome = controller.save()
                        if (outcome is FriendFormOutcome.Saved) {
                            session.leave()
                            onSaved(outcome.friend)
                        }
                        if (outcome == FriendFormOutcome.Failed) onFailed()
                    }
                },
            ),
        onClose = {
            session.leave()
            onClose()
        },
        // After the PIN the keyboard must not come up over the sheet or the crop page.
        startsTyping = !pictureOpen && crop == null,
    )
    FriendPictureHost(session)
}

private fun FriendFormUi.offering(
    context: Context,
    friend: Friend?,
    link: NewFriendLink?,
): FriendFormUi =
    when {
        link?.isOnBill?.invoke(name) == true -> {
            val said = context.getString(R.string.friends_already_on_bill, friend?.name ?: name.trim())
            copy(errors = errors + (FriendField.NAME to said), canSave = false)
        }
        friend == null -> this
        else -> copy(useFriendLabel = context.getString(R.string.friends_use, friend.name))
    }

/** The picture sheet and, above it, the crop page; drawn last, so back reaches them first. */
@Composable
internal fun FriendPictureHost(session: FriendFormSession) {
    val controller = session.controller
    val form = controller?.state?.collectAsState()?.value ?: FriendFormSnapshot()
    val isOpen by session.pictureOpen.collectAsState()
    val crop by session.crop.collectAsState()
    val photo = remember(form.newPhoto) { form.newPhoto?.toBitmap() }
    CloseKeyboardOnOpen(isOpen || crop != null)
    FriendPictureSheet(
        visible = isOpen && controller != null,
        form = form.toUi(LocalContext.current, null, session.friend?.id).copy(photo = photo),
        refused = form.photoRefused,
        onPickPhoto = { session.launchPhotoPicker() },
        onPickAvatar = session::pickAvatar,
        onRemove = session::removePicture,
        onClose = session::closePicture,
    )
    ProPictureCropHost(
        crop = crop,
        actions =
            PictureCropActions(
                onSquare = session::cropChanged,
                onUse = session::useCrop,
                onBack = session::closeCrop,
            ),
        wording = PictureCropWording.Friend,
    )
}

internal fun ByteArray.toBitmap(): ImageBitmap? = BitmapFactory.decodeByteArray(this, 0, size)?.asImageBitmap()

internal fun FriendFormSnapshot.toUi(
    context: Context,
    friend: Friend?,
    friendId: String?,
): FriendFormUi {
    fun message(error: FriendError): String =
        when (error) {
            FriendError.NAME_EMPTY -> context.getString(R.string.friends_error_name_empty)
            FriendError.NAME_TOO_LONG -> context.getString(R.string.friends_error_name_long)
            FriendError.NAME_TAKEN -> context.getString(R.string.friends_error_name_taken, name.trim())
            FriendError.PHONE_INVALID -> context.getString(R.string.friends_error_phone)
            FriendError.EMAIL_INVALID -> context.getString(R.string.friends_error_email)
            FriendError.NOTE_TOO_LONG -> context.getString(R.string.friends_error_note)
        }
    return FriendFormUi(
        name = name,
        phone = phone,
        email = email,
        note = note,
        avatarIndex = avatarIndex,
        friendId = friendId,
        hasStoredPhoto = hasStoredPhoto && !photoRemoved,
        expanded = expanded,
        processing = processing,
        saving = saving,
        canSave = canSave,
        nameHint = if (UnnamedPerson.matches(name)) context.getString(R.string.friends_error_name_empty) else null,
        errors = errors.mapValues { (_, error) -> message(error) },
        deleteBlockedText =
            if (friend != null &&
                recordCount > 0
            ) {
                context.getString(R.string.friends_delete_blocked, friend.name)
            } else {
                null
            },
        canDelete = friend != null && recordCount == 0,
    )
}
