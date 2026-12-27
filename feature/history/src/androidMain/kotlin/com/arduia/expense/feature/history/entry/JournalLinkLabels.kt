package com.arduia.expense.feature.history.entry

import com.arduia.expense.domain.Category
import com.arduia.expense.domain.ExchangeRate
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.IncludedTax
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.LoanDirection
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.RecordKind
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SPLIT_ROW_SUBTITLE_TYPE
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.kind
import com.arduia.expense.domain.linkedRowId
import com.arduia.expense.domain.loanRowSubtitleType
import com.arduia.expense.domain.loanRowTitle
import com.arduia.expense.domain.splitRowTitle
import com.arduia.expense.domain.tagLabel
import com.arduia.expense.shared.currentEpochMillis
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.ProTransactionRowModel
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.resolveCategoryLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn

/** Bundles the tag-label lookup maps so they cost one parameter, not six, in call sites below. */
internal data class JournalLinkLabels(
    val eventNames: Map<String, String>,
    val loanNames: Map<String, String>,
    val sharedCostNames: Map<String, String>,
    val eventSubtitles: Map<String, String>,
    val loanSubtitles: Map<String, String>,
    val categoryNames: Map<String, String>,
)

internal fun journalLinkLabels(
    categories: List<Category>,
    events: List<Plan>,
    loans: List<Loan> = emptyList(),
    sharedCosts: List<SharedCost> = emptyList(),
) = JournalLinkLabels(
    eventNames = events.associate { it.id.value to it.name },
    loanNames = loans.associate { it.id.value to it.personName },
    sharedCostNames = sharedCosts.associate { it.id.value to it.title },
    eventSubtitles = events.associate { it.id.value to it.datesLabel() },
    loanSubtitles =
        loans.associate { it.id.value to PlatformDateFormatter.shortDateLabel(it.recordedAtEpochMillis) },
    categoryNames = categories.associate { it.id.value to it.name },
)

/** Secondary line of the linked plan on an entry's own screen (US-HIS-5). */
private fun Plan.datesLabel(): String {
    val start = startDate?.let(::planDateMillis)
    val end = endDate?.let(::planDateMillis)
    if (start == null || end == null) return ""
    return PlatformDateFormatter.shortDateLabel(start) + " - " + PlatformDateFormatter.shortDateLabel(end)
}

private fun RecordKind.toProRowKind(): ProRowKind =
    when (this) {
        RecordKind.EXPENSE -> ProRowKind.EXPENSE
        RecordKind.INCOME -> ProRowKind.INCOME
        RecordKind.SPLIT -> ProRowKind.SPLIT
        RecordKind.LOAN_LENT -> ProRowKind.LOAN_LENT
        RecordKind.LOAN_OWED -> ProRowKind.LOAN_OWED
    }

