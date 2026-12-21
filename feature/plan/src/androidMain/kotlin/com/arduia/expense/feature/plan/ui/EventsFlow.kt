package com.arduia.expense.feature.plan.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.plan.FriendOption
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.events.EventItemFormState
import com.arduia.expense.feature.plan.ui.events.EventItemSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupActions
import com.arduia.expense.feature.plan.ui.groupcosts.GroupCreateRequest
import com.arduia.expense.feature.plan.ui.groupcosts.GroupSheetsHost
import com.arduia.expense.feature.plan.ui.groupcosts.rememberGroupSheetState
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.feature.plan.ui.preview.EventDetailUiState
import com.arduia.expense.feature.plan.ui.preview.previewEventList
import com.arduia.expense.feature.plan.ui.trips.TripBudgetSheetContent
import com.arduia.expense.ui.design.DateRangePickerScreen
import com.arduia.expense.ui.design.EventBudgetCardState
import com.arduia.expense.ui.design.EventBudgetSummaryState
import com.arduia.expense.ui.design.EventBudgetTone
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition

@Composable
fun EventsFlow(
    onTabSelected: (HomeNavTab) -> Unit,
    onAddClick: () -> Unit,
    events: List<EventBudgetCardState> = previewEventList,
    // See EventBudgetListScreen's matching params — status-aware callers (closed events stay in
    // `events` but aren't "active") must pass these explicitly rather than relying on the default.
    eventDetails: Map<String, EventDetailUiState> = emptyMap(),
    eventEditForms: Map<String, EventCreateFormState> = emptyMap(),
    // `onCreated` fires once the event is actually persisted (id resolved async) — the caller
    // uses it to navigate straight to the new event's detail instead of just closing the sheet.
    onCreateEvent: (
        name: String,
        budgetRaw: String,
        startEpochMillis: Long,
        endEpochMillis: Long,
        isTrip: Boolean,
        currencyCode: String,
        onCreated: (eventId: String) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    recentCurrencies: List<String> = listOf("USD"),
    friendOptions: List<FriendOption>? = emptyList(),
    recentFriendKeys: Set<String> = emptySet(),
    onNewFriend: (name: String, onSaved: (FriendOption) -> Unit) -> Unit = { _, _ -> },
    fundMarkToast: Pair<String, String>? = null,
    onFundToastDismiss: () -> Unit = {},
    onRecordItem: (planId: String, itemId: String, title: String, costRaw: String) -> Unit = { _, _, _, _ -> },
    onApplyTemplate: (planId: String, template: String) -> Unit = { _, _ -> },
    onSetTripBudget: (planId: String, budgetRaw: String, planned: Map<String, String>) -> Unit = { _, _, _ -> },
    onRemoveTripBudget: (planId: String) -> Unit = {},
    onUpdateEvent: (
        id: String,
        name: String,
        budgetRaw: String,
        startEpochMillis: Long,
        endEpochMillis: Long,
        currencyCode: String,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onCloseEvent: (id: String) -> Unit = {},
    onToggleItem: (planId: String, itemId: String) -> Unit = { _, _ -> },
    onSaveItem: (planId: String, itemId: String?, title: String, costRaw: String, mustHave: Boolean) -> Unit =
        { _, _, _, _, _ -> },
    onDeleteItem: (planId: String, itemId: String) -> Unit = { _, _ -> },
    onMoveItem: (planId: String, itemId: String, up: Boolean) -> Unit = { _, _, _ -> },
    onShareBalances: (id: String) -> Unit = {},
    onArchiveEvent: (id: String) -> Unit = {},
    onDeleteEvent: (id: String) -> Unit = {},
    initialSelectedEventId: String? = null,
    onAddTaggedExpense: (eventId: String) -> Unit = { onAddClick() },
    onExpenseClick: (recordId: String) -> Unit = {},
    isLoading: Boolean = false,
    groupActions: GroupActions = GroupActions(),
    archivedEvents: List<EventBudgetCardState> = emptyList(),
    onUnarchiveEvent: (id: String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()

    var selectedEventId by remember { mutableStateOf(initialSelectedEventId) }
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var editingEventId by rememberSaveable { mutableStateOf<String?>(null) }
    var form by rememberSaveable(stateSaver = EventCreateFormSaver) { mutableStateOf(EventCreateFormState()) }
    var formInitial by rememberSaveable(stateSaver = EventCreateFormSaver) { mutableStateOf(EventCreateFormState()) }
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showActionsSheet by remember { mutableStateOf(false) }
    var showCloseConfirm by remember { mutableStateOf(false) }
    var archiveTargetId by remember { mutableStateOf<String?>(null) }
    var deleteTargetId by remember { mutableStateOf<String?>(null) }
    var itemForm by remember { mutableStateOf<EventItemFormState?>(null) }
    var showItemSheet by remember { mutableStateOf(false) }
    var showTripBudget by remember { mutableStateOf(false) }
    var tripBudgetRaw by remember { mutableStateOf("") }
    var tripCategoryRaw by remember { mutableStateOf(emptyMap<String, String>()) }
    val groupSheets = rememberGroupSheetState()

    fun isDuplicate(name: String): Boolean =
        name.isNotBlank() &&
            events.any { it.title.equals(name.trim(), ignoreCase = true) && it.id != editingEventId }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper),
    ) {
        AnimatedContent(
            targetState = selectedEventId,
            transitionSpec = {
                motion.stepTransition(
                    fromIndex = if (initialState == null) 0 else 1,
                    toIndex = if (targetState == null) 0 else 1,
                    reduceMotion = reduceMotion,
                    rtl = rtl,
                )
            },
            label = "eventsStep",
        ) { targetId ->
            if (targetId == null) {
                EventBudgetListScreen(
                    events = events,
                    onCreateEvent = {
                        form = EventCreateFormState(canChooseType = true, currencyCode = recentCurrencies.firstOrNull() ?: "USD")
                        formInitial = form
                        editingEventId = null
                        showCreate = true
                    },
                    onEventClick = { selectedEventId = it },
                    selectedTab = HomeNavTab.Budget,
                    onTabSelected = onTabSelected,
                    onAddClick = onAddClick,
                    isLoading = isLoading,
                    archived = archivedEvents,
                    onUnarchive = onUnarchiveEvent,
                    onCreateType = { kind ->
                        form =
                            EventCreateFormState(
                                canChooseType = true,
                                isTrip = kind == PlanKind.Trip,
                                isGroup = kind == PlanKind.Group,
                                currencyCode = recentCurrencies.firstOrNull() ?: "USD",
                            )
                        formInitial = form
                        editingEventId = null
                        showCreate = true
                    },
                )
            } else {
                val detail = detailStateFor(targetId, events, eventDetails)
                val isGroup = detail.group != null
                run {
                    EventDetailScreen(
                        state = detail,
                        onBack = { selectedEventId = null },
                        onMore = { if (!detail.readOnly) showActionsSheet = true },
                        onAddTagged = { onAddTaggedExpense(targetId) },
                        onExpenseClick = { id -> if (isGroup) groupSheets.expenseId = id else onExpenseClick(id) },
                        onAddFund = {
                            groupSheets.fundKey = "me"
                            groupSheets.fundRaw = ""
                            groupSheets.fund = true
                        },
                        onShareBalances = { onShareBalances(targetId) },
                        onTripBudget = {
                            tripBudgetRaw = detail.trip?.budgetRaw.orEmpty()
                            tripCategoryRaw =
                                detail.trip
                                    ?.categoryFields
                                    .orEmpty()
                                    .associate { it.id to it.raw }
                            showTripBudget = true
                        },
                        onToggleItem = { onToggleItem(targetId, it) },
                        onEditItem = { row ->
                            itemForm =
                                EventItemFormState(
                                    itemId = row.id,
                                    title = row.title,
                                    costRaw = row.costRaw,
                                    mustHave = row.mustHave,
                                    hasRecordedExpense = row.hasRecordedExpense,
                                )
                            showItemSheet = true
                        },
                        onAddItem = { mustHave ->
                            val count = (detail.items?.mustHave?.size ?: 0) + (detail.items?.niceToHave?.size ?: 0)
                            itemForm = EventItemFormState(mustHave = mustHave, capReached = count >= MAX_PLAN_ITEMS_UI)
                            showItemSheet = true
                        },
                    )
                }
            }
        }

        ProBottomSheetHost(
            visible = showTripBudget,
            title = stringResource(R.string.trip_budget_title),
            onClose = { showTripBudget = false },
        ) {
            val planId = selectedEventId
            val trip = planId?.let { detailStateFor(it, events, eventDetails).trip }
            if (planId != null) {
                TripBudgetSheetContent(
                    budgetRaw = tripBudgetRaw,
                    preview = trip?.budgetPreview,
                    hasBudget = trip?.hasBudget == true,
                    onBudgetChange = { tripBudgetRaw = it },
                    currencyCode = trip?.currencyCode ?: "USD",
                    categories = trip?.categoryFields.orEmpty().map { it.copy(raw = tripCategoryRaw[it.id].orEmpty()) },
                    onCategoryChange = { id, raw -> tripCategoryRaw = tripCategoryRaw + (id to raw) },
                    onSave = {
                        onSetTripBudget(planId, tripBudgetRaw, tripCategoryRaw)
                        showTripBudget = false
                    },
                    onRemove = {
                        onRemoveTripBudget(planId)
                        showTripBudget = false
                    },
                )
            }
        }

        ProBottomSheetHost(
            visible = showItemSheet,
            title =
                stringResource(
                    if (itemForm?.itemId != null) R.string.plan_items_edit else R.string.plan_items_new,
                ),
            onClose = { showItemSheet = false },
        ) {
            val planId = selectedEventId
            val form0 = itemForm
            if (planId != null && form0 != null) {
                val items = detailStateFor(planId, events, eventDetails).items
                val rows = items?.mustHave.orEmpty() + items?.niceToHave.orEmpty()
                val row = rows.firstOrNull { it.id == form0.itemId }
                EventItemSheetContent(
                    form = form0,
                    onTitleChange = { itemForm = form0.copy(title = it) },
                    onCostChange = { itemForm = form0.copy(costRaw = it) },
                    onPriorityChange = { itemForm = form0.copy(mustHave = it) },
                    onSave = {
                        onSaveItem(planId, form0.itemId, form0.title.trim(), form0.costRaw, form0.mustHave)
                        showItemSheet = false
                    },
                    onDelete = {
                        form0.itemId?.let { onDeleteItem(planId, it) }
                        showItemSheet = false
                    },
                    onRecord =
                        form0.itemId?.let { id ->
                            {
                                onRecordItem(planId, id, form0.title.trim(), form0.costRaw)
                                showItemSheet = false
                            }
                        },
                    onMoveUp = row?.takeIf { it.canMoveUp }?.let { r -> { onMoveItem(planId, r.id, true) } },
                    onMoveDown = row?.takeIf { it.canMoveDown }?.let { r -> { onMoveItem(planId, r.id, false) } },
                )
            }
        }

        ProBottomSheetHost(
            visible = showActionsSheet,
            title = null,
            onClose = { showActionsSheet = false },
        ) {
            EventActionsSheetContent(
                onEdit = {
                    showActionsSheet = false
                    selectedEventId?.let { id ->
                        editingEventId = id
                        form = eventEditForms[id] ?: EventCreateFormState(isEdit = true)
                        formInitial = form
                        showCreate = true
                    }
                },
                onClose = {
                    showActionsSheet = false
                    showCloseConfirm = true
                },
                onArchive = {
                    showActionsSheet = false
                    archiveTargetId = selectedEventId
                },
                onDelete = {
                    showActionsSheet = false
                    deleteTargetId = selectedEventId
                },
                onCancel = { showActionsSheet = false },
                showClose = selectedEventId?.let { !detailStateFor(it, events, eventDetails).isClosed } ?: true,
            )
        }

        GroupSheetsHost(
            planId = selectedEventId,
            group = selectedEventId?.let { eventDetails[it]?.group },
            state = groupSheets,
            actions = groupActions,
            readOnly = selectedEventId?.let { eventDetails[it]?.readOnly } ?: true,
            onOpenExpense = onExpenseClick,
        )

        val toast = fundMarkToast
        com.arduia.expense.ui.design.ProToastHost(
            message = toast?.let { stringResource(R.string.group_fund_paid_toast) },
            onDismiss = onFundToastDismiss,
            action =
                toast?.let { (planId, recordId) ->
                    com.arduia.expense.ui.design.ProToastAction(stringResource(R.string.group_fund_change)) {
                        groupActions.onSetPaidFromFund(planId, recordId, false)
                        onFundToastDismiss()
                    }
                },
        )

        if (showCreate) {
            PlanSetupScreen(
                form = form,
                dirty = form.hasEntriesComparedTo(formInitial),
                onBack = {
                    showCreate = false
                    editingEventId = null
                    picker = null
                },
                onNameChange = { name -> form = form.copy(name = name, isDuplicateName = isDuplicate(name)) },
                onTypeChange = { trip, group -> form = form.copy(isTrip = trip, isGroup = group) },
                onTemplateChange = { form = form.copy(template = it) },
                onBudgetChange = { raw -> form = form.copy(budgetRaw = raw, showBudgetError = false) },
                onFundChange = { key, raw -> form = form.copy(fundRaws = form.fundRaws + (key to raw)) },
                onPickDates = { showDatePicker = true },
                onPickCurrency = { picker = PICKER_CURRENCY },
                onFriendsChange = { chosen ->
                    form =
                        form.copy(
                            friends = chosen,
                            fundRaws = form.fundRaws.filterKeys { k -> k == ME_FORM_KEY || chosen.any { it.key == k } },
                        )
                },
                friends = SetupFriends(friendOptions, recentFriendKeys, onNewFriend),
                onSave = {
                    if (!form.canSave) {
                        form = form.copy(showBudgetError = true, isDuplicateName = isDuplicate(form.name))
                    } else {
                        val editingId = editingEventId
                        val f = form
                        when {
                            editingId != null -> {
                                onUpdateEvent(editingId, f.name.trim(), f.budgetRaw, f.startEpochMillis, f.endEpochMillis, f.currencyCode)
                                if (f.isGroup) groupActions.onSetFriends(editingId, f.friends)
                                showCreate = false
                                editingEventId = null
                            }
                            f.isGroup ->
                                groupActions.onCreate(
                                    GroupCreateRequest(
                                        f.name.trim(),
                                        f.friends,
                                        f.fundRaws,
                                        f.budgetRaw,
                                        f.startEpochMillis,
                                        f.endEpochMillis,
                                        f.currencyCode,
                                    ),
                                ) { newId ->
                                    selectedEventId = newId
                                    showCreate = false
                                }
                            // Keep the screen until the new id resolves, so the list never flashes before Detail.
                            else ->
                                onCreateEvent(
                                    f.name.trim(),
                                    f.budgetRaw,
                                    f.startEpochMillis,
                                    f.endEpochMillis,
                                    f.isTrip,
                                    f.currencyCode,
                                ) { newId ->
                                    f.template?.let { onApplyTemplate(newId, it) }
                                    selectedEventId = newId
                                    showCreate = false
                                }
                        }
                    }
                },
            )
            val setupTitle =
                stringResource(
                    when {
                        form.isGroup -> R.string.group_create_title
                        form.isTrip -> R.string.trip_new_title
                        else -> R.string.event_new_title
                    },
                )
            when (picker) {
                PICKER_CURRENCY ->
                    PlanCurrencyScreen(
                        selectedCode = form.currencyCode,
                        title =
                            stringResource(if (form.isTrip) R.string.trip_currency_title else R.string.plan_currency_title),
                        recentCodes = recentCurrencies,
                        eyebrow = setupTitle,
                        onUse = {
                            form = form.copy(currencyCode = it)
                            picker = null
                        },
                        onBack = { picker = null },
                    )
            }
        }

        selectedEventId?.let { id ->
            val eventTitle = detailStateFor(id, events, eventDetails).title
            ProAlertDialog(
                visible = showCloseConfirm,
                icon = ProIconGlyph.Close,
                iconTint = colors.danger,
                iconBackground = colors.dangerTint,
                title = stringResource(R.string.event_close_confirm_title, eventTitle),
                body =
                    buildAnnotatedString {
                        append(stringResource(R.string.event_close_confirm_body))
                        if (eventDetails[id]?.group?.closeWarning == true) {
                            append(" ")
                            append(stringResource(R.string.group_close_warning))
                        }
                    },
                confirmLabel = stringResource(R.string.event_close_confirm),
                onConfirm = {
                    onCloseEvent(id)
                    showCloseConfirm = false
                },
                dismissLabel = stringResource(R.string.event_actions_cancel),
                onDismiss = { showCloseConfirm = false },
                confirmVariant = ProButtonVariant.Danger,
            )
        }

        archiveTargetId?.let { id ->
            val eventTitle = detailStateFor(id, events, eventDetails).title
            ProAlertDialog(
                visible = true,
                icon = ProIconGlyph.EyeOff,
                iconTint = colors.onSurfaceVariant,
                iconBackground = colors.paperAlt,
                title = stringResource(R.string.event_archive_confirm_title, eventTitle),
                body = buildAnnotatedString { append(stringResource(R.string.event_archive_confirm_body)) },
                confirmLabel = stringResource(R.string.event_archive_confirm),
                onConfirm = {
                    onArchiveEvent(id)
                    if (selectedEventId == id) selectedEventId = null
                    archiveTargetId = null
                },
                dismissLabel = stringResource(R.string.event_actions_cancel),
                onDismiss = { archiveTargetId = null },
                confirmVariant = ProButtonVariant.Warning,
            )
        }

        deleteTargetId?.let { id ->
            val eventTitle = detailStateFor(id, events, eventDetails).title
            ProAlertDialog(
                visible = true,
                icon = ProIconGlyph.Close,
                iconTint = colors.danger,
                iconBackground = colors.dangerTint,
                title = stringResource(R.string.event_delete_confirm_title, eventTitle),
                body = buildAnnotatedString { append(stringResource(R.string.event_delete_confirm_body)) },
                confirmLabel = stringResource(R.string.event_delete_confirm),
                onConfirm = {
                    onDeleteEvent(id)
                    if (selectedEventId == id) selectedEventId = null
                    deleteTargetId = null
                },
                dismissLabel = stringResource(R.string.event_actions_cancel),
                onDismiss = { deleteTargetId = null },
                confirmVariant = ProButtonVariant.Danger,
            )
        }

        DateRangePickerScreen(
            visible = showDatePicker,
            title = stringResource(R.string.event_date_range_picker_title),
            initialStartEpochMillis = form.startEpochMillis,
            initialEndEpochMillis = form.endEpochMillis,
            onApply = { start, end ->
                form =
                    form.copy(
                        startEpochMillis = start,
                        startLabel = PlatformDateFormatter.shortDateLabel(start),
                        endEpochMillis = end,
                        endLabel = PlatformDateFormatter.shortDateLabel(end),
                    )
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
        )
    }
}

private const val MAX_PLAN_ITEMS_UI = 50
private const val PICKER_CURRENCY = "currency"

private fun detailStateFor(
    id: String,
    events: List<EventBudgetCardState>,
    eventDetails: Map<String, EventDetailUiState>,
): EventDetailUiState {
    eventDetails[id]?.let { return it }
    val event = events.firstOrNull { it.id == id }
    return EventDetailUiState(
        id = id,
        title = event?.title.orEmpty(),
        subtitle = event?.dateRange.orEmpty(),
        statusEyebrow = "ACTIVE · EVENT",
        summary =
            EventBudgetSummaryState(
                eyebrow = "REMAINING",
                remainingLabel = event?.budgetLabel?.removePrefix("of ").orEmpty(),
                spentLabel = "$0",
                budgetLabel = event?.budgetLabel?.removePrefix("of ").orEmpty(),
                spentCaption = "Spent",
                budgetCaption = "Budget",
                progress = 0f,
                tone = EventBudgetTone.OnTrack,
            ),
        showAddExpense = true,
    )
}

@Preview(
    name = "Events flow — list",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun EventsFlowPreview() {
    ProExpenseTheme {
        EventsFlow(
            onTabSelected = {},
            onAddClick = {},
        )
    }
}
