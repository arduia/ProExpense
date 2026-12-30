package com.arduia.expense.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** US-HOME-3 Scenario 5 (REQ-HOME-6 R6–R8; C12, C13, C15): which save is the first one. */
class FirstSaveTest {
    private val unread = NotebookCount(null, null)
    private val empty = NotebookCount(0, 0)

    private fun writing(notebook: NotebookCount) = FirstSave().apply { onChange(isWriting = true, notebook) }

    @Test
    fun countIsEmpty_onlyWhenBothAreRead() {
        assertEquals(true, empty.isEmpty)
        assertEquals(null, NotebookCount(0, null).isEmpty)
        assertEquals(null, NotebookCount(null, 0).isEmpty)
        assertEquals(false, NotebookCount(0, 1).isEmpty)
        assertEquals(false, NotebookCount(1, 0).isEmpty)
    }

    // The list may be updated before or after the save reports back.
    @Test
    fun c12_theFirstEntry_isFirst_whetherOrNotItIsInTheListYet() {
        assertTrue(writing(empty).isFirst(empty))
        val listed = writing(empty)
        listed.onChange(isWriting = true, NotebookCount(1, 0))
        assertTrue(listed.isFirst(NotebookCount(1, 0)))
    }

    @Test
    fun c13_theSecondSave_isNotFirst() {
        val firstSave = writing(empty)
        firstSave.onChange(isWriting = false, empty)
        firstSave.onChange(isWriting = true, NotebookCount(1, 0))
        assertFalse(firstSave.isFirst(NotebookCount(1, 0)))
        assertFalse(firstSave.isFirst(NotebookCount(2, 0)))
    }

    @Test
    fun c15_entriesThatArrivedMeanwhile_leaveNothingToCelebrate() {
        assertFalse(writing(empty).isFirst(NotebookCount(40, 0)))
        assertFalse(writing(empty).isFirst(NotebookCount(1, 1)))
    }

    @Test
    fun unreadNeverCountsAsFirst_andIsDecidedWhenRead() {
        assertFalse(writing(unread).isFirst(unread))
        assertFalse(writing(unread).isFirst(empty))
        val restoredDraft = writing(unread)
        restoredDraft.onChange(isWriting = true, empty)
        assertTrue(restoredDraft.isFirst(empty))
    }

    @Test
    fun r7_afterEverythingIsDeleted_theNextSaveIsAFirstOneAgain() {
        val firstSave = writing(NotebookCount(1, 0))
        firstSave.onChange(isWriting = false, empty)
        firstSave.onChange(isWriting = true, empty)
        assertTrue(firstSave.isFirst(empty))
    }

    @Test
    fun withoutAnOpenForm_nothingIsFirst() = assertFalse(FirstSave().isFirst(empty))
}
