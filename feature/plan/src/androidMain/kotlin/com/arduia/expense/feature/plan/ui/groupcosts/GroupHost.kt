package com.arduia.expense.feature.plan.ui.groupcosts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProBottomSheetHost

data class GroupCreateRequest(
    val name: String,
    val friends: List<GroupFriendOption>,
    val fundRaws: Map<String, String>,
    val limitRaw: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long,
)

/** Everything the Group screens ask of the caller; each runs a use case and the screen updates from state. */
data class GroupActions(
    val suggestions: List<GroupFriendOption> = emptyList(),
    val onCreate: (GroupCreateRequest, onCreated: (planId: String) -> Unit) -> Unit = { _, _ -> },
    val onAddFund: (planId: String, personKey: String, amountRaw: String) -> Unit = { _, _, _ -> },
    val onSettle: (planId: String, owe: GroupOweUi, cents: Long, onSettled: (settlementId: String) -> Unit) -> Unit =
        { _, _, _, _ -> },
    val onUndoSettle: (planId: String, settlementId: String) -> Unit = { _, _ -> },
    val onAddExpense: (
        planId: String,
        title: String,
        amountRaw: String,
        payerKey: String,
        shares: Map<String, String>?,
        saveMyShare: Boolean,
    ) -> Unit = { _, _, _, _, _, _ -> },
    val onAddFriend: (planId: String, name: String) -> Unit = { _, _ -> },
    val onRemoveFriend: (planId: String, key: String) -> Unit = { _, _ -> },
)

class GroupSheetState {
    var fund by mutableStateOf(false)
    var fundKey by mutableStateOf("me")
    var fundRaw by mutableStateOf("")
    var settle by mutableStateOf<GroupOweUi?>(null)
    var partRaw by mutableStateOf("")
    var expense by mutableStateOf(false)
    var expenseTitle by mutableStateOf("")
    var expenseRaw by mutableStateOf("")
    var expensePayer by mutableStateOf(FUND_PAYER_KEY)
    var expenseSaveShare by mutableStateOf(false)
    var expenseCustom by mutableStateOf(false)
    var expenseShares by mutableStateOf(emptyMap<String, String>())
    var edit by mutableStateOf(false)
    var addingName by mutableStateOf("")
    var blocked by mutableStateOf<String?>(null)
}

@Composable
fun rememberGroupSheetState(): GroupSheetState = remember { GroupSheetState() }

/** The create form of a Group cost inside the shared "New plan" sheet. */
@Composable
internal fun GroupCreateContent(
    form: EventCreateFormState,
    groupForm: GroupCreateForm,
    suggestions: List<GroupFriendOption>,
    kindChooser: @Composable () -> Unit,
    onGroupForm: (GroupCreateForm) -> Unit,
    onPickDates: () -> Unit,
    onCreate: (GroupCreateRequest) -> Unit,
) {
    GroupCreateSheetContent(
        form = groupForm,
        suggestions = suggestions,
        datesLabel = "${form.startLabel} – ${form.endLabel}",
        fundTotalLabel = AmountInput.formatMoney(groupForm.fundTotalCents, "$"),
        kindChooser = kindChooser,
        onNameChange = { onGroupForm(groupForm.copy(name = it)) },
        onToggleFriend = { f ->
            val has = groupForm.chosen.any { it.key == f.key }
            val next = if (has) groupForm.chosen.filter { it.key != f.key } else groupForm.chosen + f
            onGroupForm(groupForm.copy(chosen = next, addingName = null))
        },
        onAddingChange = { onGroupForm(groupForm.copy(addingName = it)) },
        onFundChange = { key, raw -> onGroupForm(groupForm.copy(fundRaws = groupForm.fundRaws + (key to raw))) },
        onLimitChange = { onGroupForm(groupForm.copy(limitRaw = it)) },
        onPickDates = onPickDates,
        onSave = {
            onCreate(
                GroupCreateRequest(
                    groupForm.name.trim(),
                    groupForm.chosen,
                    groupForm.fundRaws,
                    groupForm.limitRaw,
                    form.startEpochMillis,
                    form.endEpochMillis,
                ),
            )
        },
    )
}

