package com.arduia.expense.storage.repository

import com.arduia.expense.data.BackupEntries
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.db.Received_cost
import com.arduia.expense.storage.db.SelectAllMembers
import com.arduia.expense.storage.db.Shared_cost

/** What is shared and what was received, as rows of a backup; people are named by their key (REQ-PRD-6 C29). */
internal object SharingCsv {
    private val SHARED =
        listOf("id", "kind", "state", "file_address", "file_key", "box_address", "box_key", "number", "read_until")
    private val MEMBERS = listOf("id", "shared_cost_id", "person_key", "line", "joined_at", "paid_at", "paid_cents")
    private val RECEIVED = listOf("id", "person_key", "title", "my_line", "content", "number", "seen_at")
    private val KEYS = listOf("id", "file_address", "file_key", "box_address", "box_key")

    fun files(database: ProExpenseDatabase): Map<String, String> {
        val shared = database.sharedWithFriendsQueries.selectAllShared().executeAsList()
        val members = database.sharedWithFriendsQueries.selectAllMembers().executeAsList()
        val received = database.receivedCostQueries.selectAll().executeAsList()
        val personKeys = received.mapNotNull { it.person_id }.distinct().associateWith { keyOf(database, it) }
        val live = received.filter { it.file_address != null }
        return buildMap {
            if (shared.isNotEmpty()) put(BackupEntries.SHARING, csv(SHARED, shared.map(::row)))
            if (members.isNotEmpty()) put(BackupEntries.SHARING_PEOPLE, csv(MEMBERS, members.map(::row)))
            if (received.isNotEmpty()) {
                put(BackupEntries.RECEIVED_COSTS, csv(RECEIVED, received.map { row(it, personKeys[it.person_id]) }))
            }
            if (live.isNotEmpty()) put(BackupEntries.RECEIVED_KEYS, csv(KEYS, live.map(::keys)))
        }
    }

    fun read(files: Map<String, String>) =
        SavedSharing(
            shared = rows(files[BackupEntries.SHARING], SHARED),
            members = rows(files[BackupEntries.SHARING_PEOPLE], MEMBERS),
            received = rows(files[BackupEntries.RECEIVED_COSTS], RECEIVED),
            keys = rows(files[BackupEntries.RECEIVED_KEYS], KEYS).associateBy { it.id },
        )

    private fun keyOf(
        database: ProExpenseDatabase,
        personId: String,
    ): String? =
        database.personQueries
            .selectPerson(personId)
            .executeAsOneOrNull()
            ?.name_key

    private fun row(it: Shared_cost): List<Any?> =
        listOf(
            it.id,
            it.kind,
            it.state,
            it.file_address,
            it.file_key,
            it.box_address,
            it.box_key,
            it.number,
            it.read_until,
        )

    private fun row(it: SelectAllMembers): List<Any?> =
        listOf(it.id, it.shared_cost_id, it.person_key, it.line, it.joined_at, it.paid_at, it.paid_cents)

    private fun row(
        it: Received_cost,
        personKey: String?,
    ): List<Any?> = listOf(it.id, personKey, it.title, it.my_line, it.content, it.number, it.seen_at)

    private fun keys(it: Received_cost): List<Any?> =
        listOf(it.id, it.file_address, it.file_key, it.box_address, it.box_key)

    private fun csv(
        columns: List<String>,
        rows: List<List<Any?>>,
    ): String {
        val lines = rows.map { row -> row.joinToString(",") { "\"${escapeCsvQuotes(it?.toString().orEmpty())}\"" } }
        return (listOf(columns.joinToString(",")) + lines).joinToString("\n")
    }

    private fun rows(
        content: String?,
        columns: List<String>,
    ): List<SavedRow> =
        splitCsvRecords(content.orEmpty())
            .drop(1)
            .filter { it.isNotBlank() }
            .map(::parseCsvLine)
            .filter { it.size >= columns.size && it[0].isNotEmpty() }
            .map { SavedRow(columns.zip(it).toMap()) }
}

