package com.arduia.expense.storage.mapping

import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.domain.LoanId
import com.arduia.expense.domain.RecordKindFilter
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.canonical
import com.arduia.expense.storage.repository.SyncFiles
import kotlin.test.Test
import kotlin.test.assertEquals

/** REQ-LOAN-1: a loan keeps the names already in databases, backups and Drive copies, so none of them breaks. */
class LoanStoredNamesTest {
    private val link = RecordLink.ToLoan(LoanId("d1"))

    @Test
    fun theLinkKeepsItsStoredTypeAndItsIntegrityText() {
        assertEquals("DEBT", link.tagType())
        assertEquals(link, toRecordLink("DEBT", "d1"))
        assertEquals("DEBT:d1", link.canonical())
    }

    @Test
    fun theSyncFileAndItsDeletionsKeepTheirNames() {
        assertEquals("debts.csv", SyncFiles.LOANS)
        assertEquals("DEBT", SyncFiles.KIND_LOAN)
    }

    @Test
    fun theJournalFilterAsksForTheStoredKind() {
        assertEquals("DEBT", RecordKindFilter.LOAN.storedKind())
        assertEquals(
            listOf("SPENT", "INCOME", "SPLIT"),
            RecordKindFilter.entries.minus(RecordKindFilter.LOAN).map { it.storedKind() },
        )
    }

    @Test
    fun theHomeShortcutIsReadFromItsSavedName() {
        assertEquals("Debt", HomeShortcut.fromName("Debt")?.name)
    }
}