/** Add to fund, Settle, Add shared expense and Edit sheets of the selected Group cost. */
@Composable
internal fun GroupSheetsHost(
    planId: String?,
    group: GroupDetailUi?,
    state: GroupSheetState,
    actions: GroupActions,
    onSettled: (settlementId: String) -> Unit = {},
) {
    val people = group?.people.orEmpty()
    val blockedText = state.blocked
    ProBottomSheetHost(
        visible = state.fund && planId != null,
        title = stringResource(R.string.group_add_fund_title),
        onClose = { state.fund = false },
    ) {
        GroupFundSheetContent(
            people = people,
            selectedKey = state.fundKey,
            amountRaw = state.fundRaw,
            onSelect = { state.fundKey = it },
            onAmountChange = { state.fundRaw = it },
            onSave = {
                planId?.let { actions.onAddFund(it, state.fundKey, state.fundRaw) }
                state.fund = false
            },
        )
    }
    ProBottomSheetHost(
        visible = state.settle != null && planId != null,
        title = stringResource(R.string.group_settle_title),
        onClose = { state.settle = null },
    ) {
        state.settle?.let { owe ->
            GroupSettleSheetContent(
                owe = owe,
                partRaw = state.partRaw,
                onPartChange = { state.partRaw = it },
                onSettleAll = {
                    planId?.let { actions.onSettle(it, owe, owe.cents, onSettled) }
                    state.settle = null
                },
                onSettlePart = {
                    val cents =
                        com.arduia.expense.domain.Amount
                            .parseOrNull(state.partRaw)
                            ?.valueInCents
                    if (planId != null && cents != null) actions.onSettle(planId, owe, cents, onSettled)
                    state.settle = null
                },
            )
        }
    }
    ProBottomSheetHost(
        visible = state.expense && planId != null,
        title = stringResource(R.string.group_expense_title),
        onClose = { state.expense = false },
    ) {
        GroupExpenseSheetContent(
            people = people,
            title = state.expenseTitle,
            amountRaw = state.expenseRaw,
            payerKey = state.expensePayer,
            onTitleChange = { state.expenseTitle = it },
            onAmountChange = { state.expenseRaw = it },
            onPayerChange = { state.expensePayer = it },
            customSplit = state.expenseCustom,
            shareRaws = state.expenseShares,
            saveMyShare = state.expenseSaveShare,
            onSaveMyShareChange = { state.expenseSaveShare = it },
            onCustomSplitChange = { state.expenseCustom = it },
            onShareChange = { key, raw -> state.expenseShares = state.expenseShares + (key to raw) },
            onSave = {
                val title = state.expenseTitle.trim()
                val shares = state.expenseShares.takeIf { state.expenseCustom }
                planId?.let { actions.onAddExpense(it, title, state.expenseRaw, state.expensePayer, shares, state.expenseSaveShare) }
                state.expense = false
            },
        )
    }
    val blockedLabel = blockedText?.let { stringResource(R.string.group_remove_blocked, it) }
    ProBottomSheetHost(
        visible = state.edit && planId != null,
        title = stringResource(R.string.group_edit_title),
        onClose = { state.edit = false },
    ) {
        GroupEditSheetContent(
            people = people,
            addingName = state.addingName,
            blockedMessage = blockedLabel,
            onAddingChange = { state.addingName = it },
            onAdd = {
                planId?.let { actions.onAddFriend(it, state.addingName.trim()) }
                state.addingName = ""
            },
            onRemove = { p ->
                if (p.inUse) {
                    state.blocked = p.name
                } else {
                    state.blocked = null
                    planId?.let { actions.onRemoveFriend(it, p.key) }
                }
            },
        )
    }
}
