package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * A card with an eyebrow title row and a hairline under it, holding edge-to-edge rows — the Home
 * Due card (REQ-PRD-1 R5) and, in phase C, the People card.
 */
@Composable
fun ProSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    ProCard(modifier = modifier.fillMaxWidth(), padding = 0.dp) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = dimens.cardPadding, vertical = dimens.space14),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space12),
            ) {
                Text(
                    text = title.uppercase(),
                    style = ProExpenseTheme.typography.eyebrow,
                    color = colors.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                trailing?.invoke()
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
            content()
        }
    }
}

@Preview(name = "Section card", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun SectionCardPreview() {
    ProExpenseTheme {
        ProSectionCard(
            title = "Due",
            modifier = Modifier.padding(16.dp),
            trailing = { ProSectionHeaderCount("2 bills") },
        ) {
            Column(modifier = Modifier.padding(horizontal = ProExpenseTheme.dimensions.space6)) {
                TransactionRow(
                    categoryId = "home",
                    note = "Rent",
                    meta = "Repeats monthly · due today",
                    amount = "$650.00",
                )
                TransactionRow(
                    categoryId = "subscription",
                    note = "Streaming",
                    meta = "Repeats monthly · Dec 12",
                    amount = "$9.99",
                    showDivider = false,
                )
            }
        }
    }
}