internal fun FinanceRecord.toRowModel(linkLabels: JournalLinkLabels): ProTransactionRowModel {
    val rowKind = kind().toProRowKind()
    val linkedId = linkedRowId()
    // The row's own badge/note already convey "this is a split/loan" — an "@ tag" chip repeating
    // the same title underneath would be redundant (unlike a plain expense manually tagged to an
    // event/loan, where the tag is genuinely secondary context).
    val suppressTag = rowKind == ProRowKind.SPLIT || rowKind == ProRowKind.LOAN_LENT || rowKind == ProRowKind.LOAN_OWED
    val tagLabel =
        if (suppressTag) {
            null
        } else {
            link.tagLabel(linkLabels.eventNames, linkLabels.loanNames, linkLabels.sharedCostNames)
        }
    val tagSubtitleLabel =
        if (suppressTag) {
            null
        } else {
            link.tagLabel(linkLabels.eventSubtitles, linkLabels.loanSubtitles, emptyMap())
        }
    val timeLabel = PlatformDateFormatter.timeLabel(recordedAtEpochMillis)
    val (rowNote, rowMeta) =
        when (rowKind) {
            ProRowKind.SPLIT ->
                splitRowTitle(linkedId?.let { linkLabels.sharedCostNames[it] }) to
                    "$SPLIT_ROW_SUBTITLE_TYPE · $timeLabel"
            ProRowKind.LOAN_LENT, ProRowKind.LOAN_OWED -> {
                val isLent = rowKind == ProRowKind.LOAN_LENT
                val personName = linkedId?.let { linkLabels.loanNames[it] }.orEmpty()
                loanRowTitle(personName, isLent) to "${loanRowSubtitleType(isLent)} · $timeLabel"
            }
            ProRowKind.EXPENSE, ProRowKind.INCOME -> {
                val categoryLabel = resolveCategoryLabel(categoryId.value, linkLabels.categoryNames)
                note?.trim().orEmpty().ifEmpty { categoryLabel } to "$categoryLabel · $timeLabel"
            }
        }
    val rate = ExchangeRate.between(money, homeCurrencyMoney)
    return ProTransactionRowModel(
        id = id.value,
        categoryId = categoryId.value,
        note = rowNote,
        meta = rowMeta,
        amount = AmountInput.formatMoney(money.amount.valueInCents, currencySymbol(money.currency.code)),
        isIncome = type == RecordType.INCOME,
        tag = tagLabel,
        tagSubtitle = tagSubtitleLabel,
        rawNote = note?.trim(),
        detailDateTimeLabel = "${detailDayLabel(recordedAtEpochMillis)} · $timeLabel",
        linkedEventId = (link as? RecordLink.ToPlan)?.planId?.value,
        linkedLoanId = (link as? RecordLink.ToLoan)?.loanId?.value,
        homeAmountLabel =
            rate?.let {
                AmountInput.formatMoney(
                    homeCurrencyMoney.amount.valueInCents,
                    currencySymbol(homeCurrencyMoney.currency.code),
                )
            },
        rateLabel =
            rate?.let { "1 ${money.currency.code} = ${it.toDisplayString()} ${homeCurrencyMoney.currency.code}" },
        taxLabel = tax?.label(money.currency.code),
        rowKind = rowKind,
        linkedId = linkedId,
    )
}

private fun IncludedTax.label(currencyCode: String): String {
    val figure = AmountInput.formatMoney(amount.valueInCents, currencySymbol(currencyCode))
    return percent?.let { "$figure · $it%" } ?: figure
}

/** The list's day, with its year when that is not the current one (REQ-HIS-3 R15). */
private fun detailDayLabel(epochMillis: Long): String {
    val day = PlatformDateFormatter.dayLabel(epochMillis)
    val thisYear = PlatformDateFormatter.yearOf(currentEpochMillis())
    if (PlatformDateFormatter.yearOf(epochMillis) == thisYear) return day
    return day.replace(
        PlatformDateFormatter.shortDateLabel(epochMillis),
        PlatformDateFormatter.shortDateLabel(epochMillis, withYear = true),
    )
}

internal fun Loan.toLoanRowModel(): ProTransactionRowModel {
    val isLent = direction == LoanDirection.OWED_TO_ME
    val rowKind = if (isLent) ProRowKind.LOAN_LENT else ProRowKind.LOAN_OWED
    return ProTransactionRowModel(
        id = id.value,
        categoryId = "",
        note = loanRowTitle(personName, isLent),
        meta = "${loanRowSubtitleType(isLent)} · ${PlatformDateFormatter.timeLabel(recordedAtEpochMillis)}",
        amount = AmountInput.formatMoney(money.amount.valueInCents, currencySymbol(money.currency.code)),
        rawNote = note,
        detailDateTimeLabel =
            "${PlatformDateFormatter.dayLabel(recordedAtEpochMillis)} · " +
                PlatformDateFormatter.timeLabel(recordedAtEpochMillis),
        rowKind = rowKind,
        linkedId = id.value,
    )
}

private fun planDateMillis(iso: String): Long = LocalDate.parse(iso).atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()
