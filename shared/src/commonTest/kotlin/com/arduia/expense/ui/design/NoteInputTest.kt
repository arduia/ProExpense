package com.arduia.expense.ui.design

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** REQ-HIS-3 R7, C7. */
class NoteInputTest {
    private fun note(length: Int) = "a".repeat(length)

    @Test
    fun aNoteGrowsUpToTheLimitOnly() {
        assertTrue(acceptsNoteChange(note(199), note(200)))
        assertFalse(acceptsNoteChange(note(200), note(201)))
    }

    @Test
    fun aLongerImportedNoteCanBeShortenedButNotGrow() {
        assertTrue(acceptsNoteChange(note(350), note(349)))
        assertTrue(acceptsNoteChange(note(350), ""))
        assertFalse(acceptsNoteChange(note(350), note(350)))
        assertFalse(acceptsNoteChange(note(350), note(351)))
    }
}
