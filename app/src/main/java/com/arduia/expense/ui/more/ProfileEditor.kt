package com.arduia.expense.ui.more

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.data.FoundProfile
import com.arduia.expense.data.ProfileChoices
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.domain.ProfilePicture
import com.arduia.expense.feature.loan.photo.AndroidPhotoProcessor
import com.arduia.expense.feature.loan.photo.PickedPhoto
import com.arduia.expense.feature.loan.photo.openPickedPhoto
import com.arduia.expense.shared.CropSquare
import com.arduia.expense.ui.design.FRIEND_AVATAR_TILES
import com.arduia.expense.ui.design.PictureCropActions
import com.arduia.expense.ui.design.PictureCropUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

const val PROFILE_NAME_MAX = 30

/** The user's picture ready to draw: an avatar, a photo, or neither. */
@Immutable
data class ProfilePictureUi(
    val avatarIndex: Int? = null,
    val photo: ImageBitmap? = null,
) {
    val isEmpty: Boolean get() = avatarIndex == null && photo == null
}

/** What More says once after a save. */
sealed interface ProfileNotice {
    data class Saved(
        val changes: ProfileChoices,
    ) : ProfileNotice

    data object PictureNotSaved : ProfileNotice
}

/** What More, Your account and the setup draw. A null [draftPicture] means the saved picture is unchanged. */
@Immutable
data class ProfileEditorState(
    val isOpen: Boolean = false,
    /** Your account keeps a picture as soon as it is picked; the setup keeps everything at its end. */
    val isAccount: Boolean = false,
    val isNaming: Boolean = false,
    val pickerOpen: Boolean = false,
    val savedName: String = "",
    val savedPicture: ProfilePictureUi = ProfilePictureUi(),
    val name: String = "",
    val draftPicture: ProfilePictureUi? = null,
    val processing: Boolean = false,
    val photoRefused: Boolean = false,
    /** The photo whose part is being chosen; the picture sheet waits underneath. */
    val crop: PictureCropUi? = null,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val notice: ProfileNotice? = null,
    /** What the user typed or picked, so nothing from Google ever replaces it (REQ-ONB-2 R6). */
    val chosen: ProfileChoices = ProfileChoices(),
) {
    val picture: ProfilePictureUi get() = draftPicture ?: savedPicture

    private val nameChanged: Boolean get() = name.trim() != savedName.trim()

    /** With Google, a name that came with the account opens for typing only on purpose (REQ-MORE-3 R2). */
    fun isNameLocked(signedIn: Boolean): Boolean = signedIn && name.isNotBlank() && !chosen.name

    val canSave: Boolean get() =
        !processing &&
            !saving &&
            (nameChanged || draftPicture != null) &&
            (!nameChanged || name.trim().length <= PROFILE_NAME_MAX)
}

/**
 * The name and picture being changed, and keeping them (REQ-MORE-3). Above the PIN lock: the system photo picker sends
 * the app to the background, the lock replaces the shell, and the edits must still be there after (C13).
 */
