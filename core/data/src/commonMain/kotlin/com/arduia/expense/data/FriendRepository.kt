package com.arduia.expense.data

import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendError
import com.arduia.expense.domain.FriendField
import kotlinx.coroutines.flow.Flow

/** The editable part of a friend (REQ-PRD-3 R2). */
data class FriendDraft(
    val name: String,
    val avatarIndex: Int? = null,
    val phone: String? = null,
    val email: String? = null,
    val note: String? = null,
)

sealed interface FriendSaveResult {
    data class Saved(
        val friend: Friend,
    ) : FriendSaveResult

    data class Invalid(
        val errors: Map<FriendField, FriendError>,
    ) : FriendSaveResult
}

sealed interface FriendDeleteResult {
    data object Deleted : FriendDeleteResult

    data class HasRecords(
        val count: Int,
    ) : FriendDeleteResult

    /** The connection has to be ended first. */
    data object Connected : FriendDeleteResult
}

/** Saved friends and their pictures (REQ-PRD-3). Records keep linking by name; see TD-PRD-3 D2. */
interface FriendRepository {
    fun observeAll(): Flow<List<Friend>>

    suspend fun getAll(): Result<List<Friend>>

    suspend fun getById(id: String): Result<Friend?>

    suspend fun create(
        draft: FriendDraft,
        photo: ByteArray? = null,
    ): Result<FriendSaveResult>

    /** Updates the friend; a changed name is rewritten onto every linked loan, split and payment in one transaction. */
    suspend fun update(
        id: String,
        draft: FriendDraft,
        photo: PhotoChange = PhotoChange.Keep,
    ): Result<FriendSaveResult>

    suspend fun delete(id: String): Result<FriendDeleteResult>

    /** How many loans, splits and payments refer to the friend (R6). */
    suspend fun recordCount(id: String): Result<Int>

    suspend fun photo(id: String): Result<ByteArray?>

    /** Another number whenever a photo changed, also on another phone, so that one on screen is loaded again. */
    fun observePhotoVersion(): Flow<Long>

    /** Creates a friend for every loan, split or payment name that has none yet; idempotent (R9). */
    suspend fun linkAll(): Result<Int>

    /** Makes sure [name] is a friend, returning it; used when a loan or split is saved (R7). */
    suspend fun ensure(name: String): Result<Friend>
}

sealed interface PhotoChange {
    data object Keep : PhotoChange

    data object Remove : PhotoChange

    class Set(
        val jpeg: ByteArray,
    ) : PhotoChange
}
