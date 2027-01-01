package com.arduia.expense.storage.repository

import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.Result
import com.arduia.expense.data.SplitPeopleRepository
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.db.Split_share
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SqlDelightSplitPeopleRepository(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val newId: () -> String = ::randomId,
) : SplitPeopleRepository {
    private val people get() = database.personQueries
    private val splits get() = database.splitQueries

    override suspend fun addFriend(
        draft: FriendDraft,
        photo: ByteArray?,
        shareId: String?,
        alsoShareIds: List<String>,
    ): Result<FriendSaveResult> =
        inTransaction {
            val shares = (listOfNotNull(shareId) + alsoShareIds).distinct().map(::share)
            // The person on the split becomes the friend, so that two phones saving the same one make one friend.
            val result = database.createFriend(draft, photo) { shares.firstOrNull()?.person_id ?: newId() }
            if (result is FriendSaveResult.Saved) shares.forEach { give(it, result.friend.id) }
            result
        }

    override suspend fun joinToFriend(
        shareId: String,
        friendId: String,
    ): Result<Boolean> =
        inTransaction {
            val share = share(shareId)
            val isThere = splits.selectShares(share.split_id).executeAsList().any { it.person_id == friendId }
            if (!isThere) give(share, checkNotNull(people.selectFriend(friendId).executeAsOneOrNull()).id)
            !isThere
        }

    override suspend fun setPaid(
        shareId: String,
        isPaid: Boolean,
    ): Result<Unit> = inTransaction { splits.setSharePaid(if (isPaid) 1L else 0L, share(shareId).id) }

    private fun give(
        share: Split_share,
        friendId: String,
    ) {
        splits.setSharePerson(friendId, share.id)
        people.deleteUnusedPerson(share.person_id)
    }

    private fun share(id: String): Split_share {
        val found = splits.selectShare(id).executeAsOneOrNull()
        return checkNotNull(found) { "No share $id" }
    }

    private suspend fun <T> inTransaction(block: () -> T): Result<T> =
        withContext(dispatcher) { catchingResult { database.transactionWithResult { block() } } }
}
