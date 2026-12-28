package com.arduia.expense.storage.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.Settlement
import com.arduia.expense.domain.SettlementDirection
import com.arduia.expense.storage.catchingResult
import com.arduia.expense.storage.db.Person
import com.arduia.expense.storage.db.Person_distinct
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.db.SelectAllSettlements
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val THEY_PAID_ME_CODE = 1L
private const val I_PAID_THEM_CODE = 2L

internal fun SettlementDirection.toCode(): Long {
    val theyPaid = this == SettlementDirection.THEY_PAID_ME
    return if (theyPaid) THEY_PAID_ME_CODE else I_PAID_THEM_CODE
}

internal fun settlementDirectionOf(code: Long): SettlementDirection =
    if (code == I_PAID_THEM_CODE) SettlementDirection.I_PAID_THEM else SettlementDirection.THEY_PAID_ME

private fun SelectAllSettlements.toDomain() =
    Settlement(
        id = id,
        personKey = person_key,
        money = Money(Amount(amount_cents), CurrencyCode(currency_code)),
        direction = settlementDirectionOf(direction),
        recordedAtEpochMillis = recorded_at,
        note = note,
    )

class SqlDelightSettlementRepository(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : SettlementRepository {
    private val queries get() = database.settlementQueries

    override suspend fun record(settlement: Settlement): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.transaction {
                    queries.insertSettlement(
                        id = settlement.id,
                        person_id = People(database).idOfKey(settlement.personKey),
                        amount_cents = settlement.money.amount.valueInCents,
                        currency_code = settlement.money.currency.code,
                        direction = settlement.direction.toCode(),
                        recorded_at = settlement.recordedAtEpochMillis,
                        note = settlement.note,
                    )
                }
                Unit
            }
        }

    override suspend fun getAll(): Result<List<Settlement>> =
        withContext(dispatcher) {
            catchingResult { queries.selectAllSettlements().executeAsList().map { it.toDomain() } }
        }

    override fun observeAll(): Flow<List<Settlement>> =
        queries
            .selectAllSettlements()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.mapNotNull { runCatching { it.toDomain() }.getOrNull() } }
}

/**
 * The answers to "same person?", kept on the people themselves: the same person points at the other one
 * ([Person.merged_into]), a different one has a row in `person_distinct`.
 */
class SqlDelightPersonAliasRepository(
    private val database: ProExpenseDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : PersonAliasRepository {
    private val queries get() = database.personQueries

    override suspend fun answer(alias: PersonAlias): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                database.transaction {
                    val people = People(database)
                    val a = people.idOfKey(alias.keyA)
                    val b = people.idOfKey(alias.keyB)
                    val rows = queries.selectLivePeople().executeAsList().associateBy { it.id }
                    val answerId = RowIds.distinct(a, b)
                    if (alias.isSamePerson) {
                        queries.deleteDistinct(answerId)
                        val roots = setOf(rows.rootOf(a), rows.rootOf(b))
                        if (roots.size == 2) queries.setMergedInto(roots.min(), roots.max())
                    } else {
                        if (rows.rootOf(a) == rows.rootOf(b)) {
                            queries.setMergedInto(null, if (rows[a]?.merged_into != null) a else b)
                        }
                        queries.upsertDistinct(answerId, minOf(a, b), maxOf(a, b))
                    }
                }
            }
        }

    override suspend fun getAll(): Result<List<PersonAlias>> =
        withContext(dispatcher) {
            catchingResult {
                answers(queries.selectLivePeople().executeAsList(), queries.selectDistinct().executeAsList())
            }
        }

    override fun observeAll(): Flow<List<PersonAlias>> =
        combine(
            queries.selectLivePeople().asFlow().mapToList(dispatcher),
            queries.selectDistinct().asFlow().mapToList(dispatcher),
            ::answers,
        ).distinctUntilChanged()

    private fun answers(
        people: List<Person>,
        distinct: List<Person_distinct>,
    ): List<PersonAlias> {
        val rows = people.associateBy { it.id }
        val same = people.mapNotNull { alias(it, rows[it.merged_into], isSame = true) }
        val different = distinct.mapNotNull { alias(rows[it.person_a], rows[it.person_b], isSame = false) }
        return (same + different).distinct().sortedWith(compareBy({ it.keyA }, { it.keyB }))
    }

    private fun alias(
        a: Person?,
        b: Person?,
        isSame: Boolean,
    ): PersonAlias? {
        if (a == null || b == null || a.name_key == b.name_key) return null
        return PersonAlias(minOf(a.name_key, b.name_key), maxOf(a.name_key, b.name_key), isSame)
    }

    private fun Map<String, Person>.rootOf(id: String): String {
        var root = id
        val passed = mutableSetOf<String>()
        while (passed.add(root)) root = this[root]?.merged_into?.takeIf { it in this } ?: return root
        return root
    }
}
