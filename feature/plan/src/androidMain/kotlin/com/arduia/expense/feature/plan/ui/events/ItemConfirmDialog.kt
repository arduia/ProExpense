package com.arduia.expense.feature.plan.ui.events

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.node.Ref
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.EventBudgetField
import com.arduia.expense.feature.plan.ui.EventFieldGroup
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.categoryIcon
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

data class ItemConfirmUi(
    val title: String,
    // Null while the item has no cost of its own, so the amount is typed here.
    val amountLabel: String?,
    val categoryId: String,
    val categoryName: String,
    val saveExpense: Boolean = true,
    val amountRaw: String = "",
    val currencyCode: String = "USD",
    val needsRate: Boolean = false,
    val saving: Boolean = false,
    val failed: Boolean = false,
    val canConfirm: Boolean = true,
)

class ItemConfirmActions(
    val onSaveExpenseChange: (Boolean) -> Unit = {},
    val onAmountChange: (String) -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onDismiss: () -> Unit = {},
)

/** REQ-PLN-1 E14–E17 — asks before an item is ticked for good. Always mounted; a null [state] closes it. */
@Composable
fun ItemConfirmDialog(
    state: ItemConfirmUi?,
    actions: ItemConfirmActions,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    // The closing popup keeps what it showed while it fades out.
    val held = remember { Ref<ItemConfirmUi>() }
    if (state != null) held.value = state
    val shown = held.value ?: return
    ProAlertDialog(
        visible = state != null,
        icon = ProIconGlyph.Check,
        iconTint = colors.success,
        iconBackground = colors.successTint,
        title = stringResource(R.string.plan_item_confirm_title, shown.title),
        body = AnnotatedString(stringResource(R.string.plan_item_confirm_body)),
        confirmLabel = stringResource(R.string.plan_item_confirm_action),
        onConfirm = actions.onConfirm,
        dismissLabel = stringResource(R.string.event_actions_cancel),
        onDismiss = actions.onDismiss,
        modifier = modifier,
        confirmEnabled = shown.canConfirm,
        busy = shown.saving,
        errorMessage = if (shown.failed) stringResource(R.string.plan_item_confirm_failed) else null,
        dismissOnBack = true,
    ) {
        ItemConfirmContent(shown, actions)
    }
}

@Composable
private fun ItemConfirmContent(
    state: ItemConfirmUi,
    actions: ItemConfirmActions,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space16)) {
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(dimens.chipBorderWidth)
                    .background(ProExpenseTheme.colors.lineSoft),
            )
            SaveExpenseRow(state, actions.onSaveExpenseChange)
        }
        if (state.saveExpense) {
            if (state.amountLabel == null) {
                AmountPaidField(state, actions.onAmountChange)
            }
            ExpenseFacts(state)
        }
    }
}

@Composable
private fun SaveExpenseRow(
    state: ItemConfirmUi,
    onChange: (Boolean) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val hint =
        when {
            !state.saveExpense -> R.string.plan_item_confirm_off_hint
            state.needsRate -> R.string.plan_item_confirm_rate_hint
            else -> R.string.plan_item_confirm_on_hint
        }
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.buttonSm)
                .proSwitchRow(checked = state.saveExpense, onCheckedChange = onChange, enabled = !state.saving)
                .heightIn(min = dimens.touchTargetMin)
                .padding(vertical = dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space2)) {
            Text(
                text = stringResource(R.string.plan_item_confirm_switch),
                style = typography.bodySemiBold,
                color = colors.onSurface,
            )
            Text(text = stringResource(hint), style = typography.caption, color = colors.onSurfaceMuted)
        }
        // Dimmed, not disabled grey: a switch that is on must not look off while it saves.
        val alpha = if (state.saving) ProExpenseTheme.motion.disabledOpacity else 1f
        ProSwitch(checked = state.saveExpense, modifier = Modifier.alpha(alpha))
    }
}

@Composable
private fun AmountPaidField(
    state: ItemConfirmUi,
    onChange: (String) -> Unit,
) {
    val focus = rememberAutoFocusRequester()
    EventFieldGroup(label = stringResource(R.string.plan_item_confirm_amount_paid)) {
        EventBudgetField(
            rawValue = state.amountRaw,
            isError = false,
            onValueChange = onChange,
            symbol = CurrencyCatalog.symbolFor(state.currencyCode),
            code = state.currencyCode,
            modifier = Modifier.focusRequester(focus),
            readOnly = state.saving,
        )
    }
}

/** What the expense will hold. Read only: the item form is where these are changed. */
@Composable
private fun ExpenseFacts(state: ItemConfirmUi) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.searchField)
                .background(colors.paper)
                .padding(horizontal = dimens.space14, vertical = dimens.space12),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        state.amountLabel?.let {
            FactRow(stringResource(R.string.plan_item_confirm_amount)) {
                Text(text = it, style = typography.cardAmount, color = colors.onSurface)
            }
        }
        FactRow(stringResource(R.string.plan_item_category_label)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space6),
            ) {
                ProIcon(
                    glyph = categoryIcon(state.categoryId),
                    contentDescription = null,
                    tint = colors.category(state.categoryId).accent,
                    size = dimens.iconInline,
                )
                Text(text = state.categoryName, style = typography.bodyMedium, color = colors.onSurface)
            }
        }
        val change =
            if (state.amountLabel != null) {
                R.string.plan_item_confirm_change_these
            } else {
                R.string.plan_item_confirm_change_it
            }
        Text(text = stringResource(change), style = typography.caption, color = colors.onSurfaceMuted)
    }
}

/** Label left, value right; a value that does not fit beside its label moves under it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FactRow(
    label: String,
    value: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = ProExpenseTheme.typography.bodySemiBold,
            color = colors.onSurface,
            modifier = Modifier.padding(end = ProExpenseTheme.dimensions.space12),
        )
        value()
    }
}

val previewItemConfirm =
    ItemConfirmUi(title = "Cake", amountLabel = "$150", categoryId = "food", categoryName = "Food")

val previewItemConfirmAmount = previewItemConfirm.copy(amountLabel = null, canConfirm = false)

@Composable
private fun ConfirmPreview(state: ItemConfirmUi) {
    ProExpenseTheme { ItemConfirmDialog(state, ItemConfirmActions()) }
}

@Preview(name = "Confirm item — on", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ItemConfirmOnPreview() = ConfirmPreview(previewItemConfirm)

@Preview(name = "Confirm item — tick only", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ItemConfirmOffPreview() = ConfirmPreview(previewItemConfirm.copy(saveExpense = false))

@Preview(name = "Confirm item — no amount", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ItemConfirmAmountPreview() = ConfirmPreview(previewItemConfirmAmount)

@Preview(name = "Confirm item — amount typed", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ItemConfirmAmountTypedPreview() = ConfirmPreview(previewItemConfirmAmount.copy(amountRaw = "180", canConfirm = true))

@Preview(name = "Confirm item — saving", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ItemConfirmSavingPreview() = ConfirmPreview(previewItemConfirm.copy(saving = true, canConfirm = false))

@Preview(name = "Confirm item — failed", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ItemConfirmFailedPreview() = ConfirmPreview(previewItemConfirm.copy(failed = true))

@Preview(name = "Confirm item — no rate", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640)
@Composable
private fun ItemConfirmRatePreview() =
    ConfirmPreview(previewItemConfirm.copy(amountLabel = "฿4,500", currencyCode = "THB", needsRate = true))
