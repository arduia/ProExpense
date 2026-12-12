package com.arduia.expense.ui.home

import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.feature.history.ui.JournalRepeatUi
import com.arduia.expense.feature.logging.SetRepeatUseCase
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

/** REQ-PRD-1 R4: Journal's Repeats row reads the record's active rule and saves through SetRepeatUseCase. */
class JournalRepeatBridgeTest {
    private val rules = MutableStateFlow<List<RepeatRule>>(emptyList())
    private val repo: RepeatRuleRepository =
        mockk(relaxed = true) {
            every { observeActive() } returns rules
        }
    private val records: FinanceRecordRepository = mockk(relaxed = true)
    private val record =
        FinanceRecord(
            id = RecordId("rec-1"),
            money = Money(Amount(65_000), CurrencyCode("USD")),
            homeCurrencyMoney = Money(Amount(65_000), CurrencyCode("USD")),
            categoryId = CategoryId("home"),
            type = RecordType.EXPENSE,
            note = "Rent",
            recordedAtEpochMillis = 0L,
        )

    @Test
    fun observe_showsOffWithoutARule_andTheFrequencyWithOne() =
        runTest {
            val bridge = JournalRepeatBridge(repo, records, SetRepeatUseCase(repo, { "id" }), dayLabel = { "day$it" })
            assertEquals(JournalRepeatUi(null), bridge.observe("rec-1").first())

            rules.value =
                listOf(
                    RepeatRule(
                        id = RepeatRuleId("r"),
                        sourceRecordId = RecordId("rec-1"),
                        money = record.money,
                        categoryId = record.categoryId,
                        note = "Rent",
                        frequency = RepeatFrequency.MONTHLY,
                        anchorDay = 1,
                        anchorMonth = null,
                        nextDueEpochDay = 31L,
                    ),
                )
            assertEquals(JournalRepeatUi(RepeatFrequency.MONTHLY, "day31"), bridge.observe("rec-1").first())
        }

    @Test
    fun set_monthly_savesARuleFromTheEntrysDate() =
        runTest {
            coEvery { records.getById(RecordId("rec-1")) } returns Result.Success(record)
            coEvery { repo.getForRecord(RecordId("rec-1")) } returns Result.Success(null)
            val saved = mutableListOf<RepeatRule>()
            coEvery { repo.upsert(capture(saved)) } returns Result.Success(Unit)
            val bridge = JournalRepeatBridge(repo, records, SetRepeatUseCase(repo, { "id" }, { TimeZone.UTC }))

            bridge.set("rec-1", RepeatFrequency.MONTHLY)

            // Entry on 1970-01-01 → first due 1970-02-01 (epoch day 31).
            assertEquals(31L, saved.single().nextDueEpochDay)
        }
}
