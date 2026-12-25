package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class RecordLinkTest {
    @Test
    fun `constructs each link kind`() {
        val none: RecordLink = RecordLink.None
        val toPlan: RecordLink = RecordLink.ToPlan(PlanId("p1"))
        val toLoan: RecordLink = RecordLink.ToLoan(LoanId("d1"))
        val toSharedCost: RecordLink = RecordLink.ToSharedCost(SharedCostId("s1"))

        assertEquals(PlanId("p1"), (toPlan as RecordLink.ToPlan).planId)
        assertEquals(LoanId("d1"), (toLoan as RecordLink.ToLoan).loanId)
        assertEquals(SharedCostId("s1"), (toSharedCost as RecordLink.ToSharedCost).sharedCostId)
        assertEquals(RecordLink.None, none)
    }

    @Test
    fun `is exhaustively matchable without an else branch`() {
        fun describe(link: RecordLink): String =
            when (link) {
                RecordLink.None -> "none"
                is RecordLink.ToPlan -> "plan:${link.planId.value}"
                is RecordLink.ToLoan -> "loan:${link.loanId.value}"
                is RecordLink.ToSharedCost -> "sharedCost:${link.sharedCostId.value}"
            }

        assertEquals("plan:p1", describe(RecordLink.ToPlan(PlanId("p1"))))
    }

    // REQ-PLN-1 E12: existing event links keep their canonical form (integrity hashes stay valid).
    @Test
    fun `event-only links have their own canonical form and are not personal`() {
        assertEquals("PLAN:p1", RecordLink.ToPlan(PlanId("p1")).canonical())
        assertEquals("PLAN_ONLY:p1", RecordLink.ToPlan(PlanId("p1"), personal = false).canonical())
    }

    // REQ-REP-2 R8
    @Test
    fun `personal spending leaves out only the entries kept inside a plan`() {
        fun record(
            id: String,
            link: RecordLink,
        ) = FinanceRecord(
            id = RecordId(id),
            money = Money(Amount(100), CurrencyCode("USD")),
            homeCurrencyMoney = Money(Amount(100), CurrencyCode("USD")),
            categoryId = CategoryId("food"),
            type = RecordType.EXPENSE,
            note = null,
            recordedAtEpochMillis = 0L,
            link = link,
        )
        val records =
            listOf(
                record("plain", RecordLink.None),
                record("trip", RecordLink.ToPlan(PlanId("p1"))),
                record("trip-only", RecordLink.ToPlan(PlanId("p1"), personal = false)),
                record("loan", RecordLink.ToLoan(LoanId("d1"))),
            )

        assertEquals(listOf("plain", "trip", "loan"), records.personalSpending().map { it.id.value })
    }
}
