package com.arduia.expense.feature.loan.entry

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendError
import com.arduia.expense.domain.PhotoProcessor
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.feature.loan.FriendFormController
import com.arduia.expense.feature.loan.FriendFormOutcome
import com.arduia.expense.feature.loan.FriendFormSnapshot
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.photo.AndroidPhotoProcessor
import com.arduia.expense.feature.loan.photo.readPickedPhoto
import com.arduia.expense.feature.loan.ui.people.FriendFormActions
import com.arduia.expense.feature.loan.ui.people.FriendFormUi
import com.arduia.expense.feature.loan.ui.people.FriendPictureSheet
import com.arduia.expense.feature.loan.ui.people.NewFriendSheet
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
internal fun rememberFriendFormSessionImpl(): FriendFormSession {
    val repository: FriendRepository = koinInject()
    val session = remember(repository) { FriendFormSession(repository) }
    session.launchPhotoPicker = rememberFriendPhotoPicker { session.controller }
    return session
}

@Composable
internal fun NewFriendFormHost(
    session: FriendFormSession,
    visible: Boolean,
    opening: Int,
    initialName: String,
    onSaved: (Friend) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository: FriendRepository = koinInject()
    val controller = remember(session, opening) { session.controllerFor(opening, initialName) }
    LaunchedEffect(controller) { repository.observeAll().collect(controller::updateFriends) }
    val form by controller.state.collectAsState()
    val photo = remember(form.newPhoto) { form.newPhoto?.toBitmap() }
    var pictureOpen by rememberSaveable(opening) { mutableStateOf(false) }
    NewFriendSheet(
        visible = visible,
        form = form.toUi(context, null, null).copy(photo = photo),
        actions =
            FriendFormActions(
                onName = controller::setName,
                onPhone = controller::setPhone,
                onEmail = controller::setEmail,
                onNote = controller::setNote,
                onExpand = controller::expand,
                onPicture = { pictureOpen = true },
                onSave = {
                    scope.launch {
                        val outcome = controller.save()
                        if (outcome is FriendFormOutcome.Saved) onSaved(outcome.friend)
                    }
                },
            ),
        onClose = onClose,
    )
    FriendPicturePicker(
        visible = visible && pictureOpen,
        controller = controller,
        onPickPhoto = session.launchPhotoPicker,
        onClose = { pictureOpen = false },
    )
}

/** Opens the system photo picker; the chosen photo goes to the [controller] current when the answer arrives. */
@Composable
internal fun rememberFriendPhotoPicker(controller: () -> FriendFormController?): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val processor: PhotoProcessor = remember { AndroidPhotoProcessor() }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            val target = controller()
            if (uri != null && target != null) {
                target.beginPhoto()
                scope.launch {
                    when (val result = processor.readPickedPhoto(context, uri)) {
                        is PhotoResult.Ready -> target.photoReady(result.jpeg)
                        PhotoResult.Refused -> target.photoRefused()
                    }
                }
            }
        }
    return { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

/** The picture sheet of a friend form. */
@Composable
internal fun FriendPicturePicker(
    visible: Boolean,
    controller: FriendFormController?,
    onPickPhoto: () -> Unit,
    onClose: () -> Unit,
) {
    val form = controller?.state?.collectAsState()?.value
    val photo = remember(form?.newPhoto) { form?.newPhoto?.toBitmap() }
    FriendPictureSheet(
        visible = visible && controller != null,
        initial =
            form
                ?.name
                ?.trim()
                ?.firstOrNull()
                ?.uppercase()
                .orEmpty(),
        selectedAvatar = form?.avatarIndex,
        photo = photo,
        refused = form?.photoRefused == true,
        onPickPhoto = onPickPhoto,
        onPickAvatar = {
            controller?.chooseAvatar(it)
            onClose()
        },
        onRemove = {
            controller?.removePicture()
            onClose()
        },
        onClose = onClose,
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
