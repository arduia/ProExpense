package com.arduia.expense.storage.repository

import com.arduia.expense.domain.DebtId
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.RecordLink
import kotlin.test.Test
import kotlin.test.assertEquals

// REQ-PLN-1 E12: export and import keep an event-only expense event-only (data ownership).
class ExportLinkTest {
    @Test
    fun everyLinkRoundTripsThroughTheExportColumns() {
        listOf(
            RecordLink.ToPlan(PlanId("p1")),
            RecordLink.ToPlan(PlanId("p1"), personal = false),
            RecordLink.ToDebt(DebtId("d1")),
        ).forEach { link ->
            val (type, id) = exportLinkParts(link)
            assertEquals(link, parseExportLink(type, id))
        }
    }

    @Test
    fun anEventOnlyExpenseExportsAsPlanOnly() {
        assertEquals("PLAN_ONLY" to "p1", exportLinkParts(RecordLink.ToPlan(PlanId("p1"), personal = false)))
    }
}
