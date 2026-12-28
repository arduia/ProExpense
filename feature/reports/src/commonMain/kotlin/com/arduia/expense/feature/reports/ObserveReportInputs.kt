package com.arduia.expense.feature.reports

import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.CurrencySettingsRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.data.SharedCostRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private const val FALLBACK_CURRENCY = "USD"

data class ReportRepositories(
    val records: FinanceRecordRepository,
    val loans: LoanRepository,
    val sharedCosts: SharedCostRepository,
    val settlements: SettlementRepository,
    val aliases: PersonAliasRepository,
    val plans: PlanRepository,
    val repeatRules: RepeatRuleRepository,
    val budget: BudgetRepository,
    val currency: CurrencySettingsRepository,
)

/** Everything a report is made of, again after every change to it (REQ-REP-2 R23). */
class ObserveReportInputs(
    private val repositories: ReportRepositories,
    private val clock: Clock = Clock.System,
    private val zone: TimeZone = TimeZone.currentSystemDefault(),
) {
    private val settingsRead = MutableStateFlow(0)

    /** The date may be another one when the page comes back to the front. */
    fun refresh() {
        settingsRead.value += 1
    }

    operator fun invoke(): Flow<Result<ReportInputs>> =
        flow<Result<ReportInputs>> {
            emitAll(sources().map { Result.Success(ReportInputs(it, today(), zone)) })
        }.catch { emit(Result.Error("Report sources could not be read", it)) }

    private fun today() = clock.now().toLocalDateTime(zone).date

    private fun sources(): Flow<ReportSources> {
        val people =
            combine(
                repositories.loans.observeAll(),
                repositories.sharedCosts.observeAllIncludingArchived(),
                repositories.settlements.observeAll(),
                repositories.aliases.observeAll(),
                ::ReportPeopleSources,
            )
        val plans = combine(repositories.plans.observeAll(), repositories.plans.observeAllRates(), ::Pair)
        return combine(
            repositories.records.observeAll(),
            people,
            plans,
            repositories.repeatRules.observeActive(),
            combine(
                settingsRead,
                repositories.budget.observeMonthlyBudget(),
                repositories.currency.observeHomeCurrency(),
                ::Triple,
            ),
        ) { records, persons, (planList, rates), rules, _ ->
            ReportSources(
                records = records,
                people = persons,
                plans = planList,
                rates = rates,
                repeatRules = rules,
                budget = repositories.budget.getMonthlyBudget().orThrow(),
                homeCurrency =
                    repositories.currency
                        .getHomeCurrency()
                        .orThrow()
                        ?.code ?: FALLBACK_CURRENCY,
            )
        }
    }

    private fun <T> Result<T>.orThrow(): T =
        when (this) {
            is Result.Success -> data
            is Result.Error -> throw ReportReadException(message, cause)
        }
}

private class ReportReadException(
    message: String,
    cause: Throwable?,
) : Exception(message, cause)
