package com.arduia.expense.feature.logging.capture

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.plus

/** One step of a Voice or Scan receipt capture (spec 20). Nothing here is stored or logged (R2). */
sealed interface CaptureStep {
    data object Listening : CaptureStep

    data object Reading : CaptureStep

    data object NotCaught : CaptureStep

    data object MicOff : CaptureStep

    data class Unreadable(
        val date: LocalDate,
    ) : CaptureStep

    data class Draft(
        val draft: CaptureDraft,
        val date: LocalDate,
        val fromReceipt: Boolean,
        val merchant: String? = null,
        val keepPhoto: Boolean? = null,
        val saving: Boolean = false,
        val failed: Boolean = false,
    ) : CaptureStep
}

/** What **Split it** hands the split form (R7; US-SHC-3). */
data class SplitPrefill(
    val totalCents: Long,
    val people: Int,
    val title: String,
)

/** Pure rules of a capture, from what was heard or read to the draft the user confirms (US-LOG-9, US-LOG-10). */
object CaptureSession {
    /**
     * Heard text → a draft dated [today] plus its offset, or Not caught when no saveable amount
     * was heard (C1, C2, C25).
     */
    fun onHeard(
        heard: String,
        today: LocalDate,
    ): CaptureStep =
        when (val result = VoiceCaptureParser.parse(heard)) {
            is VoiceParseResult.NoAmount -> CaptureStep.NotCaught
            is VoiceParseResult.Draft ->
                CaptureStep.Draft(
                    draft = result.draft,
                    date = today.plus(DatePeriod(days = result.draft.dayOffset)),
                    fromReceipt = false,
                )
        }

    /**
     * Receipt text → a draft with Keep photo off, or Unreadable with the date found (else [today]) when no
     * saveable total was read (C5, C6). A date after [today] is read as today. [keepPhotoSupported] false
     * hides the switch (Android 9 and below).
     */
    fun onReceiptText(
        text: String,
        today: LocalDate,
        keepPhotoSupported: Boolean,
        monthFirst: Boolean = false,
    ): CaptureStep {
        val reading = ReceiptTextParser.parse(text, monthFirst)
        val date = reading.date?.takeIf { it <= today } ?: today
        val total = reading.totalCents?.takeIf { it.isSaveableAmount() } ?: return CaptureStep.Unreadable(date)
        return CaptureStep.Draft(
            draft =
                CaptureDraft(
                    amountCents = total,
                    categoryId = reading.categoryId,
                    dayOffset = today.daysUntil(date),
                    note = reading.merchant.orEmpty(),
                    heard = "",
                ),
            date = date,
            fromReceipt = true,
            merchant = reading.merchant,
            keepPhoto = if (keepPhotoSupported) false else null,
        )
    }

    /** **Split it** on a split offer; null when the draft offers no split. */
    fun splitPrefill(step: CaptureStep.Draft): SplitPrefill? =
        step.draft.splitPeople?.let { people -> SplitPrefill(step.draft.amountCents, people, step.draft.note) }

    /** The amount as the save form reads it: "12" or "12.50". */
    fun rawAmount(amountCents: Long): String {
        val whole = amountCents / SpokenNumbers.CENTS
        val cents = amountCents % SpokenNumbers.CENTS
        return if (cents == 0L) whole.toString() else "$whole.${cents.toString().padStart(2, '0')}"
    }
}
