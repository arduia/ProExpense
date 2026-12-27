package com.arduia.expense.ui.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.CategoryColorPair
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * What kind of row this is — drives badge icon/tint and tap destination, independent of
 * [ProTransactionRowModel.categoryId] (a Split/Loan row still carries a category for
 * filter/report bucketing, but never renders its badge from it).
 */
enum class ProRowKind { EXPENSE, INCOME, SPLIT, LOAN_LENT, LOAN_OWED }

data class ProTransactionRowModel(
    val id: String,
    val categoryId: String,
    val note: String,
    val meta: String,
    val amount: String,
    /** True for an income record — [TransactionRow] renders the amount in the success/green tone. */
    val isIncome: Boolean = false,
    val tag: String? = null,
    /** Secondary line for the linked tag (e.g. its date range) shown on Journal Detail. */
    val tagSubtitle: String? = null,
    /** The record's actual note, pre-fallback — [note] substitutes a placeholder when blank. */
    val rawNote: String? = null,
    /** "Today · 12:44 AM" style label for Journal Detail — [meta] is category + time, not a date. */
    val detailDateTimeLabel: String? = null,
    /** Set when [tag] links to an event, so Journal Detail can navigate to that event's detail. */
    val linkedEventId: String? = null,
    /** Set when [tag] links to a loan, so Journal Detail can open it. */
    val linkedLoanId: String? = null,
    /** "$48.60" and "1 EUR = 1.08 USD" of a foreign entry, as recorded; Journal Detail only. */
    val homeAmountLabel: String? = null,
    val rateLabel: String? = null,
    /** "$4 · 8%", the tax inside the amount as recorded; Journal Detail only. */
    val taxLabel: String? = null,
    val rowKind: ProRowKind = if (isIncome) ProRowKind.INCOME else ProRowKind.EXPENSE,
    /** Split/loan id to navigate to when [rowKind] isn't a plain [ProRowKind.EXPENSE]/[ProRowKind.INCOME]. */
    val linkedId: String? = null,
    /** Renders a [ProRowKind.LOAN_OWED] amount in success/green instead of the default color —
     *  screen-specific (Home Recents wants this, Journal doesn't), so it's set by the caller
     *  rather than derived from [rowKind] alone. */
    val emphasizeOwedAsIncome: Boolean = false,
)

