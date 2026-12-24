package com.arduia.expense.feature.plan

import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType

sealed interface PlanSaveResult {
    data class Saved(
        val id: PlanId,
    ) : PlanSaveResult

    data class Invalid(
        val error: PlanInputError,
    ) : PlanSaveResult

    /** Plan is closed (PC7) or missing. */
    data object NotEditable : PlanSaveResult

    data class Failed(
        val message: String,
    ) : PlanSaveResult
}

private fun List<Plan>.archivedNames(): List<String> = filter { it.archived }.map { it.name }

class PlanUseCases(
    private val repository: PlanRepository,
    private val newId: () -> String,
) {
    suspend fun create(
        type: PlanType,
        name: String,
        currency: CurrencyCode,
        limitCents: Long?,
        startDate: String?,
        endDate: String?,
        description: String? = null,
    ): PlanSaveResult {
        val others = (repository.getAll() as? Result.Success)?.data.orEmpty()
        val limitRequired = type == PlanType.EVENT
        validatePlanInput(
            name,
            others.map { it.name },
            limitCents,
            limitRequired,
            startDate,
            endDate,
            others.archivedNames(),
        )?.let { return PlanSaveResult.Invalid(it) }
        val plan =
            Plan(
                PlanId(newId()),
                name.trim(),
                type,
                currency,
                limitCents,
                startDate,
                endDate,
                tripCurrency =
                    currency.takeIf {
                        type ==
                            PlanType.TRIP
                    },
                description = Plan.normaliseDescription(description),
            )
        return save(plan)
    }

    /**
     * PC9 — name, dates, limit and description change while Active; currency only while nothing is linked.
     * A null [description] leaves it as it is; a blank one clears it.
     */
    suspend fun edit(
        id: PlanId,
        name: String,
        limitCents: Long?,
        startDate: String?,
        endDate: String?,
        currency: CurrencyCode? = null,
        hasLinkedExpenses: Boolean = true,
        description: String? = null,
    ): PlanSaveResult {
        val current = (repository.getById(id) as? Result.Success)?.data ?: return PlanSaveResult.NotEditable
        if (current.isReadOnly) return PlanSaveResult.NotEditable
        val others =
            (repository.getAll() as? Result.Success)
                ?.data
                .orEmpty()
                .filter { it.id != id }
        validatePlanInput(
            name,
            others.map { it.name },
            limitCents,
            current.type == PlanType.EVENT,
            startDate,
            endDate,
            others.archivedNames(),
        )?.let { return PlanSaveResult.Invalid(it) }
        val newCurrency = if (currency != null && !hasLinkedExpenses) currency else current.currency
        return save(
            current.copy(
                name = name.trim(),
                limitCents = limitCents,
                startDate = startDate,
                endDate = endDate,
                currency = newCurrency,
                description =
                    if (description == null) current.description else Plan.normaliseDescription(description),
            ),
        )
    }

    suspend fun close(id: PlanId) = mutate(id) { it.copy(status = PlanStatus.CLOSED) }

    suspend fun reopen(id: PlanId) = mutate(id) { it.copy(status = PlanStatus.ACTIVE) }

    suspend fun archive(id: PlanId) = mutate(id) { it.copy(archived = true) }

    suspend fun unarchive(id: PlanId) = mutate(id) { it.copy(archived = false) }

    suspend fun delete(id: PlanId): Result<Unit> = repository.delete(id)

    private suspend fun mutate(
        id: PlanId,
        change: (Plan) -> Plan,
    ): PlanSaveResult {
        val current = (repository.getById(id) as? Result.Success)?.data ?: return PlanSaveResult.NotEditable
        return save(change(current))
    }

    private suspend fun save(plan: Plan): PlanSaveResult =
        when (val r = repository.upsert(plan)) {
            is Result.Success -> PlanSaveResult.Saved(plan.id)
            is Result.Error -> PlanSaveResult.Failed(r.message)
        }
}
