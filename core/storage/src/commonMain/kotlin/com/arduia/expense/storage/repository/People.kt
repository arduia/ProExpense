package com.arduia.expense.storage.repository

import com.arduia.expense.domain.ContentId
import com.arduia.expense.domain.Participant
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.UnnamedPerson
import com.arduia.expense.storage.db.Friend_account_row
import com.arduia.expense.storage.db.Person
import com.arduia.expense.storage.db.PersonQueries
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlin.random.Random

internal const val ME_ID = "me"

/**
 * Who a typed name is (REQ-SYNC-3 R22). Everything that names a person keeps their ID, so a rename is one change.
 * Friends and people in loans, payments and plans are known by name; somebody who is only on a split is not.
 * Two rows may share a name when two phones added the same person; [joinSameNames] then makes them one.
 * Call inside a transaction.
 */
internal class People(
    private val database: ProExpenseDatabase,
    private val newId: () -> String = ::randomId,
) {
    private val q get() = database.personQueries
    private val accounts get() = database.friendAccountQueries

    fun me(): String {
        val row = q.selectPerson(ME_ID).executeAsOneOrNull()
        if (row == null || row.changed_at < 0) q.insertMe()
        return ME_ID
    }

    /**
     * Who a participant is (REQ-SHC-3 R5, R7): the friend, or somebody on this split only. [current] is who the
     * share belongs to now.
     */
    fun inSplit(
        participant: Participant,
        current: String?,
    ): String {
        val name = participant.name.trim()
        if (participant.isFriend) return idOf(name, participant.personKey).also { if (!isFriend(it)) q.markFriend(it) }
        val own = participant.personId?.takeIf(::isNobodyElse)
        val isLookedUp = own == null && !UnnamedPerson.matches(name)
        val friend = if (isLookedUp) q.findByKey(PersonKey.of(name)).executeAsOneOrNull() else null
        return if (friend != null) {
            friend.id.also { if (!isFriend(it)) q.markFriend(it) }
        } else {
            val id = own ?: current?.takeIf(::isNobodyElse) ?: newId()
            q.upsertPerson(id, name, PersonKey.of(name))
            id
        }
    }

    private fun isFriend(id: String): Boolean {
        val row = q.selectPerson(id).executeAsOneOrNull() ?: return false
        return row.is_friend == 1L || row.merged_into != null
    }

    private fun isNobodyElse(id: String) = id != ME_ID && !isFriend(id)

    /** The last spelling used wins, except for a friend: theirs is only changed in People. */
    fun idOf(
        name: String,
        key: String = PersonKey.of(name),
    ): String {
        val spelling = name.trim()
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
        keepAccountsApart()
        q
            .selectLinkedPeople()
            .executeAsList()
            .filter { it.id != ME_ID && it.name_key.isNotEmpty() }
            .groupBy { it.name_key }
            .values
            .filter { it.size > 1 }
            .forEach(::join)
    }

    /**
     * One account is one friend, and two accounts are never the same one, also when two phones connected them while
     * they could not see each other. Every phone comes to the same answer: the first connection counts.
     */
    private fun keepAccountsApart() {
        val first = compareBy<Friend_account_row>({ it.connected_at }, { it.id })
        val links = accounts.selectAll().executeAsList().sortedWith(first)
        val kept = links.distinctBy { it.account_id }
        (links - kept.toSet()).forEach { accounts.deleteLink(it.id) }
        kept.groupBy { it.person_key }.values.forEach { same ->
            same.drop(1).forEach { q.setKey(PersonKey.ofAccount(it.person_name, it.account_id), it.id) }
        }
    }

    private fun moveAccount(
        from: List<String>,
        to: String,
    ) {
        if (accounts.selectByPerson(to).executeAsOneOrNull() != null) return
        val link = from.firstNotNullOfOrNull { accounts.selectByPerson(it).executeAsOneOrNull() } ?: return
        accounts.deleteLink(link.id)
        accounts.upsertLink(
            id = to,
            account_id = link.account_id,
            card = link.card,
            card_address = link.card_address,
            state = link.state,
            is_confirmed = link.is_confirmed,
            knows_address = link.knows_address,
            connected_at = link.connected_at,
            connected_by = link.connected_by,
        )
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
            moveAccount(others.map { it.id }, target.id)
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
