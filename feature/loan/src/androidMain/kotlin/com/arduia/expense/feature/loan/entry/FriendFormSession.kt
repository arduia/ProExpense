package com.arduia.expense.feature.loan.entry

import androidx.compose.runtime.Stable
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendAvatars
import com.arduia.expense.domain.PhotoResult
import com.arduia.expense.feature.loan.AddFriendController
import com.arduia.expense.feature.loan.AddFriendResult
import com.arduia.expense.feature.loan.CreateFriend
import com.arduia.expense.feature.loan.FriendFormController
import com.arduia.expense.feature.loan.FriendFormSnapshot
import com.arduia.expense.feature.loan.photo.PickedPhoto
import com.arduia.expense.shared.CropSquare
import com.arduia.expense.ui.design.PictureCropUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class AddFriendAnswer(
    val opening: Int,
    val result: AddFriendResult,
)

/**
 * What is typed and picked in the open friend form, New friend or Edit info, with the photo being cropped.
 * Held above the PIN lock it survives choosing a photo, which sends the app to the background and locks it
 * (REQ-PRD-3 R25). Nothing of it is written to disk.
 */
@Stable
class FriendFormSession(
    private val repository: FriendRepository,
    private val scope: CoroutineScope,
) {
    private var known = emptyList<Friend>()
    private var key: String? = null
    private var photoJob: Job? = null
    private var picked: PickedPhoto? = null

    var controller: FriendFormController? = null
        private set

    /** The friend being edited; null in New friend. */
    var friend: Friend? = null
        private set

    private val _pictureOpen = MutableStateFlow(false)
    val pictureOpen: StateFlow<Boolean> = _pictureOpen.asStateFlow()

    private val _crop = MutableStateFlow<PictureCropUi?>(null)
    val crop: StateFlow<PictureCropUi?> = _crop.asStateFlow()

    /** Opens the system photo picker; its answer comes back through [photoPicked]. */
    var launchPhotoPicker: () -> Unit = {}

    private var adding: AddFriendController? = null

    private val answered = MutableStateFlow<AddFriendAnswer?>(null)

    /** How the last add ended; kept until it is read, so one that ends under the PIN lock is not lost. */
    internal val addResult: StateFlow<AddFriendAnswer?> = answered.asStateFlow()

    /** The questions of one opening, as they were left. */
    internal fun adding(
        opening: Int,
        create: () -> AddFriendController,
    ): AddFriendController {
        adding?.takeIf { it.request.opening == opening }?.let { return it }
        return create().also {
            adding = it
            answer(it) { start() }
        }
    }

    internal fun answer(
        from: AddFriendController,
        ask: suspend AddFriendController.() -> AddFriendResult?,
    ) {
        scope.launch {
            from.ask()?.let { answered.value = AddFriendAnswer(from.request.opening, it) }
        }
    }

    internal fun answerRead() {
        answered.value = null
    }

    fun friendsChanged(friends: List<Friend>) {
        known = friends
    }

    /** The form opened as [key], as it was left; null when it is not the one held. */
    fun held(key: String): FriendFormController? = controller?.takeIf { this.key == key }

    fun newFriend(
        key: String,
        initialName: String = "",
        create: CreateFriend = repository::create,
    ): FriendFormController =
        held(key)
            ?: start(
                key,
                null,
                FriendFormController(
                    repository,
                    // Picked before the form opens, so that the picture never changes while it is looked at.
                    blank = FriendFormSnapshot(name = initialName, avatarIndex = FriendAvatars.pick(known)),
                    create = create,
                ),
            )

    /** With [saved] false the friend is only known from a record (R22). */
    fun edit(
        key: String,
        friend: Friend,
        recordCount: Int,
        saved: Boolean,
    ): FriendFormController {
        held(key)?.let { return it }
        return start(key, friend, FriendFormController(repository, friend, recordCount, saved = saved))
    }

    private fun start(
        key: String,
        friend: Friend?,
        controller: FriendFormController,
    ): FriendFormController {
        clear()
        this.key = key
        this.friend = friend
        this.controller = controller
        return controller
    }

    /** Forgets the form; called as one opens, so a closing one keeps what it shows while it slides away. */
    fun clear() {
        leave()
        key = null
        friend = null
        controller = null
    }

    /** The form is closing: a photo still on its way no longer opens anything. */
    fun leave() {
        dropPhoto()
        _pictureOpen.value = false
    }

    fun openPicture() {
        controller?.refusalSeen()
        _pictureOpen.value = true
    }

    fun closePicture() {
        _pictureOpen.value = false
    }

    fun pickAvatar(index: Int) = choose { chooseAvatar(index) }

    fun removePicture() = choose { removePicture() }

    private fun choose(change: FriendFormController.() -> Unit) {
        // A photo still being opened must not replace this newer choice.
        dropPhoto()
        controller?.change()
        _pictureOpen.value = false
    }

    fun photoPicked(read: suspend () -> PickedPhoto?) {
        val form = controller ?: return
        dropPhoto()
        form.beginPhoto()
        photoJob =
            scope.launch {
                val photo = read()
                if (photo == null) {
                    refuse(form)
                } else {
                    picked = photo
                    _crop.value = PictureCropUi(photo.preview)
                    form.photoOpened()
                }
            }
    }

    fun cropChanged(square: CropSquare) = _crop.update { if (it?.busy == false) it.copy(square = square) else it }

    /** Back to the picture sheet; the picture in the form stays as it was. */
    fun closeCrop() {
        if (_crop.value?.busy == true) return
        picked = null
        _pictureOpen.value = true
        _crop.value = null
    }

    fun useCrop() {
        val form = controller
        val photo = picked
        val crop = _crop.value?.takeIf { !it.busy }
        if (form == null || photo == null || crop == null) return
        _crop.value = crop.copy(busy = true)
        photoJob =
            scope.launch {
                when (val part = photo.cut(crop.square)) {
                    is PhotoResult.Ready -> {
                        // Into the form before the page slides away, so the old picture never shows under it.
                        form.photoReady(part.jpeg)
                        _pictureOpen.value = false
                        picked = null
                        _crop.value = null
                    }
                    PhotoResult.Refused -> refuse(form)
                }
            }
    }

    /** The reason is written in the sheet, so the sheet comes back if it was closed meanwhile. */
    private fun refuse(form: FriendFormController) {
        form.photoRefused()
        _pictureOpen.value = true
        picked = null
        _crop.value = null
    }

    private fun dropPhoto() {
        photoJob?.cancel()
        photoJob = null
        picked = null
        _crop.value = null
        controller?.photoOpened()
    }
}