internal class SavedRow(
    private val fields: Map<String, String>,
) {
    val id: String get() = fields.getValue("id")

    fun text(column: String): String? = fields[column]?.ifEmpty { null }

    fun number(column: String): Long? = text(column)?.toLongOrNull()

    fun withKey(newKey: (String) -> String): SavedRow {
        val key = text("person_key") ?: return this
        return SavedRow(fields + ("person_key" to newKey(key)))
    }
}

internal class SavedSharing(
    val shared: List<SavedRow>,
    val members: List<SavedRow>,
    val received: List<SavedRow>,
    val keys: Map<String, SavedRow>,
) {
    fun withKeys(newKey: (String) -> String) =
        SavedSharing(shared, members.map { it.withKey(newKey) }, received.map { it.withKey(newKey) }, keys)

    fun receivedWithout(here: Set<String>) = SavedSharing(shared, members, received.filter { it.id !in here }, keys)
}

/** What is shared from this phone stays. Without its keys a received cost is the copy it was last seen as. */
internal fun ProExpenseDatabase.writeSharing(sharing: SavedSharing) {
    val queries = sharedWithFriendsQueries
    val costs = sharing.shared.filter { it.isKnownIn(this) && queries.selectShared(it.id).executeAsOneOrNull() == null }
    costs.forEach { row ->
        queries.upsertShared(
            id = row.id,
            kind = row.number("kind") ?: 0,
            state = row.number("state") ?: 0,
            file_address = row.text("file_address"),
            file_key = row.text("file_key"),
            box_address = row.text("box_address"),
            box_key = row.text("box_key"),
            number = row.number("number") ?: 0,
            read_until = row.number("read_until") ?: 0,
        )
    }
    val ids = costs.mapTo(mutableSetOf()) { it.id }
    sharing.members.filter { it.text("shared_cost_id") in ids }.forEach { writeMember(it) }
    sharing.received.forEach { writeReceived(it, sharing.keys[it.id]) }
}

private fun SavedRow.isKnownIn(database: ProExpenseDatabase): Boolean =
    when (number("kind")) {
        SharedKinds.SPLIT ->
            database.splitQueries
                .selectSplitById(id)
                .executeAsList()
                .isNotEmpty()
        SharedKinds.PLAN -> database.planQueries.selectPlanById(id).executeAsOneOrNull() != null
        else -> true
    }

private fun ProExpenseDatabase.personOf(row: SavedRow): String? =
    row.text("person_key")?.let { personQueries.findByKey(it).executeAsOneOrNull()?.id }

private fun ProExpenseDatabase.writeMember(row: SavedRow) {
    val person = personOf(row) ?: return
    sharedWithFriendsQueries.upsertMember(
        id = row.id,
        shared_cost_id = checkNotNull(row.text("shared_cost_id")),
        person_id = person,
        line = row.text("line").orEmpty(),
        joined_at = row.number("joined_at"),
        paid_at = row.number("paid_at"),
        paid_cents = row.number("paid_cents"),
    )
}

private fun ProExpenseDatabase.writeReceived(
    row: SavedRow,
    keys: SavedRow?,
) = receivedCostQueries.upsertReceived(
    id = row.id,
    person_id = personOf(row),
    title = row.text("title").orEmpty(),
    file_address = keys?.text("file_address"),
    file_key = keys?.text("file_key"),
    box_address = keys?.text("box_address"),
    box_key = keys?.text("box_key"),
    my_line = row.number("my_line") ?: 0,
    content = row.text("content").orEmpty(),
    number = row.number("number") ?: 0,
    seen_at = row.number("seen_at"),
    waiting_message = null,
)

/** What a row of `shared_cost` is about. */
internal object SharedKinds {
    const val SPLIT = 0L
    const val PLAN = 1L
    const val FRIENDS = 2L
}
