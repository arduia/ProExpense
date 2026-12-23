package com.arduia.expense.feature.history.entry

import com.arduia.expense.domain.Category
import com.arduia.expense.domain.Debt
import com.arduia.expense.domain.DebtDirection
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.RecordKind
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SPLIT_ROW_SUBTITLE_TYPE
import com.arduia.expense.domain.SharedCost
import com.arduia.expense.domain.debtRowSubtitleType
import com.arduia.expense.domain.debtRowTitle
import com.arduia.expense.domain.kind
import com.arduia.expense.domain.linkedRowId
import com.arduia.expense.domain.splitRowTitle
import com.arduia.expense.domain.tagLabel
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
    val debtNames: Map<String, String>,
    val sharedCostNames: Map<String, String>,
    val eventSubtitles: Map<String, String>,
    val debtSubtitles: Map<String, String>,
    val categoryNames: Map<String, String>,
)

internal fun journalLinkLabels(
    categories: List<Category>,
    events: List<Plan>,
    debts: List<Debt> = emptyList(),
    sharedCosts: List<SharedCost> = emptyList(),
) = JournalLinkLabels(
    eventNames = events.associate { it.id.value to it.name },
    debtNames = debts.associate { it.id.value to it.personName },
    sharedCostNames = sharedCosts.associate { it.id.value to it.title },
    eventSubtitles = events.associate { it.id.value to it.datesLabel() },
    debtSubtitles =
        debts.associate {
            it.id.value to AmountInput.formatMoney(it.money.amount.valueInCents, currencySymbol(it.money.currency.code))
        },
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
        RecordKind.DEBT_LENT -> ProRowKind.DEBT_LENT
        RecordKind.DEBT_OWED -> ProRowKind.DEBT_OWED
    }

internal fun FinanceRecord.toRowModel(linkLabels: JournalLinkLabels): ProTransactionRowModel {
    val rowKind = kind().toProRowKind()
    val linkedId = linkedRowId()
    // The row's own badge/note already convey "this is a split/debt" — an "@ tag" chip repeating
    // the same title underneath would be redundant (unlike a plain expense manually tagged to an
    // event/debt, where the tag is genuinely secondary context).
    val suppressTag = rowKind == ProRowKind.SPLIT || rowKind == ProRowKind.DEBT_LENT || rowKind == ProRowKind.DEBT_OWED
    val tagLabel =
        if (suppressTag) {
            null
        } else {
            link.tagLabel(linkLabels.eventNames, linkLabels.debtNames, linkLabels.sharedCostNames)
        }
    val tagSubtitleLabel =
        if (suppressTag) {
            null
        } else {
            link.tagLabel(linkLabels.eventSubtitles, linkLabels.debtSubtitles, emptyMap())
        }
    val timeLabel = PlatformDateFormatter.timeLabel(recordedAtEpochMillis)
    val (rowNote, rowMeta) =
        when (rowKind) {
            ProRowKind.SPLIT ->
                splitRowTitle(linkedId?.let { linkLabels.sharedCostNames[it] }) to
                    "$SPLIT_ROW_SUBTITLE_TYPE · $timeLabel"
            ProRowKind.DEBT_LENT, ProRowKind.DEBT_OWED -> {
                val isLent = rowKind == ProRowKind.DEBT_LENT
                val personName = linkedId?.let { linkLabels.debtNames[it] }.orEmpty()
                debtRowTitle(personName, isLent) to "${debtRowSubtitleType(isLent)} · $timeLabel"
            }
            ProRowKind.EXPENSE, ProRowKind.INCOME -> {
                val categoryLabel = resolveCategoryLabel(categoryId.value, linkLabels.categoryNames)
                note?.trim().orEmpty().ifEmpty { categoryLabel } to "$categoryLabel · $timeLabel"
            }
        }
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
        detailDateTimeLabel =
            "${PlatformDateFormatter.dayLabel(recordedAtEpochMillis)} · " +
                PlatformDateFormatter.timeLabel(recordedAtEpochMillis),
        linkedEventId = (link as? RecordLink.ToPlan)?.planId?.value,
        rowKind = rowKind,
        linkedId = linkedId,
    )
}

internal fun Debt.toDebtRowModel(): ProTransactionRowModel {
    val isLent = direction == DebtDirection.OWED_TO_ME
    val rowKind = if (isLent) ProRowKind.DEBT_LENT else ProRowKind.DEBT_OWED
    return ProTransactionRowModel(
        id = id.value,
        categoryId = "",
        note = debtRowTitle(personName, isLent),
        meta = "${debtRowSubtitleType(isLent)} · ${PlatformDateFormatter.timeLabel(recordedAtEpochMillis)}",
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
