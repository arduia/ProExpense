package com.arduia.expense.feature.logging.ui

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.ui.design.TagLinkKind

/** Keeps an unsaved entry when Add expense leaves composition (covered on the back stack, rotation). */
internal val ExpenseEntryStateSaver: Saver<ExpenseEntryState, Any> =
    listSaver(
        save = { state ->
            listOf(
                state.rawAmount,
                state.selectedCategoryId,
                state.note,
                state.recordedAtEpochMillis,
                state.dateLabel,
                state.timeLabel,
                state.linkedTagId,
                state.linkedTagKind?.name,
                state.linkedTagLabel,
                state.showZeroValidation,
                state.showTagSheet,
                state.currencyCode,
                state.homeCurrencyCode,
                state.exchangeRateRaw,
                state.showCurrencySheet,
                state.type.name,
                state.includeInExpenseList,
                state.tax?.amount?.valueInCents,
                state.tax?.percent?.basisPoints,
                state.removedTax?.amount?.valueInCents,
                state.removedTax?.percent?.basisPoints,
                state.recordId,
            )
        },
        restore = { values -> restoreEntryState(values) },
    )

@Suppress("MagicNumber")
private fun restoreEntryState(values: List<Any?>): ExpenseEntryState =
    ExpenseEntryState(
        rawAmount = values[0] as String,
        selectedCategoryId = values[1] as String,
        note = values[2] as String,
        recordedAtEpochMillis = values[3] as Long,
        dateLabel = values[4] as String,
        timeLabel = values[5] as String,
        linkedTagId = values[6] as String?,
        linkedTagKind = (values[7] as String?)?.let(TagLinkKind::valueOf),
        linkedTagLabel = values[8] as String?,
        showZeroValidation = values[9] as Boolean,
        showTagSheet = values[10] as Boolean,
        currencyCode = values[11] as String,
        homeCurrencyCode = values[12] as String,
        exchangeRateRaw = values[13] as String,
        showCurrencySheet = values[14] as Boolean,
        type = RecordType.valueOf(values[15] as String),
        includeInExpenseList = values.getOrNull(16) as Boolean? ?: true,
        tax = restoreTax(values.getOrNull(17) as Long?, values.getOrNull(18) as Int?),
        removedTax = restoreTax(values.getOrNull(19) as Long?, values.getOrNull(20) as Int?),
        recordId = values.getOrNull(21) as String?,
    )

private fun restoreTax(
    cents: Long?,
    basisPoints: Int?,
): IncludedTax? = cents?.let { IncludedTax(Amount(it), basisPoints?.let(::TaxPercent)) }
