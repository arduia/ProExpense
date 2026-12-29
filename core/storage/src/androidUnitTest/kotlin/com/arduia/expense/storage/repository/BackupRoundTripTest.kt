package com.arduia.expense.storage.repository

import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.Category
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.RepeatRuleId
import com.arduia.expense.storage.db.ProExpenseDatabase
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// REQ-SYNC-3 R6, C8 — a backup brings the user's own categories and the repeating bills to an empty phone.
class BackupRoundTripTest {
    private class Phone(
        db: ProExpenseDatabase = inMemoryDatabase(),
    ) {
        val records = SqlDelightFinanceRecordRepository(db, Unconfined)
        val categories = SqlDelightCategoryRepository(db, Unconfined)
        val rules = SqlDelightRepeatRuleRepository(db, Unconfined)
        val files =
            SqlDelightImportExportRepository(
                database = db,
                financeRecordRepository = records,
                loanRepository = SqlDelightLoanRepository(db, records, Unconfined),
                sharedCostRepository = SqlDelightSharedCostRepository(db, records, Unconfined),
                repeatRuleRepository = rules,
                categoryRepository = categories,
                dispatcher = Unconfined,
            )
    }

    private fun <T> ok(result: Result<T>): T = (result as Result.Success).data

    private val pets = Category(CategoryId("c1"), "Pets, \"mine\"", true, 9, "paw", "health", RecordType.EXPENSE)
    private val rent =
        RepeatRule(
            id = RepeatRuleId("rule"),
            sourceRecordId = RecordId("r1"),
            money = Money(Amount(65_000), CurrencyCode("USD")),
            categoryId = pets.id,
            note = "Rent,\nflat 2",
            frequency = RepeatFrequency.YEARLY,
            anchorDay = 31,
            anchorMonth = 12,
            nextDueEpochDay = 20_454,
            isActive = false,
        )

    @Test
    fun ownCategoriesAndRepeatingBillsComeBack() =
        runTest {
            val old = Phone()
            old.categories.upsert(pets)
            old.rules.upsert(rent)

            val new = Phone()
            val summary = ok(new.files.restore(ok(old.files.exportGrouped()), withSettings = false))

            assertEquals(1, summary.added.categories)
            assertEquals(listOf(pets), ok(new.categories.getAll()))
            assertEquals(listOf(rent), ok(new.rules.getAll()).map { it.copy(updatedAtEpochMillis = 0) })
        }

    @Test
    fun aRowThatCannotBeReadIsCountedAndTheRestIsRestored() =
        runTest {
            val files = mapOf("categories.csv" to "id,name,type\n\"a\",\"\",\"EXPENSE\"\n\"b\",\"Books\",\"EXPENSE\"")
            val phone = Phone()
            assertEquals(1, ok(phone.files.compare(files)).unreadable.categories)
            ok(phone.files.restore(files, withSettings = false))
            assertEquals(listOf("Books"), ok(phone.categories.getAll()).map { it.name })
        }
}
