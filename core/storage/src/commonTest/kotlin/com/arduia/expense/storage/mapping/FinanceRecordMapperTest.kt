package com.arduia.expense.storage.mapping

import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SharedCostId
import com.arduia.expense.domain.WalletId
import com.arduia.expense.storage.db.Record_row
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FinanceRecordMapperTest {
    @Test
    fun toDomain_foreignCurrencyRecord_usesHomeCurrencyColumnForHomeMoney() {
        val row =
            Record_row(
                id = "rec-1",
                amount_cents = 12_345,
                currency_code = "EUR",
                home_amount_cents = 11_000,
                category_id = "food",
                type = 0L, // EXPENSE
                note = "lunch",
                recorded_at = 1_700_000_000_000,
                changed_at = 1_700_000_000_001,
                tag_type = null,
                tag_id = null,
                home_currency_code = "USD",
                wallet_id = null,
                paid_from_fund = 0L,
                made_by = "",
                tax_cents = null,
                tax_basis_points = null,
            )

        val record = row.toDomain()

        assertEquals("rec-1", record.id.value)
        assertEquals(12_345, record.money.amount.valueInCents)
        assertEquals("EUR", record.money.currency.code)
        assertEquals(11_000, record.homeCurrencyMoney.amount.valueInCents)
        assertEquals("USD", record.homeCurrencyMoney.currency.code)
        assertEquals("food", record.categoryId.value)
        assertEquals(RecordType.EXPENSE, record.type)
        assertEquals("lunch", record.note)
        assertEquals(1_700_000_000_000, record.recordedAtEpochMillis)
        assertEquals(RecordLink.None, record.link)
    }

    @Test
    fun toDomain_sameCurrencyRecord_nullHomeColumnsFallBackToRowCurrency() {
        val row =
            Record_row(
                id = "rec-2",
                amount_cents = 5_000,
                currency_code = "USD",
                home_amount_cents = null,
                category_id = "food",
                type = 0L,
                note = null,
                recorded_at = 1_700_000_000_000,
                changed_at = 1_700_000_000_001,
                tag_type = null,
                tag_id = null,
                home_currency_code = null,
                wallet_id = null,
                paid_from_fund = 0L,
                made_by = "",
                tax_cents = null,
                tax_basis_points = null,
            )

        val record = row.toDomain()

        assertEquals(5_000, record.homeCurrencyMoney.amount.valueInCents)
        assertEquals("USD", record.homeCurrencyMoney.currency.code)
    }

    @Test
    fun toDomain_walletIdColumn_mapsToWalletId() {
        val row =
            Record_row(
                id = "rec-3",
                amount_cents = 5_000,
                currency_code = "USD",
                home_amount_cents = null,
                category_id = "food",
                type = 0L,
                note = null,
                recorded_at = 1_700_000_000_000,
                changed_at = 1_700_000_000_001,
                tag_type = null,
                tag_id = null,
                home_currency_code = null,
                wallet_id = 3L,
                paid_from_fund = 0L,
                made_by = "",
                tax_cents = null,
                tax_basis_points = null,
            )

        assertEquals(WalletId(3), row.toDomain().walletId)
    }

    @Test
    fun toRecordLink_readsEveryKind() {
        assertEquals(RecordLink.None, toRecordLink(null, null))
        assertEquals(RecordLink.ToPlan(PlanId("plan-1")), toRecordLink("PLAN", "plan-1"))
        assertEquals(RecordLink.ToPlan(PlanId("plan-1"), personal = false), toRecordLink("PLAN_ONLY", "plan-1"))
        assertEquals(RecordLink.ToLoan(LoanId("loan-1")), toRecordLink("DEBT", "loan-1"))
        assertEquals(RecordLink.ToSharedCost(SharedCostId("sc-1")), toRecordLink("SHARED_COST", "sc-1"))
    }

    @Test
    fun toRecordLink_unknownTagType_fails() {
        assertFailsWith<IllegalStateException> {
            toRecordLink("MYSTERY", "x")
        }
    }

    @Test
    fun toRecordLink_missingTagId_fails() {
        val error =
            assertFailsWith<IllegalArgumentException> {
                toRecordLink("PLAN", null)
            }
        assertTrue(error.message!!.contains("tag_id"))
    }
}
