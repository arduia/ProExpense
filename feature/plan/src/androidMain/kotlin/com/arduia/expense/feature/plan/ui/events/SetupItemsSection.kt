package com.arduia.expense.feature.plan.ui.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.preview.DraftPlanItem
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** REQ-PLN-1 E1 — Must-have and Nice-to-have items can be listed while the event is set up. */
@Composable
fun SetupItemsSection(
    items: List<DraftPlanItem>,
    symbol: String,
    onAdd: (mustHave: Boolean) -> Unit,
    onEdit: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(dimens.space16)) {
        SetupItemGroup(
            label = stringResource(R.string.plan_items_must_have),
            rows = items.withIndex().filter { it.value.mustHave },
            symbol = symbol,
            onAdd = { onAdd(true) },
            onEdit = onEdit,
        )
        SetupItemGroup(
            label = stringResource(R.string.plan_items_nice_to_have),
            rows = items.withIndex().filter { !it.value.mustHave },
            symbol = symbol,
            onAdd = { onAdd(false) },
            onEdit = onEdit,
        )
    }
}

@Composable
private fun SetupItemGroup(
    label: String,
    rows: List<IndexedValue<DraftPlanItem>>,
    symbol: String,
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        ProSectionHeader(label = label)
        if (rows.isNotEmpty()) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(ProExpenseTheme.shapes.card)
                        .border(BorderStroke(1.dp, colors.line), ProExpenseTheme.shapes.card)
                        .background(colors.surface),
            ) {
                rows.forEachIndexed { position, (index, item) ->
                    if (position > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .testTag(setupItemTag(index))
                                .proClickable(onClick = { onEdit(index) }, shape = RectangleShape)
                                .proListRowPadding(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                    ) {
                        Text(
                            text = item.title,
                            style = typography.bodySemiBold,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        costLabel(item.costRaw, symbol)?.let {
                            Text(text = it, style = typography.listAmount, color = colors.onSurface)
                        }
                    }
                }
            }
        }
        ProTextAction(
            text = stringResource(R.string.plan_items_add),
            onClick = onAdd,
            style = typography.bodyMedium,
            color = colors.primaryText,
            leading = {
                ProIcon(
                    glyph = ProIconGlyph.Plus,
                    contentDescription = null,
                    tint = colors.primaryText,
                    size = dimens.iconInline,
                )
            },
        )
    }
}

private fun costLabel(
    raw: String,
    symbol: String,
): String? =
    com.arduia.expense.domain.Amount
        .parseOrNull(raw)
        ?.valueInCents
        ?.takeIf { it > 0 }
        ?.let { AmountInput.formatMoney(it, symbol) }

fun setupItemTag(index: Int): String = "setupItem_$index"

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 520, showBackground = true)
@Composable
private fun SetupItemsSectionPreview() {
    ProExpenseTheme {
        Box(Modifier.padding(16.dp)) {
            SetupItemsSection(
                items =
                    listOf(
                        DraftPlanItem("Venue", "800"),
                        DraftPlanItem("Catering", "850"),
                        DraftPlanItem("Flowers", "200", mustHave = false),
                    ),
                symbol = "$",
                onAdd = {},
                onEdit = {},
            )
        }
    }
}
