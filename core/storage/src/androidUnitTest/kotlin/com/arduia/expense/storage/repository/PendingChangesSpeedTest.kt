package com.arduia.expense.storage.repository

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.storage.migration.exec
import kotlinx.coroutines.Dispatchers.Unconfined
import kotlinx.coroutines.runBlocking
import kotlin.system.measureTimeMillis
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** REQ-SYNC-4 R2 and its non-functional limits: asked after every change, so it stays quick in a large notebook. */
class PendingChangesSpeedTest {
    private val phone = RowPhone("a")
    private val drive = RowDrive()

    private fun isWaiting() = runBlocking { phone.sync.hasSomethingToSend() }

    private fun setBudget() =
        runBlocking {
            val store = AppMetaLocalStore(phone.database, Unconfined)
            AppMetaCurrencySettingsRepository(store).setHomeCurrency(CurrencyCode("USD"))
            AppMetaBudgetRepository(store).setMonthlyBudget(Money(Amount(50_000), CurrencyCode("USD")))
        }

    // C15: a deletion and a setting count like an expense.
    @Test
    fun everyKindOfChange_waits_untilItIsSent() {
        phone.expense("r")
        listOf<() -> Any?>(
            {},
            { phone.expense("r", "ferry") },
            { phone.delete("record", "r") },
            { setBudget() },
        ).forEach { change ->
            change()
            assertTrue(isWaiting())
            settleAll(drive, phone)
            assertFalse(isWaiting())
        }
    }

    @Test
    fun fiftyThousandRecords_areCheckedQuickly() {
        phone.driver.exec(
            "WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 50000) " +
                "INSERT INTO record(id, category_id, amount_cents, note, recorded_at) " +
                "SELECT 'r' || i, 'food', 100, 'lunch', $NEWEST - i * 1800000 FROM n",
        )
        phone.syncWith(drive)
        isWaiting()
        val best = (1..5).minOf { measureTimeMillis { assertFalse(isWaiting()) } }
        println("checked 50,000 records in $best ms")
        assertTrue(best < LIMIT_MILLIS, "$best ms")
    }

    private companion object {
        const val NEWEST = 1_798_000_000_000L
        const val LIMIT_MILLIS = 100
    }
}
