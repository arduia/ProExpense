package com.arduia.expense.feature.loan

import com.arduia.expense.data.FriendDeleteResult
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.PhotoChange
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendError
import com.arduia.expense.domain.FriendField
import com.arduia.expense.domain.FriendRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Everything the New friend sheet and the Edit screen show (REQ-PRD-3 R2–R6, R10). */
data class FriendFormSnapshot(
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val note: String = "",
    val avatarIndex: Int? = null,
    /** A photo picked in this form and already processed; null when none was picked. */
    val newPhoto: ByteArray? = null,
    val photoRemoved: Boolean = false,
    val hasStoredPhoto: Boolean = false,
    val expanded: Boolean = false,
    val processing: Boolean = false,
    val photoRefused: Boolean = false,
    val saving: Boolean = false,
    val submitted: Boolean = false,
    val errors: Map<FriendField, FriendError> = emptyMap(),
    val canSave: Boolean = false,
    val recordCount: Int = 0,
    val deleted: Boolean = false,
) {
    val hasPicture: Boolean get() = avatarIndex != null || newPhoto != null || (hasStoredPhoto && !photoRemoved)
}

/** What a finished save produced. */
sealed interface FriendFormOutcome {
    data class Saved(
        val friend: Friend,
    ) : FriendFormOutcome

    data object Blocked : FriendFormOutcome

    /** Nothing was stored; the form keeps what was typed. */
    data object Failed : FriendFormOutcome
}

/** Stores a new friend; a form opened from a split also makes the person of that split the friend. */
typealias CreateFriend = suspend (FriendDraft, ByteArray?) -> Result<FriendSaveResult>

/**
 * Holds the form state of one friend being created ([editing] null) or edited. Save is disabled while a
 * photo is processed or the save runs, so no half-done state is ever stored (REQ-PRD-3 R3, R10).
 * A new friend starts with [blank]: a name typed before, and an avatar (R27).
 * With [saved] false, [editing] is only known from a record ("Person 2"); saving makes them a friend first (R22).
 */
class FriendFormController(
    private val repository: FriendRepository,
    private val editing: Friend? = null,
    recordCount: Int = 0,
    blank: FriendFormSnapshot = FriendFormSnapshot(),
    saved: Boolean = true,
    private val create: CreateFriend = repository::create,
) {
    private var friends: List<Friend> = emptyList()
    private var storedId: String? = editing?.id?.takeIf { saved }
    private val original =
        editing?.let {
            FriendFormSnapshot(
                name = it.name,
                phone = it.phone.orEmpty(),
                email = it.email.orEmpty(),
                note = it.note.orEmpty(),
                avatarIndex = it.avatarIndex,
                hasStoredPhoto = it.hasPhoto,
                expanded = true,
            )
        }
    private val _state =
        MutableStateFlow((original ?: blank).copy(recordCount = recordCount))
    val state: StateFlow<FriendFormSnapshot> = _state.asStateFlow()

    init {
        recompute()
    }

    fun updateFriends(all: List<Friend>) {
        friends = all
        // The friend being stored arrives here before the save ends; their own name is not a taken one.
        if (!_state.value.saving) recompute()
    }

    fun setName(value: String) = change { copy(name = value.take(FriendRules.NAME_MAX + 1)) }

    fun setPhone(value: String) = change { copy(phone = value.take(FriendRules.PHONE_MAX + 1)) }

    fun setEmail(value: String) = change { copy(email = value.take(FriendRules.EMAIL_MAX + 1)) }

    fun setNote(value: String) = change { copy(note = value.take(FriendRules.NOTE_MAX + 1)) }

    fun expand() = change { copy(expanded = true) }

    fun chooseAvatar(index: Int) =
        change {
            copy(
                avatarIndex = index,
                newPhoto = null,
                photoRemoved = hasStoredPhoto,
                processing = false,
                photoRefused = false,
            )
        }

    fun removePicture() =
        change {
            copy(avatarIndex = null, newPhoto = null, photoRemoved = true, processing = false, photoRefused = false)
        }

    fun beginPhoto() = change { copy(processing = true, photoRefused = false) }

    /** The photo is open and its part still to be chosen; the picture is the one it was (R23). */
    fun photoOpened() = change { copy(processing = false) }

    fun photoReady(jpeg: ByteArray) = change { copy(processing = false, newPhoto = jpeg, avatarIndex = null, photoRemoved = false) }

    fun photoRefused() = change { copy(processing = false, photoRefused = true) }

    fun refusalSeen() = change { copy(photoRefused = false) }

    /** Stores the friend; null when the form is invalid (errors are then in [state]). */
    suspend fun save(): FriendFormOutcome? {
        val s = _state.value
        if (s.saving || s.processing) return null
        _state.update { it.copy(submitted = true, saving = true) }
        recompute()
        if (_state.value.errors.isNotEmpty()) {
            _state.update { it.copy(saving = false) }
            recompute()
            return null
        }
        val draft = FriendDraft(s.name, s.avatarIndex, s.phone, s.email, s.note)
        val result =
            if (editing == null) {
                create(draft, s.newPhoto)
            } else {
                val photo =
                    when {
                        s.newPhoto != null -> PhotoChange.Set(s.newPhoto)
                        s.photoRemoved -> PhotoChange.Remove
                        else -> PhotoChange.Keep
                    }
                val id = storedId ?: (repository.ensure(editing.name) as? Result.Success)?.data?.id
                storedId = id
                id?.let { repository.update(it, draft, photo) }
            }
        val stored = (result as? Result.Success)?.data
        if (stored is FriendSaveResult.Saved) storedId = stored.friend.id
        _state.update { it.copy(saving = false) }
        return when (stored) {
            is FriendSaveResult.Saved -> FriendFormOutcome.Saved(stored.friend)
            is FriendSaveResult.Invalid -> {
                _state.update { it.copy(errors = stored.errors) }
                null
            }
            null -> FriendFormOutcome.Failed
        }
    }

    suspend fun delete(): FriendFormOutcome? {
        val id = editing?.id ?: return null
        val result = (repository.delete(id) as? Result.Success)?.data
        return when (result) {
            FriendDeleteResult.Deleted -> {
                _state.update { it.copy(deleted = true) }
                FriendFormOutcome.Saved(editing)
            }
            FriendDeleteResult.Connected -> FriendFormOutcome.Blocked
            is FriendDeleteResult.HasRecords -> {
                _state.update { it.copy(recordCount = result.count) }
                FriendFormOutcome.Blocked
            }
            null -> null
        }
    }

    private fun change(edit: FriendFormSnapshot.() -> FriendFormSnapshot) {
        _state.update { it.edit() }
        recompute()
    }

    private fun recompute() {
        _state.update { s ->
            val all = FriendRules.validate(storedId, s.name, s.phone, s.email, s.note, friends)
            // A taken name or a malformed value shows at once; "empty" waits for a save attempt.
            val shown = all.filter { (field, error) -> s.submitted || error != FriendError.NAME_EMPTY || field != FriendField.NAME }
            val dirty = original == null || s.differsFrom(original) || s.newPhoto != null || s.photoRemoved
            s.copy(errors = shown, canSave = all.isEmpty() && dirty)
        }
    }

    private fun FriendFormSnapshot.differsFrom(o: FriendFormSnapshot) =
        name.trim() != o.name || phone.trim() != o.phone || email.trim() != o.email || note.trim() != o.note || avatarIndex != o.avatarIndex
}
