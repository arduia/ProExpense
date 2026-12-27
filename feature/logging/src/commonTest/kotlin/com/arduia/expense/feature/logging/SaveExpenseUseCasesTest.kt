package com.arduia.expense.feature.logging

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.RecordChangeSignal
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.RecordPageFilter
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.TaxPercent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

private fun sampleRecord(
    id: String = "r1",
    note: String? = null,
    link: RecordLink = RecordLink.None,
) = FinanceRecord(
    id = RecordId(id),
    money = Money(Amount(1000), CurrencyCode("USD")),
    homeCurrencyMoney = Money(Amount(1000), CurrencyCode("USD")),
    categoryId = CategoryId("food"),
    type = RecordType.EXPENSE,
    note = note,
    recordedAtEpochMillis = 1_000L,
    link = link,
)

private fun sampleInput(
    rawAmount: String = "10.00",
    linkTagId: String? = null,
    linkTagKind: TagOptionKind? = null,
) = SaveExpenseInput(
    rawAmount = rawAmount,
    currencyCode = "USD",
    categoryId = "food",
    note = "",
    recordedAtEpochMillis = 2_000L,
    linkTagId = linkTagId,
    linkTagKind = linkTagKind,
)

class LogExpenseUseCaseTest {
    internal class FakeLoggingRepository(
        var createResult: Result<FinanceRecord>? = null,
    ) : LoggingRepository {
        var lastInput: LogRecordInput? = null

        override suspend fun createRecord(input: LogRecordInput): Result<FinanceRecord> {
            lastInput = input
            return createResult ?: Result.Success(
                FinanceRecord(
                    id = RecordId("new"),
                    money = input.money,
                    homeCurrencyMoney = input.homeCurrencyMoney,
                    categoryId = input.categoryId,
                    type = input.type,
                    note = input.note,
                    recordedAtEpochMillis = input.recordedAtEpochMillis,
                    link = input.link,
                ),
            )
        }

        override suspend fun updateRecord(record: FinanceRecord): Result<Unit> = Result.Success(Unit)

        override suspend fun deleteRecord(id: RecordId): Result<Unit> = Result.Success(Unit)
    }

    // REQ-LOG-2 C4, C11: the percent is worked out from the amount that is saved.
    @Test
    fun invoke_savesTheTaxOfTheAmountSaved() =
        runTest {
            val repo = FakeLoggingRepository()

            LogExpenseUseCase(repo)(
                sampleInput(rawAmount = "108").copy(tax = IncludedTax(Amount(400), TaxPercent(800))),
            )

            assertEquals(IncludedTax(Amount(800), TaxPercent(800)), repo.lastInput?.tax)
        }

    // C10
    @Test
    fun invoke_refusesAnExactTaxAboveTheAmount() =
        runTest {
            val repo = FakeLoggingRepository()

            val outcome = LogExpenseUseCase(repo)(sampleInput(rawAmount = "3").copy(tax = IncludedTax(Amount(375))))

            assertEquals(SaveExpenseOutcome.InvalidTax, outcome)
            assertNull(repo.lastInput)
        }

    // C21 (R15), C8
    @Test
    fun invoke_savesNoTax_onIncomeOrWhenItRoundsToZero() =
        runTest {
            val repo = FakeLoggingRepository()
            val tax = IncludedTax(Amount(400), TaxPercent(800))

            LogExpenseUseCase(repo)(sampleInput().copy(type = RecordType.INCOME, tax = tax))
            assertNull(repo.lastInput?.tax)
            LogExpenseUseCase(repo)(sampleInput(rawAmount = "0.05").copy(tax = tax))
            assertNull(repo.lastInput?.tax)
        }

