package com.arduia.expense.storage.repository

import com.arduia.expense.storage.db.Friend_account_row
import com.arduia.expense.storage.db.ProExpenseDatabase

/** A connection in a backup; the person is named by their key, as in every other file. */
internal data class FriendAccountRow(
    val personKey: String,
    val accountId: String,
    val card: String?,
    val cardAddress: String?,
    val state: Long,
    val isConfirmed: Boolean,
    val knowsAddress: Boolean,
    val connectedAt: Long,
    val connectedBy: Long,
)

internal object FriendAccountCsv {
    private const val HEADER =
        "person_key,account_id,card,card_address,state,is_confirmed,knows_address,connected_at,connected_by"
    private const val COLUMNS = 9

    fun toCsv(rows: List<Friend_account_row>): String =
        (
            listOf(HEADER) +
                rows.map { row ->
                    listOf(
                        row.person_key,
                        row.account_id,
                        row.card.orEmpty(),
                        row.card_address.orEmpty(),
                        row.state,
                        row.is_confirmed == 1L,
                        row.knows_address == 1L,
                        row.connected_at,
                        row.connected_by,
                    ).joinToString(",") { "\"${escapeCsvQuotes(it.toString())}\"" }
                }
        ).joinToString("\n")

    @Suppress("MagicNumber")
    fun parse(content: String): List<FriendAccountRow> =
        splitCsvRecords(content).drop(1).filter { it.isNotBlank() }.mapNotNull { line ->
            val f = parseCsvLine(line)
            val numbers = listOf(4, 7, 8).map { f.getOrNull(it)?.toLongOrNull() }
            if (f.size < COLUMNS || f[0].isEmpty() || f[1].isEmpty() || null in numbers) return@mapNotNull null
            FriendAccountRow(
                personKey = f[0],
                accountId = f[1],
                card = f[2].ifEmpty { null },
                cardAddress = f[3].ifEmpty { null },
                state = checkNotNull(numbers[0]),
                isConfirmed = f[5].toBoolean(),
                knowsAddress = f[6].toBoolean(),
                connectedAt = checkNotNull(numbers[1]),
                connectedBy = checkNotNull(numbers[2]),
            )
        }
}

/** What is connected on this phone stays; the person is already written. */
internal fun ProExpenseDatabase.writeFriendAccount(row: FriendAccountRow) {
    val links = friendAccountQueries
    val person = personQueries.findByKey(row.personKey).executeAsOneOrNull()?.id ?: return
    val isKnown =
        links.selectByPerson(person).executeAsOneOrNull() != null ||
            links.selectByAccount(row.accountId).executeAsOneOrNull() != null
    if (isKnown) return
    links.upsertLink(
        id = person,
        account_id = row.accountId,
        card = row.card,
        card_address = row.cardAddress,
        state = row.state,
        is_confirmed = if (row.isConfirmed) 1L else 0L,
        knows_address = if (row.knowsAddress) 1L else 0L,
        connected_at = row.connectedAt,
        connected_by = row.connectedBy,
    )
}
