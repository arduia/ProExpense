package com.arduia.expense.feature.logging.capture

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** US-LOG-9 and US-LOG-10: what a capture shows after hearing or reading (REQ-PRD-1 R6–R8). */
class CaptureSessionTest {
    private val today = LocalDate(2026, 12, 11)

    @Test
    fun heardAmount_givesADraftDatedTodayOrYesterday() {
        val draft = assertIs<CaptureStep.Draft>(CaptureSession.onHeard("lunch twelve with Sam", today))
        assertEquals(1_200L, draft.draft.amountCents)
        assertEquals(today, draft.date)
        assertNull(draft.keepPhoto)

        val yesterday = assertIs<CaptureStep.Draft>(CaptureSession.onHeard("taxi eight yesterday", today))
        assertEquals(LocalDate(2026, 12, 10), yesterday.date)
    }

    @Test
    fun nothingSaveableHeard_isNotCaught() {
        assertEquals(CaptureStep.NotCaught, CaptureSession.onHeard("", today))
        assertEquals(CaptureStep.NotCaught, CaptureSession.onHeard("lunch with Sam", today))
        assertEquals(CaptureStep.NotCaught, CaptureSession.onHeard("rent 1,000,000,000", today))
    }

    @Test
    fun splitOffer_prefillsTheSplitFormWithTotalPeopleAndTitle() {
        val draft = assertIs<CaptureStep.Draft>(CaptureSession.onHeard("dinner sixty split with four", today))
        assertEquals(SplitPrefill(6_000L, 4, draft.draft.note), CaptureSession.splitPrefill(draft))

        val plain = assertIs<CaptureStep.Draft>(CaptureSession.onHeard("lunch twelve", today))
        assertNull(CaptureSession.splitPrefill(plain))
    }

    @Test
    fun readableReceipt_givesADraftWithKeepPhotoOffByDefault() {
        val text = "FRESH MART\n10/12/2026\nTOTAL 42.80"
        val draft = assertIs<CaptureStep.Draft>(CaptureSession.onReceiptText(text, today, keepPhotoSupported = true))
        assertEquals(4_280L, draft.draft.amountCents)
        assertEquals(LocalDate(2026, 12, 10), draft.date)
        assertEquals(-1, draft.draft.dayOffset)
        assertEquals(false, draft.keepPhoto)
        assertEquals("FRESH MART", draft.merchant)

        val old = assertIs<CaptureStep.Draft>(CaptureSession.onReceiptText(text, today, keepPhotoSupported = false))
        assertNull(old.keepPhoto)
    }

    @Test
    fun unreadableTotal_keepsTheDateFoundElseToday() {
        assertEquals(
            CaptureStep.Unreadable(LocalDate(2026, 12, 10)),
            CaptureSession.onReceiptText("FRESH MART\n10/12/2026\nThanks", today, keepPhotoSupported = true),
        )
        assertEquals(CaptureStep.Unreadable(today), CaptureSession.onReceiptText("smudge", today, keepPhotoSupported = true))
    }

    @Test
    fun receiptDatedAfterToday_isReadAsToday() {
        val draft = assertIs<CaptureStep.Draft>(CaptureSession.onReceiptText("Shop\n20/12/2026\nTOTAL 5.00", today, true))
        assertEquals(today, draft.date)
    }

    @Test
    fun rawAmount_dropsZeroCents() {
        assertEquals("12", CaptureSession.rawAmount(1_200))
        assertEquals("12.05", CaptureSession.rawAmount(1_205))
    }
}
