package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import com.arduia.expense.data.FriendDeleteResult
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.PhotoChange
import com.arduia.expense.data.Result
import com.arduia.expense.domain.FRIEND_AVATAR_COUNT
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendAvatars
import com.arduia.expense.domain.FriendRules
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.Friend_row
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private fun Friend_row.toDomain() =
    Friend(
        id = id,
        name = name,
        avatarIndex = avatar_index?.toInt(),
        hasPhoto = has_photo,
        phone = phone,
        email = email,
        note = note,
        updatedAtEpochMillis = changed_at,
        separateKey = name_key.takeIf(PersonKey::isSeparate),
    )

class SqlDelightFriendRepository(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val newId: () -> String = ::randomId,
) : FriendRepository {
    private val q get() = database.personQueries

    override fun observeAll(): Flow<List<Friend>> =
        q
            .selectAllFriends()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.mapNotNull { runCatching { it.toDomain() }.getOrNull() } }

    override suspend fun getAll(): Result<List<Friend>> =
        withContext(dispatcher) { catchingResult { q.selectAllFriends().executeAsList().map { it.toDomain() } } }

    override suspend fun getById(id: String): Result<Friend?> =
        withContext(dispatcher) { catchingResult { q.selectFriend(id).executeAsOneOrNull()?.toDomain() } }

    override suspend fun create(
        draft: FriendDraft,
        photo: ByteArray?,
    ): Result<FriendSaveResult> =
        withContext(dispatcher) {
            catchingResult {
                database.transactionWithResult { database.createFriend(draft, photo, newId) }
            }
        }

    override suspend fun update(
        id: String,
        draft: FriendDraft,
        photo: PhotoChange,
    ): Result<FriendSaveResult> =
        withContext(dispatcher) {
            catchingResult {
                database.transactionWithResult {
                    val old = q.selectFriend(id).executeAsOneOrNull() ?: error("Friend $id not found")
                    val errors = database.friendErrors(id, draft)
                    if (errors != null) return@transactionWithResult errors
                    val name = draft.name.trim()
                    val key = PersonKey.renamed(old.name_key, name)
                    database.writeFriend(id, draft.copy(name = name), key)
                    when (photo) {
                        PhotoChange.Keep -> Unit
                        PhotoChange.Remove -> q.deletePhoto(id)
                        is PhotoChange.Set -> q.upsertPhoto(id, photo.jpeg)
                    }
                    if (old.name_key != key) {
                        q.renameEverybody(name = name, key = key, oldKey = old.name_key)
                        People(database).joinSameNames()
                    }
                    val kept = q.findByKey(key).executeAsOneOrNull()?.id ?: id
                    FriendSaveResult.Saved(q.selectFriend(kept).executeAsOne().toDomain())
                }
            }
        }

    override suspend fun delete(id: String): Result<FriendDeleteResult> =
        withContext(dispatcher) {
            catchingResult {
                database.transactionWithResult {
                    val friend =
                        q.selectFriend(id).executeAsOneOrNull()
                            ?: return@transactionWithResult FriendDeleteResult.Deleted
                    val count = countRecords(friend.name_key)
                    if (!FriendRules.canDelete(count)) return@transactionWithResult FriendDeleteResult.HasRecords(count)
                    val links = database.friendAccountQueries
                    val link = links.selectByPerson(id).executeAsOneOrNull()
                    if (link != null && link.state != LINK_ENDED) return@transactionWithResult FriendDeleteResult.Connected
                    link?.let { links.deleteLink(it.id) }
                    // Someone answered as "the same person" as another stays known by name for that answer.
                    q.selectIdsByKey(friend.name_key).executeAsList().forEach {
                        q.deletePhoto(it)
                        if (q.isJoined(it).executeAsOne()) q.forgetFriend(it) else q.deletePerson(it)
                    }
                    FriendDeleteResult.Deleted
                }
            }
        }

    override suspend fun recordCount(id: String): Result<Int> =
        withContext(dispatcher) {
            catchingResult { q.selectFriend(id).executeAsOneOrNull()?.let { countRecords(it.name_key) } ?: 0 }
        }

    override suspend fun photo(id: String): Result<ByteArray?> =
        withContext(dispatcher) {
            catchingResult { q.photoOf(id) }
        }

    override fun observePhotoVersion(): Flow<Long> = q.selectPhotoVersion().asFlow().mapToOne(dispatcher)

    override suspend fun linkAll(): Result<Int> =
        withContext(dispatcher) {
            catchingResult {
                database.transactionWithResult {
                    database.linkPeople()
                }
            }
        }

    override suspend fun ensure(name: String): Result<Friend> =
        withContext(dispatcher) {
            catchingResult {
                database.transactionWithResult {
                    val key = PersonKey.of(name)
                    val known = q.findByKey(key).executeAsOneOrNull()
                    val id = known?.id ?: newId()
                    if (known == null || known.is_friend == 0L) {
                        val spelling = known?.name ?: name.trim().take(FriendRules.NAME_MAX)
                        val friends = q.selectAllFriends().executeAsList().map { it.toDomain() }
                        database.writeFriend(id, FriendDraft(spelling, avatarIndex = FriendAvatars.pick(friends)))
                    }
                    q.selectFriend(id).executeAsOne().toDomain()
                }
            }
        }

    private fun countRecords(key: String): Int {
        val ids = q.selectIdsByKey(key).executeAsList()
        return q.countUses(ids).executeAsOne().toInt()
    }
}

/**
 * Somebody already named in a loan or a plan becomes the friend, with everything they are in.
 * Call it inside a transaction.
 */
internal fun ProExpenseDatabase.createFriend(
    draft: FriendDraft,
    photo: ByteArray?,
    newId: () -> String,
): FriendSaveResult {
    friendErrors(null, draft)?.let { return it }
    val id = personQueries.findByKey(PersonKey.of(draft.name)).executeAsOneOrNull()?.id ?: newId()
    writeFriend(id, draft)
    if (photo != null) personQueries.upsertPhoto(id, photo)
    return FriendSaveResult.Saved(personQueries.selectFriend(id).executeAsOne().toDomain())
}

private fun ProExpenseDatabase.friendErrors(
    id: String?,
    draft: FriendDraft,
): FriendSaveResult.Invalid? {
    val others = personQueries.selectAllFriends().executeAsList().map { it.toDomain() }
    val errors = FriendRules.validate(id, draft.name, draft.phone, draft.email, draft.note, others)
    return if (errors.isEmpty()) null else FriendSaveResult.Invalid(errors)
}

/** Everybody named in a loan becomes a friend, and nobody without a name stays one. Call it inside a transaction. */
internal fun ProExpenseDatabase.linkPeople(): Int {
    People(this).joinSameNames()
    val known =
        personQueries
            .selectAllFriends()
            .executeAsList()
            .map { it.name_key }
            .toMutableSet()
    val new = personQueries.selectUnsavedPeople().executeAsList().filter { known.add(it.name_key) }
    new.forEach { personQueries.markFriend(it.id) }
    tidySplitPeople()
    return new.size
}

internal fun ProExpenseDatabase.writeFriend(
    id: String,
    draft: FriendDraft,
    key: String = PersonKey.of(draft.name),
) {
    val name = draft.name.trim()
    personQueries.upsertFriend(
        id = id,
        name = name,
        name_key = key,
        avatar_index = draft.avatarIndex?.takeIf { it in 0 until FRIEND_AVATAR_COUNT }?.toLong(),
        phone = draft.phone.cleaned(),
        email = draft.email.cleaned(),
        note = draft.note.cleaned(),
    )
}

internal const val LINK_ENDED = 2L

private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
