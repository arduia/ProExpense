package com.arduia.expense.feature.logging.capture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** US-LOG-9 (REQ-PRD-1 R6, R7; C1, C2, C3, C25). */
class VoiceCaptureParserTest {
    private fun draft(heard: String): CaptureDraft = assertIs<VoiceParseResult.Draft>(VoiceCaptureParser.parse(heard)).draft

    @Test
    fun lunchTwelveWithSam_isFoodTwelveDollarsToday() {
        val draft = draft("lunch twelve with Sam")
        assertEquals(1_200L, draft.amountCents)
        assertEquals("food", draft.categoryId)
        assertEquals(0, draft.dayOffset)
        assertEquals("with Sam", draft.note)
        assertNull(draft.splitPeople)
    }

    @Test
    fun noAmountHeard_isNotCaught() {
        assertIs<VoiceParseResult.NoAmount>(VoiceCaptureParser.parse("uh lunch with"))
        assertIs<VoiceParseResult.NoAmount>(VoiceCaptureParser.parse(""))
    }

    @Test
    fun splitThree_offersASplitAndKeepsTheTotal() {
        val draft = draft("dinner ninety split three")
        assertEquals(9_000L, draft.amountCents)
        assertEquals(3, draft.splitPeople)
        assertEquals("dinner", draft.note)
    }

    @Test
    fun splitOutsideTwoToTwenty_isNoOffer() {
        assertNull(draft("dinner ninety split one").splitPeople)
        assertNull(draft("dinner ninety split between fifty people").splitPeople)
        assertEquals(20, draft("dinner ninety split between twenty people").splitPeople)
    }

    @Test
    fun dollarsAndCents_spokenOrWritten() {
        assertEquals(850L, draft("taxi eight fifty yesterday").amountCents)
        assertEquals(899L, draft("coffee eight ninety nine").amountCents)
        assertEquals(1_250L, draft("twelve dollars fifty for books").amountCents)
        assertEquals(850L, draft("eight point five taxi").amountCents)
        assertEquals(1_234L, draft("snack $12.34").amountCents)
        assertEquals(12_000L, draft("one hundred twenty rent").amountCents)
        assertEquals(2_500L, draft("twenty five movie").amountCents)
    }

    @Test
    fun yesterday_movesTheDateBackOneDay() {
        val draft = draft("taxi eight fifty yesterday")
        assertEquals(-1, draft.dayOffset)
        assertEquals("transport", draft.categoryId)
    }

    @Test
    fun amountAboveTheLimit_isRefused() {
        assertIs<VoiceParseResult.NoAmount>(VoiceCaptureParser.parse("rent 1,000,000,000"))
        assertIs<VoiceParseResult.NoAmount>(VoiceCaptureParser.parse("rent 1000000000"))
    }

    @Test
    fun noKeyword_leavesTheCategoryToTheDefault() {
        val draft = draft("thirty for the plumber")
        assertNull(draft.categoryId)
        assertEquals("the plumber", draft.note.removePrefix("for ").ifEmpty { draft.note })
    }
}
