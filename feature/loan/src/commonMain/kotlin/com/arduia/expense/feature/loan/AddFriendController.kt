package com.arduia.expense.feature.loan

import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.Result
import com.arduia.expense.data.SplitPeopleRepository
import com.arduia.expense.domain.AddFriendCheck
import com.arduia.expense.domain.AddFriendStep
import com.arduia.expense.domain.BillShare
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendAvatars
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.SharedCost
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

/** Somebody to save as a friend: a person of [bill], or, without one, a new friend typed in Friends. */
data class AddFriendRequest(
    /** Another number each time, so that the same person can be asked for again. */
    val opening: Int,
    val name: String = "",
    /** Its share ID is null while the split is not saved. */
    val bill: BillShare? = null,
    val friendKeysOnBill: Set<String> = emptySet(),
    /** Everybody else on the bill, friend or not: a name is on a split once (R6). */
    val otherKeysOnBill: Set<String> = emptySet(),
) {
    fun isOnBill(typed: String): Boolean = PersonKey.of(typed).let { it in friendKeysOnBill || it in otherKeysOnBill }
}

data class BillTick(
    val bill: BillShare,
    val isTicked: Boolean = true,
    /** The bill it was opened from, which always stays ticked. */
    val isThisBill: Boolean = false,
)

/** What is asked at the moment (REQ-SHC-3 R4, R8–R11). */
sealed interface AddFriendState {
    /** Nothing to show: checking, or saving without a question. */
    data object Working : AddFriendState

    data class Bills(
        val name: String,
        val rows: List<BillTick>,
        /** Already stored when they were typed in the form; the other bills are asked about afterwards. */
        val saved: Friend? = null,
        val isSaving: Boolean = false,
    ) : AddFriendState

    data class SameFriend(
        val friend: Friend,
        val isSaving: Boolean = false,
    ) : AddFriendState

    /** New friend; [initialName] is what the person is called so far, "Person 4" too, to be corrected. */
    data class Form(
        val initialName: String = "",
    ) : AddFriendState
}

sealed interface AddFriendResult {
    /**
     * [shareIds] are the saved shares that are theirs now; [isNew] is false when a bill joined a friend
     * from before.
     */
    data class Added(
        val friend: Friend,
        val shareIds: Set<String>,
        val isNew: Boolean,
    ) : AddFriendResult

    data class AlreadyOnBill(
        val name: String,
    ) : AddFriendResult

    /** Nothing was changed. */
    data object Failed : AddFriendResult
}

/**
 * Saves one person as a friend, asking first only when the name leaves a doubt. Each answer returns how it ended,
 * or null while there is still something to ask.
 */
