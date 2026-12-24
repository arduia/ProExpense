package com.arduia.expense.feature.plan.ui.groupcosts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.arduia.expense.feature.plan.R
import com.arduia.expense.ui.design.ProBottomSheetHost

/** A new Group cost from the plan setup screen (REQ-PLN-4 S2, S5). */
data class GroupCreateRequest(
    val name: String,
    val friends: List<GroupFriendOption>,
    val fundRaws: Map<String, String>,
    val budgetRaw: String,
    val startEpochMillis: Long?,
    val endEpochMillis: Long?,
    val currencyCode: String,
    val description: String = "",
)

/** Everything the Group parts of the plan screens ask of the caller; each runs a use case and the screen updates from state. */
data class GroupActions(
    val onCreate: (GroupCreateRequest, onCreated: (planId: String?) -> Unit) -> Unit = { _, _ -> },
    val onAddFund: (planId: String, personKey: String, amountRaw: String) -> Unit = { _, _, _ -> },
    val onSetPaidFromFund: (planId: String, recordId: String, paid: Boolean) -> Unit = { _, _, _ -> },
    val onSetFriends: (planId: String, friends: List<GroupFriendOption>) -> Unit = { _, _ -> },
)

class GroupSheetState {
    var fund by mutableStateOf(false)
    var fundKey by mutableStateOf("me")
    var fundRaw by mutableStateOf("")
}

@Composable
fun rememberGroupSheetState(): GroupSheetState = remember { GroupSheetState() }

/** Add to fund for the selected Group cost. */
@Composable
internal fun GroupSheetsHost(
    planId: String?,
    group: GroupDetailUi?,
    state: GroupSheetState,
    actions: GroupActions,
) {
    ProBottomSheetHost(
        visible = state.fund && planId != null,
        title = stringResource(R.string.plan_fund_add_money),
        onClose = { state.fund = false },
    ) {
        GroupFundSheetContent(
            people = group?.people.orEmpty(),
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
}
