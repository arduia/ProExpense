package com.arduia.expense.feature.plan.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.domain.Amount
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.customSplitLeftCents
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFilterChip
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proOptionRowPadding
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

const val MAX_GROUP_PEOPLE_UI = 10
private const val SHEET_MAX_HEIGHT_DP = 780

data class GroupFriendOption(
    val key: String,
    val name: String,
)

data class GroupCreateForm(
    val name: String = "",
    val chosen: List<GroupFriendOption> = emptyList(),
    val addingName: String? = null,
    val fundRaws: Map<String, String> = emptyMap(),
    val limitRaw: String = "",
) {
    val canSave: Boolean get() = name.isNotBlank() && chosen.isNotEmpty()
    val fundTotalCents: Long
        get() = fundRaws.values.sumOf { rawCents(it) ?: 0L }
}

@Composable
fun PlanKindChooser(
    isTrip: Boolean,
    isGroup: Boolean,
    onEvent: () -> Unit,
    onTrip: () -> Unit,
    onGroup: (() -> Unit)?,
) {
    val dimens = ProExpenseTheme.dimensions
    EventFieldGroup(label = stringResource(R.string.plan_type_label)) {
        Row(horizontalArrangement = Arrangement.spacedBy(dimens.space8)) {
            ProButton(
                text = stringResource(R.string.plan_type_event),
                onClick = onEvent,
                variant = if (!isTrip && !isGroup) ProButtonVariant.Primary else ProButtonVariant.Secondary,
                size = ProButtonSize.Md,
            )
            ProButton(
                text = stringResource(R.string.plan_type_trip),
                onClick = onTrip,
                variant = if (isTrip) ProButtonVariant.Primary else ProButtonVariant.Secondary,
                size = ProButtonSize.Md,
            )
            if (onGroup != null) {
                ProButton(
                    text = stringResource(R.string.plan_type_group),
                    onClick = onGroup,
                    variant = if (isGroup) ProButtonVariant.Primary else ProButtonVariant.Secondary,
                    size = ProButtonSize.Md,
                )
            }
        }
    }
}

@Composable
private fun SheetScaffold(
    cta: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier = modifier.fillMaxWidth().heightIn(max = SHEET_MAX_HEIGHT_DP.dp),
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimens.space16),
        ) { content() }
        cta()
    }
}

