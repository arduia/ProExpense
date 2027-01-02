package com.arduia.expense.feature.importexport.ui

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.arduia.expense.data.DataAmounts
import com.arduia.expense.data.DataKind
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.components.amountText
import com.arduia.expense.ui.design.rememberDateRangeText
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import com.arduia.expense.shared.R as SharedR

@get:StringRes
internal val DataKind.title: Int
    get() =
        when (this) {
            DataKind.EXPENSES -> R.string.data_kind_expenses
            DataKind.REPEATING_BILLS -> R.string.data_kind_repeating_bills
            DataKind.PLANS -> R.string.data_kind_plans
            DataKind.LOANS -> R.string.data_kind_loans
            DataKind.SHARED_COSTS -> R.string.data_kind_shared_costs
        }

/** "2 events, 1 trip"; what there is none of is not named. Null when nothing is left to say. */
@Composable
internal fun amountsText(
    vararg amounts: Pair<Int, Int>,
    isSentence: Boolean = false,
): String? {
    val parts = amounts.filter { (_, amount) -> amount > 0 }.map { (text, amount) -> amountOf(text, amount) }
    if (parts.isEmpty()) return null
    val comma = stringResource(R.string.amount_join)
    if (!isSentence || parts.size == 1) return parts.joinToString(comma)
    return parts.dropLast(1).joinToString(comma) + stringResource(R.string.amount_join_last) + parts.last()
}

@Composable
internal fun amountOf(
    @PluralsRes text: Int,
    amount: Int,
): String = pluralStringResource(text, amount, amountText(amount))

private fun DataAmounts.plans() =
    arrayOf(R.plurals.amount_events to events, R.plurals.amount_trips to trips, R.plurals.amount_groups to groups)

private fun DataAmounts.sharedCosts() =
    arrayOf(
        R.plurals.amount_splits to splits,
        R.plurals.amount_paybacks to paybacks,
    )

/** "Pixel 7, Galaxy A54 and Redmi 12". */
@Composable
internal fun phonesText(phones: List<String>): String {
    if (phones.size < 2) return phones.joinToString()
    val comma = stringResource(R.string.amount_join)
    return phones.dropLast(1).joinToString(comma) + stringResource(R.string.amount_join_last) + phones.last()
}

@Composable
internal fun phonesText(
    @PluralsRes text: Int,
    phones: List<String>,
): String = pluralStringResource(text, phones.size, phonesText(phones))

/** The line of a choice. */
@Composable
internal fun DataAmounts.lineOf(kind: DataKind): String? =
    when (kind) {
        DataKind.EXPENSES -> stringResource(R.string.clear_and_searches, amountOf(R.plurals.amount_entries, this[kind]))
        DataKind.REPEATING_BILLS -> amountsText(R.plurals.amount_bills to this[kind])
        DataKind.PLANS -> amountsText(*plans())
        DataKind.LOANS -> amountsText(R.plurals.amount_loans to this[kind])
        DataKind.SHARED_COSTS -> amountsText(*sharedCosts())
    }

/** What the amount beside it does not say yet. */
@Composable
internal fun DataAmounts.detailOf(kind: DataKind): String? =
    when (kind) {
        DataKind.EXPENSES -> expenseDates()?.let { stringResource(R.string.clear_and_searches, it) }
        DataKind.PLANS -> amountsText(*plans())
        DataKind.SHARED_COSTS -> amountsText(*sharedCosts())
        DataKind.REPEATING_BILLS, DataKind.LOANS -> null
    }

@Composable
private fun DataAmounts.expenseDates(today: LocalDate? = null): String? {
    val days = listOfNotNull(firstExpenseAt, lastExpenseAt).map(::dayOf).distinct()
    if (days.isEmpty()) return null
    val dates = rememberDateRangeText(currentYear = days.last().year)
    val isThisYear = days.all { it.year == today?.year }
    val pattern = if (isThisYear) SharedR.string.date_range_pattern_day else SharedR.string.date_range_pattern_day_year
    return days.joinToString(" – ") { dates.format(it, pattern) }
}

private fun dayOf(epochMillis: Long): LocalDate =
    Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault()).date

private fun today(): LocalDate = dayOf(System.currentTimeMillis())

/** Every kind in [kinds] by name and amount. */
@Composable
internal fun DataAmounts.listOf(
    kinds: Set<DataKind>,
    isSentence: Boolean = false,
): String? {
    val all =
        arrayOf(
            DataKind.EXPENSES to (R.plurals.amount_expenses to this[DataKind.EXPENSES]),
            DataKind.REPEATING_BILLS to (R.plurals.amount_repeating_bills to this[DataKind.REPEATING_BILLS]),
            DataKind.PLANS to (R.plurals.amount_plans to this[DataKind.PLANS]),
            DataKind.LOANS to (R.plurals.amount_loans to this[DataKind.LOANS]),
            DataKind.SHARED_COSTS to (R.plurals.amount_splits to splits),
            DataKind.SHARED_COSTS to (R.plurals.amount_paybacks to paybacks),
        )
    return amountsText(*all.filter { it.first in kinds }.map { it.second }.toTypedArray(), isSentence = isSentence)
}

/** One kind with its amount, and when or who that was. */
data class AmountLine(
    val amount: String,
    val detail: String? = null,
)

/** Everything there is, one line for each kind, as it is asked about before two profiles become one. */
@Composable
fun DataAmounts.amountLines(friendNames: List<String> = emptyList()): List<AmountLine> =
    allAmounts().filter { (_, amount) -> amount > 0 }.map { (text, amount) ->
        val detail =
            when (text) {
                R.plurals.amount_expenses -> expenseDates(today())
                // Only when they are exactly these: a name must not stand beside the wrong amount.
                R.plurals.amount_friends -> friendNames.takeIf { it.size == amount }?.joinToString()
                else -> null
            }
        AmountLine(amountOf(text, amount), detail)
    }

/** "2 expenses, 1 loan"; null when there is nothing. */
@Composable
fun DataAmounts.inWords(isSentence: Boolean = false): String? = amountsText(*allAmounts().toTypedArray(), isSentence = isSentence)

private fun DataAmounts.allAmounts(): List<Pair<Int, Int>> =
    listOf(
        R.plurals.amount_expenses to this[DataKind.EXPENSES],
        R.plurals.amount_repeating_bills to this[DataKind.REPEATING_BILLS],
        R.plurals.amount_plans to this[DataKind.PLANS],
        R.plurals.amount_loans to this[DataKind.LOANS],
        R.plurals.amount_splits to splits,
        R.plurals.amount_paybacks to paybacks,
        R.plurals.amount_friends to friends,
        R.plurals.amount_categories to categories,
    )
