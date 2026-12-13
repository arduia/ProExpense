package com.arduia.expense.data

import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.Settlement
import kotlinx.coroutines.flow.Flow

/** Payments between the user and one person, kept apart from any single split or loan (R13). */
interface SettlementRepository {
    suspend fun record(settlement: Settlement): Result<Unit>

    suspend fun getAll(): Result<List<Settlement>>

    fun observeAll(): Flow<List<Settlement>>
}

/** Remembered "same person?" answers (R19). */
interface PersonAliasRepository {
    suspend fun answer(alias: PersonAlias): Result<Unit>

    suspend fun getAll(): Result<List<PersonAlias>>

    fun observeAll(): Flow<List<PersonAlias>>
}