@Stable
class ProfileEditor(
    private val scope: CoroutineScope,
    private val repository: ProfileRepository,
    private val decode: suspend (ByteArray) -> ImageBitmap?,
    initial: ProfileEditorState = ProfileEditorState(),
) {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<ProfileEditorState> = _state.asStateFlow()

    /** Opens the system photo picker; its answer comes back through [photoPicked]. */
    var launchPhotoPicker: () -> Unit = {}

    private var picked: PickedPhoto? = null
    private var photoJpeg: ByteArray? = null
    private var photoJob: Job? = null

    /** Keeps the last picture until the next one is decoded, so the corner is never blank (R8). */
    suspend fun observePicture() {
        repository.observePicture().catch { }.collectLatest { stored ->
            val shown = stored.toUi()
            _state.update { it.copy(savedPicture = shown) }
        }
    }

    fun open(
        savedName: String,
        isAccount: Boolean = false,
    ) {
        dropPhoto()
        _state.update {
            ProfileEditorState(
                isOpen = true,
                isAccount = isAccount,
                savedName = savedName,
                name = savedName,
                savedPicture = it.savedPicture,
            )
        }
    }

    /** Drops the edits (R6). The draft stays on the page while it slides away; [open] starts clean. */
    fun close() {
        if (_state.value.saving) return
        dropPhoto()
        _state.update { it.copy(isOpen = false, isNaming = false, pickerOpen = false, processing = false, crop = null) }
    }

    fun startNaming() = edit { it.copy(isNaming = true, name = it.savedName) }

    /** Drops what was typed (R6). */
    fun stopNaming() = edit { it.copy(isNaming = false, name = it.savedName) }

    /** The pencil: from here the name is the user's own. */
    fun unlockName() = edit { it.copy(chosen = it.chosen.copy(name = true)) }

    fun setName(name: String) {
        edit {
            // Refused rather than cut (REQ-ONB-1 R8); a longer name saved earlier can still be shortened.
            if (name.length <= PROFILE_NAME_MAX || name.length < it.name.length) {
                it.copy(name = name, chosen = it.chosen.copy(name = true))
            } else {
                it
            }
        }
    }

    fun openPicker() = edit { it.copy(pickerOpen = true, photoRefused = false) }

    fun closePicker() = _state.update { it.copy(pickerOpen = false, photoRefused = false) }

    fun pickAvatar(index: Int) = choose(ProfilePictureUi(avatarIndex = index))

    fun removePicture() = choose(ProfilePictureUi())

    fun photoPicked(read: suspend () -> PickedPhoto?) {
        if (!_state.value.isOpen || _state.value.saving) return
        photoJob?.cancel()
        _state.update { it.copy(processing = true, photoRefused = false, saveFailed = false) }
        photoJob =
            scope.launch {
                val photo = read()
                picked = photo
                if (photo != null) {
                    _state.update { it.copy(processing = false, crop = PictureCropUi(photo.preview)) }
                } else {
                    refusePhoto()
                }
            }
    }

    fun cropChanged(square: CropSquare) =
        _state.update { if (it.crop?.busy == false) it.copy(crop = it.crop.copy(square = square)) else it }

    /** Back to the picture sheet; the picture on the page stays as it was. */
    fun closeCrop() {
        if (_state.value.crop?.busy == true) return
        picked = null
        _state.update { it.copy(crop = null) }
    }

    fun useCrop() {
        val crop = _state.value.crop
        val photo = picked
        if (crop == null || crop.busy || photo == null) return
        _state.update { it.copy(crop = crop.copy(busy = true)) }
        photoJob =
            scope.launch {
                val jpeg = (photo.cut(crop.square) as? PhotoResult.Ready)?.jpeg
                val image = jpeg?.let { decode(it) }
                picked = null
                if (image != null) {
                    photoJpeg = jpeg
                    _state.update {
                        it.copy(
                            crop = null,
                            pickerOpen = false,
                            draftPicture = ProfilePictureUi(photo = image),
                            chosen = it.chosen.copy(picture = true),
                        )
                    }
                    keepPicture()
                } else {
                    refusePhoto()
                }
            }
    }

    /** The reason is written in the sheet, so it comes back if it was closed meanwhile. */
    private fun refusePhoto() {
        _state.update { it.copy(processing = false, crop = null, pickerOpen = true, photoRefused = true) }
    }

    /** During setup, fills in what Google or Drive knows and the user has not chosen (REQ-ONB-2 R5, R6). */
    suspend fun suggest(found: FoundProfile) {
        val picture = found.picture.toUi()
        val jpeg = (found.picture as? ProfilePicture.Photo)?.jpeg
        _state.update {
            val takesName = !it.chosen.name && found.name.isNotBlank()
            // A photo being prepared is a choice already made.
            val takesPicture = !it.chosen.picture && !it.processing && it.crop == null && !picture.isEmpty
            if (takesPicture) photoJpeg = jpeg
            it.copy(
                name = if (takesName) found.name else it.name,
                draftPicture = if (takesPicture) picture else it.draftPicture,
            )
        }
    }

    /** The name was empty and has just arrived from Google; typed text is left alone. */
    fun nameFilled(name: String) =
        _state.update {
            val untouched = it.isOpen && it.savedName.isBlank() && it.name.isBlank()
            if (untouched) it.copy(savedName = name, name = name) else it
        }

    /** The picture to save after setup; null when there is none. */
    fun draftPicture(): ProfilePicture? = _state.value.draftPicture?.toDomain()

    /** [onNameSaved] runs just before the name closes, so More and Home never show the old one (R4). */
    fun saveName(onNameSaved: (String) -> Unit) {
        val draft = _state.value
        if (!draft.isNaming || !draft.canSave) return
        val name = draft.name.trim()
        store(name, picture = null) { now, isSaved ->
            if (isSaved) {
                onNameSaved(name)
                now.copy(
                    isNaming = false,
                    savedName = name,
                    name = name,
                    notice = ProfileNotice.Saved(ProfileChoices(name = true)),
                )
            } else {
                now.copy(saveFailed = true)
            }
        }
    }

    /** On Your account a picked picture is kept at once; if that fails, the old one is shown again. */
    private fun keepPicture() {
        val draft = _state.value
        val picture = draft.draftPicture
        if (!draft.isAccount || picture == null) return
        store(draft.savedName, picture.toDomain()) { now, isSaved ->
            dropPhoto()
            now.copy(
                savedPicture = if (isSaved) picture else now.savedPicture,
                draftPicture = null,
                notice =
                    if (isSaved) {
                        ProfileNotice.Saved(ProfileChoices(picture = true))
                    } else {
                        ProfileNotice.PictureNotSaved
                    },
            )
        }
    }

    private fun store(
        name: String,
        picture: ProfilePicture?,
        settle: (ProfileEditorState, Boolean) -> ProfileEditorState,
    ) {
        _state.update { it.copy(saving = true, saveFailed = false) }
        scope.launch {
            val isSaved = repository.saveProfile(name, picture) is Result.Success
            _state.value = settle(_state.value, isSaved).copy(saving = false)
        }
    }

    fun noticeShown() = _state.update { it.copy(notice = null) }

    private fun choose(picture: ProfilePictureUi) {
        if (_state.value.saving) return
        // A photo still being prepared must not replace this newer choice.
        dropPhoto()
        edit {
            it.copy(
                draftPicture = picture.takeIf { new -> new != it.savedPicture },
                pickerOpen = false,
                processing = false,
                crop = null,
                photoRefused = false,
                chosen = it.chosen.copy(picture = true),
            )
        }
        keepPicture()
    }

    private fun edit(change: (ProfileEditorState) -> ProfileEditorState) =
        _state.update { if (it.saving) it else change(it).copy(saveFailed = false) }

    private fun dropPhoto() {
        photoJob?.cancel()
        photoJob = null
        picked = null
        photoJpeg = null
    }

    private fun ProfilePictureUi.toDomain(): ProfilePicture {
        val jpeg = photoJpeg
        return when {
            photo != null && jpeg != null -> ProfilePicture.Photo(jpeg)
            avatarIndex != null -> ProfilePicture.Avatar(avatarIndex)
            else -> ProfilePicture.None
        }
    }

    private suspend fun ProfilePicture.toUi(): ProfilePictureUi =
        when (this) {
            ProfilePicture.None -> ProfilePictureUi()
            is ProfilePicture.Avatar ->
                ProfilePictureUi(avatarIndex = index.takeIf { it in 0 until FRIEND_AVATAR_TILES })
            is ProfilePicture.Photo -> ProfilePictureUi(photo = decode(jpeg))
        }

    companion object {
        private const val KEEP = -2
        private const val REMOVE = -1
        private const val SAVED_IS_ACCOUNT = 7
        private const val SAVED_IS_NAMING = 8

        /** Everything but a chosen photo, which is too large for saved state (TD-MORE-3 D5). */
        fun saver(create: (ProfileEditorState) -> ProfileEditor): Saver<ProfileEditor, Any> =
            listSaver(
                save = { editor ->
                    val s = editor.state.value
                    val draft = s.draftPicture
                    val picture =
                        when {
                            draft == null || draft.photo != null -> KEEP
                            else -> draft.avatarIndex ?: REMOVE
                        }
                    // A chosen photo is lost here, so Google's may fill the gap again.
                    val pictureChosen = s.chosen.picture && draft?.photo == null
                    listOf(
                        s.isOpen,
                        s.pickerOpen,
                        s.savedName,
                        s.name,
                        picture,
                        s.chosen.name,
                        pictureChosen,
                        s.isAccount,
                        s.isNaming,
                    )
                },
                restore = { saved ->
                    val picture = saved[4] as Int
                    create(
                        ProfileEditorState(
                            isOpen = saved[0] as Boolean,
                            pickerOpen = saved[1] as Boolean,
                            savedName = saved[2] as String,
                            name = saved[3] as String,
                            draftPicture =
                                when (picture) {
                                    KEEP -> null
                                    REMOVE -> ProfilePictureUi()
                                    else -> ProfilePictureUi(avatarIndex = picture)
                                },
                            chosen = ProfileChoices(name = saved[5] as Boolean, picture = saved[6] as Boolean),
                            isAccount = saved.getOrNull(SAVED_IS_ACCOUNT) == true,
                            isNaming = saved.getOrNull(SAVED_IS_NAMING) == true,
                        ),
                    )
                },
            )
    }
}

internal fun ProfileEditor.cropActions(): PictureCropActions {
    val editor = this
    return PictureCropActions(onSquare = editor::cropChanged, onUse = editor::useCrop, onBack = editor::closeCrop)
}

@Composable
fun rememberProfileEditor(): ProfileEditor {
    val repository: ProfileRepository = koinInject()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current.applicationContext
    val processor = remember { AndroidPhotoProcessor() }
    val create = { initial: ProfileEditorState -> ProfileEditor(scope, repository, ::decodePhoto, initial) }
    val editor = rememberSaveable(saver = ProfileEditor.saver(create)) { create(ProfileEditorState()) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri != null) editor.photoPicked { processor.openPickedPhoto(context, uri) }
        }
    SideEffect {
        editor.launchPhotoPicker = {
            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
    LaunchedEffect(editor) { editor.observePicture() }
    return editor
}

private suspend fun decodePhoto(jpeg: ByteArray): ImageBitmap? =
    withContext(Dispatchers.Default) {
        runCatching { BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)?.asImageBitmap() }.getOrNull()
    }