class AddFriendController(
    val request: AddFriendRequest,
    private val people: SplitPeopleRepository,
    private val friends: Flow<List<Friend>>,
    private val splits: Flow<List<SharedCost>>,
) {
    private val _state =
        MutableStateFlow(if (request.bill == null) AddFriendState.Form(request.name.trim()) else AddFriendState.Working)
    val state: StateFlow<AddFriendState> = _state.asStateFlow()

    private val shareId: String? get() = request.bill?.shareId

    suspend fun start(): AddFriendResult? {
        if (_state.value != AddFriendState.Working) return null
        val step =
            AddFriendCheck.check(request.name, shareId, request.friendKeysOnBill, friends.first(), splits.first())
        return when (step) {
            AddFriendStep.SaveNow -> save(emptyList())
            AddFriendStep.AskName -> askForm()
            is AddFriendStep.AskSameFriend -> ask(AddFriendState.SameFriend(step.friend))
            is AddFriendStep.AlreadyOnBill -> AddFriendResult.AlreadyOnBill(step.friend.name)
            is AddFriendStep.AskBills -> {
                val here = listOfNotNull(request.bill).map { BillTick(it, isThisBill = true) }
                ask(AddFriendState.Bills(request.name.trim(), here + step.others.map { BillTick(it) }))
            }
        }
    }

    fun toggle(bill: BillShare) {
        val asked = _state.value as? AddFriendState.Bills ?: return
        if (asked.isSaving) return
        _state.value =
            asked.copy(
                rows =
                    asked.rows.map {
                        if (it.bill == bill && !it.isThisBill) it.copy(isTicked = !it.isTicked) else it
                    },
            )
    }

    suspend fun saveBills(): AddFriendResult? {
        val asked = _state.value as? AddFriendState.Bills
        if (asked == null || asked.isSaving) return null
        _state.value = asked.copy(isSaving = true)
        val ticked = asked.rows.filter { it.isTicked && !it.isThisBill }.mapNotNull { it.bill.shareId }
        return if (asked.saved == null) save(ticked) else join(asked, asked.saved, ticked)
    }

    private suspend fun join(
        asked: AddFriendState.Bills,
        saved: Friend,
        ticked: List<String>,
    ): AddFriendResult {
        val joined = ticked.filter { (people.joinToFriend(it, saved.id) as? Result.Success)?.data == true }
        // The friend is there whatever happened to the other bills; only what was not joined is reported.
        return if (ticked.isNotEmpty() && joined.isEmpty()) {
            _state.value = asked
            AddFriendResult.Failed
        } else {
            added(saved, joined)
        }
    }

    suspend fun sameFriend(): AddFriendResult? {
        val asked = _state.value as? AddFriendState.SameFriend
        if (asked == null || asked.isSaving) return null
        _state.value = asked.copy(isSaving = true)
        return use(asked.friend)
    }

    /** "No, someone else": they need a name of their own. */
    fun someoneElse() {
        val asked = _state.value as? AddFriendState.SameFriend
        if (asked != null && !asked.isSaving) askForm()
    }

    /** The friend a typed name belongs to, offered only where there is a bill to add to them. */
    fun offeredFriend(
        typed: String,
        friends: List<Friend>,
    ): Friend? = if (request.bill == null) null else friends.firstOrNull { it.key == PersonKey.of(typed) }

    suspend fun use(friend: Friend): AddFriendResult {
        val share = shareId
        return when {
            friend.key in request.friendKeysOnBill -> AddFriendResult.AlreadyOnBill(friend.name)
            share == null -> AddFriendResult.Added(friend, emptySet(), isNew = false)
            else ->
                when (val joined = people.joinToFriend(share, friend.id)) {
                    is Result.Success ->
                        if (joined.data) {
                            AddFriendResult.Added(friend, setOf(share), isNew = false)
                        } else {
                            AddFriendResult.AlreadyOnBill(friend.name)
                        }
                    else -> AddFriendResult.Failed
                }
        }
    }

    /** What Save in the form does. */
    suspend fun create(
        draft: FriendDraft,
        photo: ByteArray?,
    ): Result<FriendSaveResult> = people.addFriend(draft, photo, shareId)

    /** The form stored [friend]; the name may be on other bills too. */
    suspend fun formSaved(friend: Friend): AddFriendResult? {
        val others = AddFriendCheck.billsNamed(friend.name, splits.first()).filter { it.shareId != shareId }
        return if (others.isEmpty()) {
            added(friend, emptyList())
        } else {
            ask(AddFriendState.Bills(friend.name, others.map { BillTick(it) }, saved = friend))
        }
    }

    /** Closing keeps a friend the form has stored already. */
    fun close(): AddFriendResult? = (_state.value as? AddFriendState.Bills)?.saved?.let { added(it, emptyList()) }

    private suspend fun save(alsoShareIds: List<String>): AddFriendResult? {
        val draft = FriendDraft(request.name.trim(), avatarIndex = FriendAvatars.pick(friends.first()))
        val saved = people.addFriend(draft, null, shareId, alsoShareIds)
        return when (val result = (saved as? Result.Success)?.data) {
            is FriendSaveResult.Saved -> added(result.friend, alsoShareIds)
            // Such as a name longer than a friend's may be.
            is FriendSaveResult.Invalid -> askForm()
            null -> AddFriendResult.Failed
        }
    }

    private fun added(
        friend: Friend,
        others: List<String>,
    ) = AddFriendResult.Added(friend, (listOfNotNull(shareId) + others).toSet(), isNew = true)

    private fun askForm() = ask(AddFriendState.Form(request.name.trim()))

    private fun ask(state: AddFriendState): AddFriendResult? {
        _state.value = state
        return null
    }
}