@Composable
private fun SheetTextField(
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.lineStrong), shape)
                .background(colors.surface)
                .proOptionRowPadding(),
        textStyle = typography.body.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        singleLine = true,
        decorationBox = { inner ->
            if (value.isEmpty()) Text(text = placeholder, style = typography.body, color = colors.muted)
            inner()
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupCreateSheetContent(
    form: GroupCreateForm,
    suggestions: List<GroupFriendOption>,
    datesLabel: String,
    fundTotalLabel: String,
    kindChooser: @Composable () -> Unit,
    onNameChange: (String) -> Unit,
    onToggleFriend: (GroupFriendOption) -> Unit,
    onAddingChange: (String?) -> Unit,
    onFundChange: (key: String, raw: String) -> Unit,
    onLimitChange: (String) -> Unit,
    onPickDates: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val gap = dimens.space8
    val rowArrangement = Arrangement.spacedBy(dimens.space12)
    val you = stringResource(R.string.group_you)
    val everyone = suggestions + form.chosen.filter { c -> suggestions.none { it.key == c.key } }
    SheetScaffold(
        modifier = modifier,
        cta = {
            ProButton(
                text = stringResource(R.string.group_create_cta),
                onClick = onSave,
                variant = ProButtonVariant.Primary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                enabled = form.canSave,
            )
        },
    ) {
        kindChooser()
        EventFieldGroup(label = stringResource(R.string.group_name_label)) {
            val hint = stringResource(R.string.group_name_placeholder)
            SheetTextField(form.name, hint, { onNameChange(it.take(EVENT_NAME_MAX_UI)) })
        }
        EventFieldGroup(label = stringResource(R.string.group_friends_label)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(dimens.space8),
                verticalArrangement = Arrangement.spacedBy(dimens.space8),
            ) {
                ProFilterChip(label = you, active = true, onClick = {})
                everyone.forEach { f ->
                    val on = form.chosen.any { it.key == f.key }
                    ProFilterChip(label = f.name, active = on, onClick = { onToggleFriend(f) })
                }
                if (form.addingName == null && form.chosen.size < MAX_GROUP_PEOPLE_UI - 1) {
                    val newLabel = "+ " + stringResource(R.string.group_new_name)
                    ProFilterChip(label = newLabel, active = false, onClick = { onAddingChange("") })
                }
            }
            if (form.addingName != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(gap)) {
                    SheetTextField(
                        form.addingName,
                        stringResource(R.string.group_new_name_hint),
                        { onAddingChange(it.take(NAME_MAX_UI)) },
                        Modifier.weight(1f),
                    )
                    ProTextAction(
                        text = stringResource(R.string.group_add),
                        onClick = { onToggleFriend(GroupFriendOption(form.addingName.trim(), form.addingName.trim())) },
                        enabled = form.addingName.isNotBlank(),
                        style = typography.bodyMedium,
                        color = colors.primaryText,
                    )
                }
            }
        }
        if (form.chosen.isNotEmpty()) {
            EventFieldGroup(label = stringResource(R.string.group_fund_start_label)) {
                (listOf(GroupFriendOption("me", you)) + form.chosen).forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = rowArrangement) {
                        ProAvatar(initial = p.name.take(1).uppercase())
                        Text(
                            text = if (p.key == "me") stringResource(R.string.group_holds_fund, p.name) else p.name,
                            style = typography.bodyMedium,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Column(Modifier.weight(1f)) {
                            val raw = form.fundRaws[p.key].orEmpty()
                            EventBudgetField(raw, isError = false, onValueChange = { onFundChange(p.key, it) })
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.group_fund_total_note, fundTotalLabel),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        }
        EventFieldGroup(label = stringResource(R.string.group_limit_label)) {
            EventBudgetField(form.limitRaw, isError = false, onValueChange = onLimitChange)
        }
        EventFieldGroup(label = stringResource(R.string.event_dates_label)) {
            ProButton(
                text = datesLabel,
                onClick = onPickDates,
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Md,
            )
        }
        if (form.chosen.isEmpty()) {
            val need = stringResource(R.string.group_need_friend)
            Text(text = need, style = typography.caption, color = colors.onSurfaceMuted)
        }
    }
}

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
    SheetScaffold(
        modifier = modifier,
        cta = {
            ProButton(
                text = stringResource(R.string.group_add_fund_cta),
                onClick = onSave,
                variant = ProButtonVariant.Primary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                enabled = AmountInput.canProceed(amountRaw),
            )
        },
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

@Composable
fun GroupSettleSheetContent(
    owe: GroupOweUi,
    partRaw: String,
    onPartChange: (String) -> Unit,
    onSettleAll: () -> Unit,
    onSettlePart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    val partCents = rawCents(partRaw)
    SheetScaffold(
        modifier = modifier,
        cta = {
            ProButton(
                text = stringResource(R.string.group_settle_all, owe.amountLabel),
                onClick = onSettleAll,
                variant = ProButtonVariant.Primary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
            )
        },
    ) {
        Text(text = owe.line, style = typography.sheetTitle, color = colors.onSurface)
        val note = stringResource(R.string.group_settle_note)
        Text(text = note, style = typography.caption, color = colors.onSurfaceMuted)
        EventFieldGroup(label = stringResource(R.string.group_settle_part_label)) {
            EventBudgetField(partRaw, isError = false, onValueChange = onPartChange)
            ProButton(
                text = stringResource(R.string.group_settle_part),
                onClick = onSettlePart,
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Md,
                enabled = partCents != null && partCents > 0 && partCents <= owe.cents,
            )
        }
    }
}

@Composable
fun GroupExpenseSheetContent(
    people: List<GroupPersonUi>,
    title: String,
    amountRaw: String,
    payerKey: String,
    onTitleChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onPayerChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    customSplit: Boolean = false,
    shareRaws: Map<String, String> = emptyMap(),
    onCustomSplitChange: (Boolean) -> Unit = {},
    onShareChange: (key: String, raw: String) -> Unit = { _, _ -> },
    saveMyShare: Boolean = false,
    onSaveMyShareChange: (Boolean) -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shareCents = shareRaws.mapValues { (_, raw) -> Amount.parseOrNull(raw)?.valueInCents ?: 0L }
    val totalCents = Amount.parseOrNull(amountRaw)?.valueInCents ?: 0L
    val left = customSplitLeftCents(totalCents, shareCents, people.map { it.key })
    val splitOk = !customSplit || (totalCents > 0 && left == 0L)
    SheetScaffold(
        modifier = modifier,
        cta = {
            ProButton(
                text = stringResource(R.string.group_expense_save),
                onClick = onSave,
                variant = ProButtonVariant.Primary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                enabled = title.isNotBlank() && AmountInput.canProceed(amountRaw) && splitOk,
            )
        },
    ) {
        EventFieldGroup(label = stringResource(R.string.group_what_for)) {
            SheetTextField(title, stringResource(R.string.group_what_for_hint), { onTitleChange(it.take(NAME_MAX_UI)) })
        }
        EventFieldGroup(label = stringResource(R.string.group_amount_label)) {
            EventBudgetField(amountRaw, isError = false, onValueChange = onAmountChange)
        }
        EventFieldGroup(label = stringResource(R.string.group_paid_by)) {
            val fund = GroupPersonUi(FUND_PAYER_KEY, stringResource(R.string.group_paid_fund))
            PeopleChips(listOf(fund) + people, payerKey, onPayerChange)
        }
        EventFieldGroup(label = stringResource(R.string.group_split_label)) {
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.space8)) {
                ProFilterChip(
                    label = stringResource(R.string.group_split_equal_chip),
                    active = !customSplit,
                    onClick = { onCustomSplitChange(false) },
                )
                ProFilterChip(
                    label = stringResource(R.string.group_split_custom_chip),
                    active = customSplit,
                    onClick = { onCustomSplitChange(true) },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().proSwitchRow(saveMyShare, onSaveMyShareChange),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            Text(
                text = stringResource(R.string.group_save_share_journal),
                style = ProExpenseTheme.typography.body,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            ProSwitch(checked = saveMyShare)
        }
        if (!customSplit) {
            Text(
                text = stringResource(R.string.group_split_equal),
                style = ProExpenseTheme.typography.caption,
                color = colors.onSurfaceMuted,
            )
        } else {
            people.forEach { person ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.space12)) {
                    Text(
                        text = person.name,
                        style = ProExpenseTheme.typography.body,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Box(Modifier.width(132.dp)) {
                        EventBudgetField(
                            rawValue = shareRaws[person.key].orEmpty(),
                            isError = false,
                            onValueChange = { onShareChange(person.key, it) },
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.group_split_left, AmountInput.formatMoneySigned(left, "$")),
                style = ProExpenseTheme.typography.caption,
                color = if (left == 0L) colors.success else colors.onSurfaceMuted,
            )
        }
    }
}

@Composable
fun GroupEditSheetContent(
    people: List<GroupPersonUi>,
    addingName: String,
    blockedMessage: String?,
    onAddingChange: (String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (GroupPersonUi) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    SheetScaffold(
        modifier = modifier,
        cta = {
            ProButton(
                text = stringResource(R.string.group_add),
                onClick = onAdd,
                variant = ProButtonVariant.Primary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                enabled = addingName.isNotBlank() && people.size < MAX_GROUP_PEOPLE_UI,
            )
        },
    ) {
        EventFieldGroup(label = stringResource(R.string.group_friends_label)) {
            people.forEach { p ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = dimens.touchTargetMin),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                ) {
                    ProAvatar(initial = p.name.take(1).uppercase())
                    val name = p.name
                    Text(name, style = typography.bodyMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
                    if (!p.isMe) {
                        ProTextAction(
                            text = stringResource(R.string.group_remove),
                            onClick = { onRemove(p) },
                            style = typography.bodyMedium,
                            color = colors.danger,
                        )
                    }
                }
            }
            blockedMessage?.let { EventFieldError(message = it) }
        }
        EventFieldGroup(label = stringResource(R.string.group_add_friend)) {
            val hint = stringResource(R.string.group_new_name_hint)
            SheetTextField(addingName, hint, { onAddingChange(it.take(NAME_MAX_UI)) })
        }
    }
}

private fun rawCents(raw: String): Long? =
    com.arduia.expense.domain.Amount
        .parseOrNull(raw)
        ?.valueInCents

const val FUND_PAYER_KEY = "fund"
private const val EVENT_NAME_MAX_UI = 40
private const val NAME_MAX_UI = 30

private val previewNames = listOf("min" to "Min", "su" to "Su", "aye" to "Aye")

private val previewPeople =
    listOf(
        GroupPersonUi("me", "You", isMe = true, holdsFund = true),
        GroupPersonUi("min", "Min"),
        GroupPersonUi("su", "Su"),
    )

@Preview(name = "Group create sheet", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 640, showBackground = true)
@Composable
private fun GroupCreatePreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp)) {
            GroupCreateSheetContent(
                form =
                    GroupCreateForm(
                        name = "Penang weekend",
                        chosen = listOf(GroupFriendOption("min", "Min"), GroupFriendOption("su", "Su")),
                        fundRaws = mapOf("me" to "100", "min" to "100", "su" to "100"),
                        limitRaw = "120",
                    ),
                suggestions = previewNames.map { GroupFriendOption(it.first, it.second) },
                datesLabel = "Jun 06 – Jun 08",
                fundTotalLabel = "$300",
                kindChooser = { PlanKindChooser(false, true, {}, {}, {}) },
                onNameChange = {},
                onToggleFriend = {},
                onAddingChange = {},
                onFundChange = { _, _ -> },
                onLimitChange = {},
                onPickDates = {},
                onSave = {},
            )
        }
    }
}

@Preview(name = "Group add expense", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 480, showBackground = true)
@Composable
private fun GroupExpensePreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp)) {
            GroupExpenseSheetContent(previewPeople, "Seafood dinner", "150", FUND_PAYER_KEY, {}, {}, {}, {})
        }
    }
}

@Preview(name = "Group settle sheet", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 420, showBackground = true)
@Composable
private fun GroupSettlePreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp)) {
            GroupSettleSheetContent(previewGroupDetail.owes.first(), "", {}, {}, {})
        }
    }
}

@Preview(name = "Group add fund", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 380, showBackground = true)
@Composable
private fun GroupFundPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp)) { GroupFundSheetContent(previewPeople, "min", "50", {}, {}, {}) }
    }
}

@Preview(name = "Group edit sheet", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 460, showBackground = true)
@Composable
private fun GroupEditPreview() {
    ProExpenseTheme {
        Column(Modifier.padding(16.dp)) {
            GroupEditSheetContent(previewPeople, "Aye", "Can't remove Min — in an expense.", {}, {}, {})
        }
    }
}
