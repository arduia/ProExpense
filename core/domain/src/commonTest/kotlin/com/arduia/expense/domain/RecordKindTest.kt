package com.arduia.expense.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecordKindTest {
    @Test
    fun isVisibleInHomeRecents_plainExpenseAndIncomeAreAlwaysVisible() {
        assertTrue(RecordKind.EXPENSE.isVisibleInHomeRecents())
        assertTrue(RecordKind.INCOME.isVisibleInHomeRecents())
    }

    @Test
    fun isVisibleInHomeRecents_toggleOnLoanIsAlwaysVisible() {
        // A LOAN_LENT/LOAN_OWED RecordKind only ever arises from a real, linked FinanceRecord
        // (see FinanceRecord.kind()) — that only exists when Loan.recordAsTransaction is true, so
        // it's already counted toward spend/income totals and belongs in the feed like any other
        // transaction, independent of SHOW_SPLIT_AND_LOAN_ROWS.
        assertTrue(RecordKind.LOAN_LENT.isVisibleInHomeRecents())
        assertTrue(RecordKind.LOAN_OWED.isVisibleInHomeRecents())
    }

    @Test
    fun isVisibleInHomeRecents_splitFollowsTheFlag() {
        assertEquals(SHOW_SPLIT_AND_LOAN_ROWS, RecordKind.SPLIT.isVisibleInHomeRecents())
    }

    @Test
    fun loanRowTitle_lentPrefixesWithLentTo() {
        assertEquals("Lent to Alex", loanRowTitle("Alex", isLent = true))
    }

    @Test
    fun loanRowTitle_owePrefixesWithOwe() {
        assertEquals("Owe Alex", loanRowTitle("Alex", isLent = false))
    }

    @Test
    fun splitRowTitle_blankTitleFallsBackToDefault() {
        assertEquals(SPLIT_ROW_SUBTITLE_TYPE, splitRowTitle(null))
        assertEquals(SPLIT_ROW_SUBTITLE_TYPE, splitRowTitle("   "))
    }

    @Test
    fun splitRowTitle_namedTitleGetsSplitPrefix() {
        assertEquals("Split · Dinner", splitRowTitle("Dinner"))
    }
}
