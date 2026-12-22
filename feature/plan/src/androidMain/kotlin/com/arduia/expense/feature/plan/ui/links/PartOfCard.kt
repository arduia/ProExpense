package com.arduia.expense.feature.plan.ui.links

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.ui.design.PlanTypeTile
import com.arduia.expense.ui.design.ProBar
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proListRowPadding
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The plan an expense belongs to, as shown on the expense (REQ-PLN-5 R14). */
data class PartOfUi(
    val planId: String,
    val planName: String,
    val kind: PlanKind,
    val caption: String,
    /** Spent against the limit; null when the plan has none. */
    val fraction: Float? = null,
    val over: Boolean = false,
    /** Group plans only: whether the fund paid this expense. */
    val fund: PartOfFundUi? = null,
    /** The expense pays for a plan item, so its amount and note stay as recorded. */
    val paysForItem: Boolean = false,
)

data class PartOfFundUi(
    val paid: Boolean,
    val caption: String,
    val enabled: Boolean = true,
)

@Composable
fun PartOfCard(
    state: PartOfUi,
    onOpen: (planId: String) -> Unit,
    onSetPaidFromFund: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space10)) {
        Text(
            text = stringResource(R.string.plan_part_of),
            style = typography.sectionHead,
            color = colors.onSurface,
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .background(colors.surface),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .proClickable(onClick = { onOpen(state.planId) }, shape = shape)
                    .proListRowPadding(),
                verticalArrangement = Arrangement.spacedBy(dimens.space12),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                ) {
                    PlanTypeTile(glyph = state.kind.glyph)
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = state.planName,
                            style = typography.bodySemiBold,
                            color = colors.onSurface,
                            maxLines = 2,
                        )
                        Text(text = state.caption, style = typography.caption, color = colors.onSurfaceMuted)
                    }
                    ProIcon(
                        ProIconGlyph.ChevronRight,
                        contentDescription = null,
                        tint = colors.muted,
                        size = dimens.iconInline,
                    )
                }
                state.fraction?.let { ProBar(fraction = it, fill = if (state.over) colors.danger else colors.primary) }
            }
            state.fund?.let { fund ->
                Column(Modifier.fillMaxWidth().padding(horizontal = dimens.space12)) {
                    androidx.compose.material3.HorizontalDivider(color = colors.lineSoft)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .proSwitchRow(checked = fund.paid, onCheckedChange = onSetPaidFromFund, enabled = fund.enabled)
                        .proListRowPadding(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.plan_paid_from_fund),
                            style = typography.bodySemiBold,
                            color = colors.onSurface,
                        )
                        Text(text = fund.caption, style = typography.caption, color = colors.onSurfaceMuted)
                    }
                    ProSwitch(checked = fund.paid, enabled = fund.enabled)
                }
            }
        }
        if (state.paysForItem) {
            Text(
                text = stringResource(R.string.plan_item_locked_note),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
    }
}

internal val previewPartOfEvent =
    PartOfUi("e", "John's wedding", PlanKind.Event, "Pays for Catering · $360 left", 0.82f, paysForItem = true)
internal val previewPartOfGroup =
    PartOfUi(
        "g",
        "Penang weekend",
        PlanKind.Group,
        "$1,820 left of the group budget",
        0.09f,
        fund = PartOfFundUi(paid = true, caption = "$150 left in the fund"),
    )

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun PartOfEventPreview() {
    ProExpenseTheme {
        PartOfCard(
            previewPartOfEvent,
            {},
            {},
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
        )
    }
}

@Preview(showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun PartOfGroupPreview() {
    ProExpenseTheme {
        PartOfCard(
            previewPartOfGroup,
            {},
            {},
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
        )
    }
}
