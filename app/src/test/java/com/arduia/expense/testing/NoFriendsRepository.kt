package com.arduia.expense.testing

import com.arduia.expense.data.FriendDeleteResult
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.PhotoChange
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Friend
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** A friends store with nobody in it, for tests that wire an overlay entry but are not about friends. */
class NoFriendsRepository : FriendRepository {
    override fun observeAll(): Flow<List<Friend>> = flowOf(emptyList())

    override suspend fun getAll(): Result<List<Friend>> = Result.Success(emptyList())

    override suspend fun getById(id: String): Result<Friend?> = Result.Success(null)

    override suspend fun create(
        draft: FriendDraft,
        photo: ByteArray?,
    ): Result<FriendSaveResult> = error("unused")

    override suspend fun update(
        id: String,
        draft: FriendDraft,
        photo: PhotoChange,
    ): Result<FriendSaveResult> = error("unused")

    override suspend fun delete(id: String): Result<FriendDeleteResult> = Result.Success(FriendDeleteResult.Deleted)

    override suspend fun recordCount(id: String): Result<Int> = Result.Success(0)

    override suspend fun photo(id: String): Result<ByteArray?> = Result.Success(null)

    override fun observePhotoVersion(): Flow<Long> = flowOf(0L)

    override suspend fun linkAll(): Result<Int> = Result.Success(0)

    override suspend fun ensure(name: String): Result<Friend> = Result.Success(Friend(id = "f", name = name))
}