    @Test
    fun invoke_savesValidAmountAsExpense() =
        runTest {
            val repo = FakeLoggingRepository()
            val useCase = LogExpenseUseCase(repo)

            val outcome = useCase(sampleInput(rawAmount = "12.50"))

            assertIs<SaveExpenseOutcome.Saved>(outcome)
            assertEquals(
                1250L,
                repo.lastInput
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
        }

    @Test
    fun invoke_returnsInvalidAmountForUnparsableInput() =
        runTest {
            val repo = FakeLoggingRepository()
            val useCase = LogExpenseUseCase(repo)

            val outcome = useCase(sampleInput(rawAmount = "not-a-number"))

            assertEquals(SaveExpenseOutcome.InvalidAmount, outcome)
        }

    @Test
    fun invoke_mapsRepositoryErrorToFailedOutcome() =
        runTest {
            val repo = FakeLoggingRepository(createResult = Result.Error("disk full"))
            val useCase = LogExpenseUseCase(repo)

            val outcome = useCase(sampleInput())

            assertEquals(SaveExpenseOutcome.Failed("disk full"), outcome)
        }

    @Test
    fun invoke_linksToEventWhenTagKindIsEvent() =
        runTest {
            val repo = FakeLoggingRepository()
            val useCase = LogExpenseUseCase(repo)

            useCase(sampleInput(linkTagId = "ev1", linkTagKind = TagOptionKind.EVENT))

            assertEquals(RecordLink.ToPlan(PlanId("ev1")), repo.lastInput?.link)
        }

    // REQ-PLN-1 E12: the switch off saves an event-only expense.
    @Test
    fun invoke_eventExpenseLeftOutOfTheListIsSavedEventOnly() =
        runTest {
            val repo = FakeLoggingRepository()
            val useCase = LogExpenseUseCase(repo)

            useCase(sampleInput(linkTagId = "ev1", linkTagKind = TagOptionKind.EVENT).copy(includeInExpenseList = false))

            assertEquals(RecordLink.ToPlan(PlanId("ev1"), personal = false), repo.lastInput?.link)
        }

    @Test
    fun invoke_sameCurrencyLeavesHomeCurrencyMoneyUnconverted() =
        runTest {
            val repo = FakeLoggingRepository()
            val useCase = LogExpenseUseCase(repo)

            useCase(sampleInput(rawAmount = "10.00"))

            assertEquals(
                1000L,
                repo.lastInput
                    ?.homeCurrencyMoney
                    ?.amount
                    ?.valueInCents,
            )
            assertEquals(CurrencyCode("USD"), repo.lastInput?.homeCurrencyMoney?.currency)
        }

    @Test
    fun invoke_foreignCurrencyConvertsHomeCurrencyMoneyUsingManualRate() =
        runTest {
            val repo = FakeLoggingRepository()
            val useCase = LogExpenseUseCase(repo)
            val input =
                sampleInput(rawAmount = "10.00").copy(
                    currencyCode = "EUR",
                    homeCurrencyCode = "USD",
                    exchangeRateRaw = "1.08",
                )

            val outcome = useCase(input)

            assertIs<SaveExpenseOutcome.Saved>(outcome)
            assertEquals(
                1000L,
                repo.lastInput
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
            assertEquals(CurrencyCode("EUR"), repo.lastInput?.money?.currency)
            assertEquals(
                1080L,
                repo.lastInput
                    ?.homeCurrencyMoney
                    ?.amount
                    ?.valueInCents,
            )
            assertEquals(CurrencyCode("USD"), repo.lastInput?.homeCurrencyMoney?.currency)
        }

    // US-CUR-4 FR (REQ-LOG-1 R10): a 0-decimal home currency gets whole units, rounded half-up.
    @Test
    fun invoke_zeroDecimalHomeCurrency_roundsConvertedAmountToWholeUnits() =
        runTest {
            val repo = FakeLoggingRepository()
            val useCase = LogExpenseUseCase(repo)
            // 12.34 USD × 151.27 = 1,866.67 JPY → ¥1,867
            val input = sampleInput(rawAmount = "12.34").copy(currencyCode = "USD", homeCurrencyCode = "JPY", exchangeRateRaw = "151.27")

            assertIs<SaveExpenseOutcome.Saved>(useCase(input))
            assertEquals(
                186_700L,
                repo.lastInput
                    ?.homeCurrencyMoney
                    ?.amount
                    ?.valueInCents,
            )
        }

    // PRD max amount: a conversion past 999,999,999.99 is rejected, never saved at a capped value.
    @Test
    fun invoke_conversionAboveTheCap_isRejected() =
        runTest {
            val repo = FakeLoggingRepository()
            val input = sampleInput(rawAmount = "9999999").copy(currencyCode = "USD", homeCurrencyCode = "JPY", exchangeRateRaw = "151")

            assertIs<SaveExpenseOutcome.InvalidExchangeRate>(LogExpenseUseCase(repo)(input))
            assertEquals(null, repo.lastInput)
        }

    @Test
    fun invoke_foreignCurrencyWithBlankOrZeroRateReturnsInvalidExchangeRate() =
        runTest {
            val repo = FakeLoggingRepository()
            val useCase = LogExpenseUseCase(repo)
            val blankRate = sampleInput().copy(currencyCode = "EUR", homeCurrencyCode = "USD", exchangeRateRaw = "")
            val zeroRate = sampleInput().copy(currencyCode = "EUR", homeCurrencyCode = "USD", exchangeRateRaw = "0")

            assertEquals(SaveExpenseOutcome.InvalidExchangeRate, useCase(blankRate))
            assertEquals(SaveExpenseOutcome.InvalidExchangeRate, useCase(zeroRate))
        }

    @Test
    fun invoke_defaultsToExpenseTypeWhenNotSpecified() =
        runTest {
            val repo = FakeLoggingRepository()
            val useCase = LogExpenseUseCase(repo)

            useCase(sampleInput())

            assertEquals(RecordType.EXPENSE, repo.lastInput?.type)
        }

    @Test
    fun invoke_respectsExplicitIncomeType() =
        runTest {
            val repo = FakeLoggingRepository()
            val useCase = LogExpenseUseCase(repo)

            useCase(sampleInput().copy(type = RecordType.INCOME))

            assertEquals(RecordType.INCOME, repo.lastInput?.type)
        }
}

class UpdateExpenseUseCaseTest {
    internal class FakeFinanceRecordRepository(
        var upsertResult: Result<Unit> = Result.Success(Unit),
    ) : FinanceRecordRepository {
        var lastUpsert: FinanceRecord? = null

        override suspend fun getAll(): Result<List<FinanceRecord>> = Result.Success(emptyList())

        override suspend fun getById(id: RecordId): Result<FinanceRecord?> = Result.Success(null)

        override suspend fun upsert(record: FinanceRecord): Result<Unit> {
            lastUpsert = record
            return upsertResult
        }

        override suspend fun delete(id: RecordId): Result<Unit> = Result.Success(Unit)

        override fun observeAll() = MutableStateFlow<List<FinanceRecord>>(emptyList()).asStateFlow()

        override suspend fun verifyIntegrity(id: RecordId): Result<Boolean> = Result.Success(true)

        override suspend fun getRecordsPage(
            filter: RecordPageFilter,
            cursor: RecordPageCursor?,
            limit: Int,
        ): Result<List<FinanceRecord>> = Result.Success(emptyList())

        override suspend fun existsByCategory(categoryId: CategoryId): Result<Boolean> = Result.Success(false)

        override fun observeChangeSignal() = MutableStateFlow(RecordChangeSignal(0L, 0L)).asStateFlow()
    }

    // REQ-LOG-2 R10, R11
    @Test
    fun invoke_changesAddsAndRemovesTheTax() =
        runTest {
            val repo = FakeFinanceRecordRepository()
            val tax = IncludedTax(Amount(400), TaxPercent(800))
            val existing = sampleRecord().copy(tax = tax)

            UpdateExpenseUseCase(repo)(existing, sampleInput(rawAmount = "54").copy(tax = tax))
            assertEquals(tax, repo.lastUpsert?.tax)
            UpdateExpenseUseCase(repo)(existing, sampleInput(rawAmount = "54"))
            assertNull(repo.lastUpsert?.tax)
        }

    @Test
    fun invoke_appliesNewAmountAndCategory() =
        runTest {
            val repo = FakeFinanceRecordRepository()
            val useCase = UpdateExpenseUseCase(repo)
            val existing = sampleRecord()

            val outcome = useCase(existing, sampleInput(rawAmount = "20.00"))

            assertIs<SaveExpenseOutcome.Saved>(outcome)
            assertEquals(
                2000L,
                repo.lastUpsert
                    ?.money
                    ?.amount
                    ?.valueInCents,
            )
        }

    @Test
    fun invoke_preservesSharedCostLinkWhenTagUntouched() =
        runTest {
            val repo = FakeFinanceRecordRepository()
            val useCase = UpdateExpenseUseCase(repo)
            val existing =
                sampleRecord(
                    link =
                        RecordLink.ToSharedCost(
                            com.arduia.expense.domain
                                .SharedCostId("sc1"),
                        ),
                )

            useCase(existing, sampleInput(linkTagId = null, linkTagKind = null))

            assertEquals(
                RecordLink.ToSharedCost(
                    com.arduia.expense.domain
                        .SharedCostId("sc1"),
                ),
                repo.lastUpsert?.link,
            )
        }

    @Test
    fun invoke_replacesLinkWhenTagExplicitlyChanged() =
        runTest {
            val repo = FakeFinanceRecordRepository()
            val useCase = UpdateExpenseUseCase(repo)
            val existing =
                sampleRecord(
                    link =
                        RecordLink.ToSharedCost(
                            com.arduia.expense.domain
                                .SharedCostId("sc1"),
                        ),
                )

            useCase(existing, sampleInput(linkTagId = "d1", linkTagKind = TagOptionKind.LOAN))

            assertEquals(RecordLink.ToLoan(LoanId("d1")), repo.lastUpsert?.link)
        }

    @Test
    fun invoke_returnsInvalidAmountForUnparsableInput() =
        runTest {
            val repo = FakeFinanceRecordRepository()
            val useCase = UpdateExpenseUseCase(repo)

            val outcome = useCase(sampleRecord(), sampleInput(rawAmount = "bad"))

            assertEquals(SaveExpenseOutcome.InvalidAmount, outcome)
        }

    @Test
    fun invoke_mapsRepositoryErrorToFailedOutcome() =
        runTest {
            val repo = FakeFinanceRecordRepository(upsertResult = Result.Error("disk full"))
            val useCase = UpdateExpenseUseCase(repo)

            val outcome = useCase(sampleRecord(), sampleInput())

            assertEquals(SaveExpenseOutcome.Failed("disk full"), outcome)
        }

    @Test
    fun invoke_foreignCurrencyConvertsHomeCurrencyMoneyUsingManualRate() =
        runTest {
            val repo = FakeFinanceRecordRepository()
            val useCase = UpdateExpenseUseCase(repo)
            val input =
                sampleInput(rawAmount = "10.00").copy(
                    currencyCode = "EUR",
                    homeCurrencyCode = "USD",
                    exchangeRateRaw = "1.08",
                )

            useCase(sampleRecord(), input)

            assertEquals(
                1080L,
                repo.lastUpsert
                    ?.homeCurrencyMoney
                    ?.amount
                    ?.valueInCents,
            )
            assertEquals(CurrencyCode("USD"), repo.lastUpsert?.homeCurrencyMoney?.currency)
        }

    @Test
    fun invoke_foreignCurrencyWithInvalidRateReturnsInvalidExchangeRate() =
        runTest {
            val repo = FakeFinanceRecordRepository()
            val useCase = UpdateExpenseUseCase(repo)
            val input = sampleInput().copy(currencyCode = "EUR", homeCurrencyCode = "USD", exchangeRateRaw = "not-a-number")

            val outcome = useCase(sampleRecord(), input)

            assertEquals(SaveExpenseOutcome.InvalidExchangeRate, outcome)
        }

    @Test
    fun invoke_canFlipAnExistingExpenseRecordToIncome() =
        runTest {
            val repo = FakeFinanceRecordRepository()
            val useCase = UpdateExpenseUseCase(repo)
            val existing = sampleRecord()

            useCase(existing, sampleInput().copy(type = RecordType.INCOME))

            assertEquals(RecordType.INCOME, repo.lastUpsert?.type)
        }
}

class LoadExpenseForEditUseCaseTest {
    private class FakeFinanceRecordRepository(
        private val byId: Map<String, FinanceRecord>,
    ) : FinanceRecordRepository {
        override suspend fun getAll(): Result<List<FinanceRecord>> = Result.Success(byId.values.toList())

        override suspend fun getById(id: RecordId): Result<FinanceRecord?> = Result.Success(byId[id.value])

        override suspend fun upsert(record: FinanceRecord): Result<Unit> = Result.Success(Unit)

        override suspend fun delete(id: RecordId): Result<Unit> = Result.Success(Unit)

        override fun observeAll() = MutableStateFlow<List<FinanceRecord>>(emptyList()).asStateFlow()

        override suspend fun verifyIntegrity(id: RecordId): Result<Boolean> = Result.Success(true)

        override suspend fun getRecordsPage(
            filter: RecordPageFilter,
            cursor: RecordPageCursor?,
            limit: Int,
        ): Result<List<FinanceRecord>> = Result.Success(byId.values.toList().take(limit))

        override suspend fun existsByCategory(categoryId: CategoryId): Result<Boolean> =
            Result.Success(byId.values.any { it.categoryId == categoryId })

        override fun observeChangeSignal() = MutableStateFlow(RecordChangeSignal(byId.size.toLong(), 0L)).asStateFlow()
    }

    @Test
    fun invoke_returnsRecordWhenFound() =
        runTest {
            val record = sampleRecord(id = "r1")
            val useCase = LoadExpenseForEditUseCase(FakeFinanceRecordRepository(mapOf("r1" to record)))

            val result = useCase("r1")

            assertEquals(record, result)
        }

    @Test
    fun invoke_returnsNullWhenNotFound() =
        runTest {
            val useCase = LoadExpenseForEditUseCase(FakeFinanceRecordRepository(emptyMap()))

            val result = useCase("missing")

            assertEquals(null, result)
        }
}
