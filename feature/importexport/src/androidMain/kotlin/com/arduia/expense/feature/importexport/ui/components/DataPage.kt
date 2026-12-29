package com.arduia.expense.feature.importexport.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import java.util.Locale

private val PageMaxWidth = 560.dp

/** A page about the user's data: what is on it scrolls, and what to do next is always in reach below. */
@Composable
internal fun DataPage(
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit = {},
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(ProExpenseTheme.colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        header()
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalFadingEdge(scroll)
                    .verticalScroll(scroll),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = PageMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = dimens.screenPadding, vertical = dimens.space18),
                verticalArrangement = Arrangement.spacedBy(dimens.space12),
                content = content,
            )
        }
        footer?.let {
            Column(
                modifier =
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = PageMaxWidth)
                        .fillMaxWidth()
                        .proToastFloor()
                        .padding(horizontal = dimens.screenPadding)
                        .padding(top = dimens.space12, bottom = dimens.space18),
                verticalArrangement = Arrangement.spacedBy(dimens.space10),
                content = it,
            )
        }
    }
}

/** The label of a group of cards. */
@Composable
internal fun PageLabel(text: String) {
    ProSectionHeader(
        label = text.uppercase(),
        labelColor = ProExpenseTheme.colors.primaryText,
        modifier = Modifier.padding(top = ProExpenseTheme.dimensions.space6).semantics { heading() },
    )
}

/** One card with a line between its [rows]. */
@Composable
internal fun RowsCard(
    rows: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
) {
    ProCard(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        Column {
            rows.forEachIndexed { index, row ->
                if (index > 0) ProItemDivider()
                row()
            }
        }
    }
}

/** What something is, one line about it, and what starts and ends the row. */
@Composable
internal fun InfoRow(
    title: String,
    modifier: Modifier = Modifier,
    line: String? = null,
    /** For what must not push the row apart, like an account. */
    isLineCut: Boolean = false,
    titleStyle: TextStyle = ProExpenseTheme.typography.bodySemiBold,
    isCompact: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    below: @Composable () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .padding(horizontal = dimens.space14, vertical = if (isCompact) dimens.space10 else dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, style = titleStyle, color = colors.onSurface)
            line?.let {
                Text(
                    text = it,
                    style = ProExpenseTheme.typography.caption,
                    color = colors.onSurfaceMuted,
                    maxLines = if (isLineCut) 1 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            below()
        }
        trailing?.invoke()
    }
}

/** Latin digits in every language, like all amounts in the app. */
internal fun amountText(amount: Int): String = "%,d".format(Locale.US, amount)

@Composable
internal fun AmountFigure(
    amount: Int,
    isAdded: Boolean = false,
) = RowFigure(if (isAdded) "+" + amountText(amount) else amountText(amount))

/** What ends a row: an amount, or a word in its place. */
@Composable
internal fun RowFigure(text: String) {
    Text(
        text = text,
        style = ProExpenseTheme.typography.monoFigure,
        color = ProExpenseTheme.colors.onSurfaceVariant,
    )
}

/** A button over the whole width; two lines rather than a cut word with large text. */
@Composable
internal fun PageButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ProButtonVariant = ProButtonVariant.Primary,
    size: ProButtonSize = ProButtonSize.Lg,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    ProButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        variant = variant,
        size = size,
        enabled = enabled,
        fillMaxWidth = true,
        leading = leading,
        maxLines = 2,
    )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 480)
@Composable
private fun DataPagePreview() {
    ProExpenseTheme {
        DataPage(
            header = { ProFlatHeader(title = "Data Import", eyebrow = "More", onBack = {}) },
            footer = { PageButton("Continue", onClick = {}) },
        ) {
            PageLabel("In this file")
            RowsCard(
                listOf(
                    { InfoRow("Expenses", trailing = { AmountFigure(1_412) }) },
                    { InfoRow("A file", line = "You choose where", leading = { ProGlyphTile(ProIconGlyph.Note) }) },
                ),
            )
        }
    }
}
