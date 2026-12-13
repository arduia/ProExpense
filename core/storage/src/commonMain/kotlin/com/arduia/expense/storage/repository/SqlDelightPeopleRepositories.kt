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
import com.arduia.expense.storage.db.PersonAliasQueries
import com.arduia.expense.storage.db.SettlementQueries
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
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

private fun com.arduia.expense.storage.db.Settlement.toDomain() =
    Settlement(
        id = id,
        personKey = person_key,
        money = Money(Amount(amount_cents), CurrencyCode(currency_code)),
        direction = settlementDirectionOf(direction),
        recordedAtEpochMillis = recorded_at,
        note = note,
    )

class SqlDelightSettlementRepository(
    private val queries: SettlementQueries,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : SettlementRepository {
    override suspend fun record(settlement: Settlement): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                queries.insertSettlement(
                    id = settlement.id,
                    person_key = settlement.personKey,
                    amount_cents = settlement.money.amount.valueInCents,
                    currency_code = settlement.money.currency.code,
                    direction = settlement.direction.toCode(),
                    recorded_at = settlement.recordedAtEpochMillis,
                    note = settlement.note,
                )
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

private fun com.arduia.expense.storage.db.Person_alias.toDomain() = PersonAlias(key_a, key_b, is_same_person == 1L)

class SqlDelightPersonAliasRepository(
    private val queries: PersonAliasQueries,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : PersonAliasRepository {
    override suspend fun answer(alias: PersonAlias): Result<Unit> =
        withContext(dispatcher) {
            catchingResult {
                val (a, b) = if (alias.keyA <= alias.keyB) alias.keyA to alias.keyB else alias.keyB to alias.keyA
                queries.upsertAlias(a, b, if (alias.isSamePerson) 1L else 0L)
                Unit
            }
        }

    override suspend fun getAll(): Result<List<PersonAlias>> =
        withContext(dispatcher) { catchingResult { queries.selectAllAliases().executeAsList().map { it.toDomain() } } }

    override fun observeAll(): Flow<List<PersonAlias>> =
        queries
            .selectAllAliases()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.map { it.toDomain() } }
}