@Composable
fun TransactionRow(
    categoryId: String,
    note: String,
    meta: String,
    amount: String,
    modifier: Modifier = Modifier,
    isIncome: Boolean = false,
    tag: String? = null,
    showDivider: Boolean = true,
    fresh: Boolean = false,
    rowKind: ProRowKind = if (isIncome) ProRowKind.INCOME else ProRowKind.EXPENSE,
    emphasizeOwedAsIncome: Boolean = false,
    /** Spending that belongs to a plan: the badge takes the plans' orange. */
    planLinked: Boolean = false,
    /** Where a search matched in a given text; null outside search. */
    matchesIn: ((String) -> List<IntRange>)? = null,
    /** An arrow at the end, where tapping leaves for another screen. */
    leadsOn: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val pulse by animateColorAsState(
        targetValue = if (fresh) colors.primaryTint.copy(alpha = 0f) else Color.Transparent,
        animationSpec = tween(durationMillis = 1800),
        label = "transactionRowPulse",
    )
    val backgroundColor = if (fresh) colors.primaryTint else pulse

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (backgroundColor != Color.Transparent) {
                        Modifier.background(backgroundColor)
                    } else {
                        Modifier
                    },
                ).then(
                    if (onClick != null) {
                        Modifier.proClickable(
                            onClick = onClick,
                            shape = ProExpenseTheme.shapes.searchField,
                            interactionSource = interactionSource,
                        )
                    } else {
                        Modifier
                    },
                ).then(
                    if (showDivider) {
                        Modifier.drawBehind {
                            val stroke = 1.dp.toPx()
                            drawLine(
                                color = colors.lineSoft,
                                start = Offset(0f, size.height - stroke / 2f),
                                end = Offset(size.width, size.height - stroke / 2f),
                                strokeWidth = stroke,
                            )
                        }
                    } else {
                        Modifier
                    },
                ).padding(
                    horizontal = dimens.rowPaddingH,
                    vertical = dimens.rowPaddingV,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        val badgeOverride = rowKindBadgeOverride(rowKind, colors)
        LogCategoryBadge(
            categoryId = categoryId,
            overrideGlyph = badgeOverride?.first,
            overrideColors =
                badgeOverride?.second ?: CategoryColorPair(colors.tag, colors.tagTint).takeIf { planLinked },
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = note.ifBlank { meta.substringBefore(" ·") }.marked(matchesIn, colors.warningTint),
                style = typography.bodyMedium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space6),
            ) {
                Text(
                    text = meta.marked(matchesIn, colors.warningTint),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (tag != null) {
                    Text(
                        text = "·",
                        style = typography.caption,
                        color = colors.onSurfaceMuted,
                    )
                    ProIcon(
                        glyph = ProIconGlyph.At,
                        contentDescription = null,
                        tint = colors.tag,
                        size = dimens.iconTag,
                    )
                    Text(
                        text = tag,
                        style = typography.caption,
                        color = colors.tag,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        val amountColor =
            when (rowKind) {
                ProRowKind.INCOME -> colors.success
                ProRowKind.LOAN_OWED -> if (emphasizeOwedAsIncome) colors.success else colors.onSurface
                // Lent/Split use the default expense color here — the Loan Tracker tab is where
                // Lent/Owe get their own color treatment, not this feed.
                ProRowKind.SPLIT, ProRowKind.EXPENSE, ProRowKind.LOAN_LENT -> colors.onSurface
            }
        Text(
            text = (amountSignForRowKind(rowKind) + amount).marked(matchesIn, colors.warningTint),
            style = typography.listAmount,
            color = amountColor,
        )
        if (leadsOn) ProRowArrow()
    }
}

/** The arrow at the end of a row that opens something. */
@Composable
fun ProRowArrow() {
    ProIcon(
        glyph = ProIconGlyph.ChevronRight,
        contentDescription = null,
        tint = ProExpenseTheme.colors.onSurfaceMuted,
        size = ProExpenseTheme.dimensions.iconInline,
    )
}

private fun String.marked(
    matchesIn: ((String) -> List<IntRange>)?,
    color: Color,
): AnnotatedString =
    buildAnnotatedString {
        append(this@marked)
        matchesIn?.invoke(this@marked)?.forEach { addStyle(SpanStyle(background = color), it.first, it.last + 1) }
    }

// Loan/Split rows stay unsigned — they're not a +/- expense/income distinction, and the
// Loan Tracker tab (where Lent/Owe get their own color treatment) already shows them plain.
private fun amountSignForRowKind(rowKind: ProRowKind): String =
    when (rowKind) {
        ProRowKind.INCOME -> "+"
        ProRowKind.EXPENSE -> "-"
        ProRowKind.SPLIT, ProRowKind.LOAN_LENT, ProRowKind.LOAN_OWED -> ""
    }

@Composable
fun DayHeader(
    title: String,
    total: String,
    modifier: Modifier = Modifier,
    // Inset matches rows drawn inside the same column; zero aligns with a card edge instead.
    horizontalInset: Dp = ProExpenseTheme.dimensions.rowPaddingH,
    // Shown in green beside the total, never part of it (REQ-HIS-2 R3).
    income: String? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start = horizontalInset,
                    end = horizontalInset,
                    top = dimens.space12,
                    bottom = dimens.space6,
                ),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        Text(
            text = title,
            style = typography.sectionHead,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (income != null) {
            Text(
                text = "+$income",
                style = typography.monoFigure,
                color = colors.success,
            )
        }
        Text(
            text = total,
            style = typography.monoFigure,
            color = colors.onSurfaceMuted,
        )
    }
}

@Composable
fun DayGroup(
    title: String,
    total: String,
    transactions: List<ProTransactionRowModel>,
    modifier: Modifier = Modifier,
    freshRowId: String? = null,
    onRowClick: ((ProTransactionRowModel) -> Unit)? = null,
    cardWrapped: Boolean = true,
) {
    val dimens = ProExpenseTheme.dimensions

    val groupContent: @Composable () -> Unit = {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (cardWrapped) {
                            Modifier.padding(horizontal = dimens.space14, vertical = dimens.space6)
                        } else {
                            Modifier
                        },
                    ),
        ) {
            DayHeader(title = title, total = total)
            transactions.forEachIndexed { index, item ->
                TransactionRow(
                    categoryId = item.categoryId,
                    note = item.note,
                    meta = item.meta,
                    amount = item.amount,
                    isIncome = item.isIncome,
                    tag = item.tag,
                    fresh = item.id == freshRowId,
                    showDivider = index < transactions.lastIndex,
                    rowKind = item.rowKind,
                    emphasizeOwedAsIncome = item.emphasizeOwedAsIncome,
                    onClick = onRowClick?.let { click -> { click(item) } },
                )
            }
        }
    }

    if (cardWrapped) {
        ProCard(modifier = modifier, padding = 0.dp) {
            groupContent()
        }
    } else {
        Box(modifier = modifier) {
            groupContent()
        }
    }
}

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun DayGroupCardPreview() {
    ProExpenseTheme {
        DayGroup(
            title = "Today · May 25",
            total = "$42.00",
            transactions =
                listOf(
                    ProTransactionRowModel(
                        id = "1",
                        categoryId = "food",
                        note = "Lunch with M.",
                        meta = "Food · 12:30 PM",
                        amount = "$12.40",
                    ),
                    ProTransactionRowModel(
                        id = "2",
                        categoryId = "entertainment",
                        note = "Movie · Dune",
                        meta = "Entertainment · 08:10 PM",
                        amount = "$18.00",
                        tag = "Bali Trip",
                    ),
                ),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun DayGroupFlatPreview() {
    ProExpenseTheme {
        DayGroup(
            title = "Today · May 25",
            total = "$42.00",
            transactions =
                listOf(
                    ProTransactionRowModel(
                        id = "1",
                        categoryId = "food",
                        note = "Lunch with M.",
                        meta = "Food · 12:30 PM",
                        amount = "$12.40",
                    ),
                ),
            cardWrapped = false,
            modifier =
                Modifier
                    .padding(16.dp)
                    .background(ProExpenseTheme.colors.paper),
        )
    }
}

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun DayGroupMixedIncomeExpensePreview() {
    ProExpenseTheme {
        DayGroup(
            title = "Today · May 25",
            total = "$487.60",
            transactions =
                listOf(
                    ProTransactionRowModel(
                        id = "1",
                        categoryId = "salary",
                        note = "Paycheck",
                        meta = "Salary · 09:00 AM",
                        amount = "$500.00",
                        isIncome = true,
                    ),
                    ProTransactionRowModel(
                        id = "2",
                        categoryId = "food",
                        note = "Lunch with M.",
                        meta = "Food · 12:30 PM",
                        amount = "$12.40",
                    ),
                ),
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun DayGroupMixedRowKindsPreview() {
    ProExpenseTheme {
        DayGroup(
            title = "Today · May 25",
            total = "$12.40",
            transactions =
                listOf(
                    ProTransactionRowModel(
                        id = "1",
                        categoryId = "food",
                        note = "Lunch with M.",
                        meta = "Food · 12:30 PM",
                        amount = "$12.40",
                    ),
                    ProTransactionRowModel(
                        id = "2",
                        categoryId = "shopping",
                        note = "Split · Dinner",
                        meta = "Shared split · 07:20 PM",
                        amount = "$49.00",
                        rowKind = ProRowKind.SPLIT,
                        linkedId = "sc1",
                    ),
                    ProTransactionRowModel(
                        id = "3",
                        categoryId = "",
                        note = "Lent to John",
                        meta = "Lent · 03:10 PM",
                        amount = "$50.00",
                        rowKind = ProRowKind.LOAN_LENT,
                        linkedId = "d1",
                    ),
                    ProTransactionRowModel(
                        id = "4",
                        categoryId = "",
                        note = "Owe Priya",
                        meta = "Owe · 09:00 AM",
                        amount = "$25.00",
                        rowKind = ProRowKind.LOAN_OWED,
                        linkedId = "d2",
                    ),
                ),
            modifier = Modifier.padding(16.dp),
        )
    }
}
