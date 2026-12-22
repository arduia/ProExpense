package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.arduia.expense.data.FriendDeleteResult
import com.arduia.expense.data.FriendDraft
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.FriendSaveResult
import com.arduia.expense.data.PhotoChange
import com.arduia.expense.data.Result
import com.arduia.expense.domain.FRIEND_AVATAR_COUNT
import com.arduia.expense.domain.Friend
import com.arduia.expense.domain.FriendRules
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.mapping.parseParticipantsJson
import com.arduia.expense.storage.mapping.toParticipantsJson
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.random.Random

private fun com.arduia.expense.storage.db.Friend.toDomain() =
    Friend(
        id = id,
        name = name,
        avatarIndex = avatar_index?.toInt(),
        hasPhoto = has_photo == 1L,
        phone = phone,
        email = email,
        note = note,
        updatedAtEpochMillis = updated_at,
    )

class SqlDelightFriendRepository(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val newId: () -> String = { randomId() },
) : FriendRepository {
    private val q get() = database.friendQueries

    override fun observeAll(): Flow<List<Friend>> =
        q
            .selectAllFriends()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getAll(): Result<List<Friend>> =
        withContext(dispatcher) { catchingResult { q.selectAllFriends().executeAsList().map { it.toDomain() } } }

    override suspend fun getById(id: String): Result<Friend?> =
        withContext(dispatcher) { catchingResult { q.selectFriendById(id).executeAsOneOrNull()?.toDomain() } }

    override suspend fun create(
        draft: FriendDraft,
        photo: ByteArray?,
    ): Result<FriendSaveResult> =
        withContext(dispatcher) {
            catchingResult {
                database.transactionWithResult {
                    val errors = validate(null, draft)
                    if (errors != null) return@transactionWithResult errors
                    val id = newId()
                    insert(id, draft, hasPhoto = photo != null)
                    if (photo != null) q.upsertPhoto(id, photo)
                    FriendSaveResult.Saved(q.selectFriendById(id).executeAsOne().toDomain())
                }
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
                    val old = q.selectFriendById(id).executeAsOneOrNull() ?: error("Friend $id not found")
                    val errors = validate(id, draft)
                    if (errors != null) return@transactionWithResult errors
                    val name = draft.name.trim()
                    val key = PersonKey.of(name)
                    val hasPhoto =
                        when (photo) {
                            PhotoChange.Keep -> old.has_photo == 1L
                            PhotoChange.Remove -> false
                            is PhotoChange.Set -> true
                        }
                    q.updateFriend(
                        name,
                        key,
                        draft.avatarIndex?.toLong(),
                        if (hasPhoto) 1L else 0L,
                        draft.phone.cleaned(),
                        draft.email.cleaned(),
                        draft.note.cleaned(),
                        id,
                    )
                    when (photo) {
                        PhotoChange.Keep -> Unit
                        PhotoChange.Remove -> q.deletePhoto(id)
                        is PhotoChange.Set -> q.upsertPhoto(id, photo.jpeg)
                    }
                    if (old.name_key != key) rewriteNames(old.name_key, name, key)
                    FriendSaveResult.Saved(q.selectFriendById(id).executeAsOne().toDomain())
                }
            }
        }

    override suspend fun delete(id: String): Result<FriendDeleteResult> =
        withContext(dispatcher) {
            catchingResult {
                database.transactionWithResult {
                    val friend =
                        q.selectFriendById(id).executeAsOneOrNull()
                            ?: return@transactionWithResult FriendDeleteResult.Deleted
                    val count = countRecords(friend.name_key)
                    if (!FriendRules.canDelete(count)) return@transactionWithResult FriendDeleteResult.HasRecords(count)
                    q.deleteFriend(id)
                    FriendDeleteResult.Deleted
                }
            }
        }

    override suspend fun recordCount(id: String): Result<Int> =
        withContext(dispatcher) {
            catchingResult { q.selectFriendById(id).executeAsOneOrNull()?.let { countRecords(it.name_key) } ?: 0 }
        }

    override suspend fun photo(id: String): Result<ByteArray?> =
        withContext(dispatcher) { catchingResult { q.selectPhoto(id).executeAsOneOrNull() } }

    override suspend fun linkAll(): Result<Int> =
        withContext(dispatcher) {
            catchingResult {
                database.transactionWithResult {
                    val known =
                        q
                            .selectAllFriends()
                            .executeAsList()
                            .map { it.name_key }
                            .toMutableSet()
                    val seen = mutableListOf<Triple<Long, String, String>>()
                    database.debtQueries.selectAllDebts().executeAsList().forEach {
                        seen +=
                            Triple(it.recorded_at, PersonKey.of(it.person_name), it.person_name.trim())
                    }
                    database.sharedCostQueries.selectEverySharedCost().executeAsList().forEach { cost ->
                        parseParticipantsJson(cost.participants_json).drop(1).forEach {
                            seen +=
                                Triple(cost.recorded_at, PersonKey.of(it.name), it.name.trim())
                        }
                    }
                    // Oldest first so the most recent spelling of a person wins (R9).
                    val wanted = linkedMapOf<String, String>()
                    seen.sortedBy { it.first }.forEach { wanted[it.second] = it.third }
                    var created = 0
                    wanted.forEach { (key, name) ->
                        if (key.isNotEmpty() && key !in known) {
                            insert(newId(), FriendDraft(name = name.take(FriendRules.NAME_MAX)), hasPhoto = false)
                            known += key
                            created++
                        }
                    }
                    created
                }
            }
        }

    override suspend fun ensure(name: String): Result<Friend> =
        withContext(dispatcher) {
            catchingResult {
                database.transactionWithResult {
                    val key = PersonKey.of(name)
                    q.selectFriendByKey(key).executeAsOneOrNull()?.toDomain()
                        ?: run {
                            val id = newId()
                            insert(id, FriendDraft(name = name.trim().take(FriendRules.NAME_MAX)), hasPhoto = false)
                            q.selectFriendById(id).executeAsOne().toDomain()
                        }
                }
            }
        }

    private fun validate(
        id: String?,
        draft: FriendDraft,
    ): FriendSaveResult.Invalid? {
        val others = q.selectAllFriends().executeAsList().map { it.toDomain() }
        val errors = FriendRules.validate(id, draft.name, draft.phone, draft.email, draft.note, others)
        return if (errors.isEmpty()) null else FriendSaveResult.Invalid(errors)
    }

    private fun insert(
        id: String,
        draft: FriendDraft,
        hasPhoto: Boolean,
    ) {
        val name = draft.name.trim()
        q.insertFriend(
            id,
            name,
            PersonKey.of(name),
            draft.avatarIndex?.takeIf { it in 0 until FRIEND_AVATAR_COUNT }?.toLong(),
            if (hasPhoto) 1L else 0L,
            draft.phone.cleaned(),
            draft.email.cleaned(),
            draft.note.cleaned(),
        )
    }

    private fun countRecords(key: String): Int {
        val loans =
            database.debtQueries
                .selectAllDebts()
                .executeAsList()
                .count { PersonKey.of(it.person_name) == key }
        val splits =
            database.sharedCostQueries.selectEverySharedCost().executeAsList().count { cost ->
                parseParticipantsJson(cost.participants_json).any { PersonKey.of(it.name) == key }
            }
        val payments =
            database.settlementQueries
                .countSettlementsByKey(key)
                .executeAsOne()
                .toInt()
        val plans =
            database.planQueries
                .selectAllPlanPersonKeys()
                .executeAsList()
                .count { PersonKey.of(it.person_key) == key }
        return loans + splits + payments + plans
    }

    private fun rewriteNames(
        oldKey: String,
        newName: String,
        newKey: String,
    ) {
        database.debtQueries
            .selectAllDebts()
            .executeAsList()
            .filter {
                PersonKey.of(
                    it.person_name,
                ) == oldKey
            }.forEach {
                database.debtQueries.renameDebtPerson(newName, it.id)
            }
        database.settlementQueries.renameSettlementKey(newKey, oldKey)
        database.planQueries
            .selectAllPlanPersonKeys()
            .executeAsList()
            .map { it.person_key }
            .distinct()
            .filter { PersonKey.of(it) == oldKey }
            .forEach {
                database.planQueries.renamePlanPerson(newKey, it)
                database.planQueries.renameFundPerson(newKey, it)
            }
        database.sharedCostQueries.selectEverySharedCost().executeAsList().forEach { cost ->
            val people = parseParticipantsJson(cost.participants_json)
            if (people.any { PersonKey.of(it.name) == oldKey }) {
                val renamed = people.map { if (PersonKey.of(it.name) == oldKey) it.copy(name = newName) else it }
                database.sharedCostQueries.updateParticipantsJson(renamed.toParticipantsJson(), cost.id)
            }
        }
    }
}

private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }

private fun randomId(): String {
    val hex = "0123456789abcdef"
    return buildString { repeat(32) { append(hex[Random.nextInt(16)]) } }
}
