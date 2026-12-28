package com.arduia.expense.storage.repository

import com.arduia.expense.domain.ContentId
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.storage.db.Person
import com.arduia.expense.storage.db.PersonQueries
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlin.random.Random

internal const val ME_ID = "me"

/**
 * Who a typed name is (REQ-SYNC-3 R22). Everything that names a person keeps their ID, so a rename is one change.
 * Two rows may share a name when two phones added the same person; [joinSameNames] then makes them one.
 * Call inside a transaction.
 */
internal class People(
    private val database: ProExpenseDatabase,
    private val newId: () -> String = ::randomId,
) {
    private val q get() = database.personQueries

    fun me(): String {
        val row = q.selectPerson(ME_ID).executeAsOneOrNull()
        if (row == null || row.changed_at < 0) q.insertMe()
        return ME_ID
    }

    /** The last spelling used wins, except for a friend: theirs is only changed in People. */
    fun idOf(name: String): String {
        val spelling = name.trim()
        val key = PersonKey.of(spelling)
        val known = q.findByKey(key).executeAsOneOrNull()
        if (known == null) {
            val id = newId()
            q.upsertPerson(id, spelling, key)
            return id
        }
        if (known.is_friend == 0L && known.name != spelling) q.respell(spelling, known.id)
        return known.id
    }

    /** For stored keys, which have lost the spelling. */
    fun idOfKey(key: String): String = q.findByKey(PersonKey.of(key)).executeAsOneOrNull()?.id ?: idOf(key)

    fun idInPlan(key: String): String = if (key == ME_ID) me() else idOfKey(key)

    fun joinSameNames() {
        q
            .selectLivePeople()
            .executeAsList()
            .filter { it.id != ME_ID && it.name_key.isNotEmpty() }
            .groupBy { it.name_key }
            .values
            .filter { it.size > 1 }
            .forEach(::join)
    }

    // Always toward the smallest ID: two phones that join at the same time then never point at each other.
    private fun join(same: List<Person>) {
        val target = same.minBy { it.id }
        val others = same.filter { it.id != target.id }
        val friends = same.filter { it.is_friend == 1L }
        if (friends.isNotEmpty()) {
            val hasAllDetails = target.is_friend == 1L && others.none { it.merged_into != target.id }
            if (!hasAllDetails) {
                val best = if (target.is_friend == 1L) target else friends.minBy { it.id }
                q.upsertFriend(
                    id = target.id,
                    name = best.name,
                    name_key = target.name_key,
                    avatar_index = friends.firstFilled(best) { it.avatar_index },
                    phone = friends.firstFilled(best) { it.phone },
                    email = friends.firstFilled(best) { it.email },
                    note = friends.firstFilled(best) { it.note },
                )
            }
            movePhoto(friends.map { it.id }, target.id)
        }
        others.filter { it.merged_into != target.id }.forEach { q.setMergedInto(target.id, it.id) }
    }

    private fun movePhoto(
        from: List<String>,
        to: String,
    ) {
        // Also when it was removed: it must not come back from the other one.
        if (q.hadPhoto(to).executeAsOne()) return
        val photo = from.firstNotNullOfOrNull { q.photoOf(it) } ?: return
        q.upsertPhoto(to, photo)
    }
}

internal fun PersonQueries.photoOf(id: String): ByteArray? = selectPhoto(id).executeAsOneOrNull()?.jpeg

private fun <T : Any> List<Person>.firstFilled(
    best: Person,
    value: (Person) -> T?,
): T? = value(best) ?: firstNotNullOfOrNull(value)

internal fun randomId(): String {
    val hex = "0123456789abcdef"
    return buildString { repeat(ID_LENGTH) { append(hex[Random.nextInt(hex.length)]) } }
}

internal const val ID_LENGTH = ContentId.LENGTH
