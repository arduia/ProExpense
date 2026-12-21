package com.arduia.expense.feature.plan.ui.groupcosts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.EventBudgetField
import com.arduia.expense.feature.plan.ui.EventFieldGroup
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFilterChip
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

data class GroupFriendOption(
    val key: String,
    val name: String,
)

@Composable
fun GroupFundSheetContent(
    people: List<GroupPersonUi>,
    selectedKey: String,
    amountRaw: String,
    onSelect: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dimens.space16),
    ) {
        EventFieldGroup(label = stringResource(R.string.group_who_puts_in)) {
            PeopleChips(people, selectedKey, onSelect)
        }
        EventFieldGroup(label = stringResource(R.string.group_amount_label)) {
            EventBudgetField(amountRaw, isError = false, onValueChange = onAmountChange)
        }
        Text(
            text = stringResource(R.string.group_fund_not_spending),
            style = ProExpenseTheme.typography.caption,
            color = colors.onSurfaceMuted,
        )
        ProButton(
            text = stringResource(R.string.group_add_fund_cta),
            onClick = onSave,
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            enabled = AmountInput.canProceed(amountRaw),
            modifier = Modifier.padding(top = dimens.space4),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeopleChips(
    people: List<GroupPersonUi>,
    selectedKey: String,
    onSelect: (String) -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val gap = Arrangement.spacedBy(dimens.space8)
    FlowRow(horizontalArrangement = gap, verticalArrangement = gap) {
        people.forEach { p ->
            ProFilterChip(label = p.name, active = p.key == selectedKey, onClick = { onSelect(p.key) })
        }
    }
}

private val previewPeople =
    listOf(
        GroupPersonUi("me", "You", isMe = true, holdsFund = true),
        GroupPersonUi("min", "Min"),
        GroupPersonUi("su", "Su"),
    )

@Preview(name = "Group add fund", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 380, showBackground = true)
@Composable
private fun GroupFundPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp)) { GroupFundSheetContent(previewPeople, "min", "50", {}, {}, {}) }
    }
}
