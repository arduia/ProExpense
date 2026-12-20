package com.arduia.expense.feature.plan.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.events.EventItemFormState
import com.arduia.expense.feature.plan.ui.events.EventItemSheetContent
import com.arduia.expense.feature.plan.ui.groupcosts.FUND_PAYER_KEY
import com.arduia.expense.feature.plan.ui.groupcosts.GroupActions
import com.arduia.expense.feature.plan.ui.groupcosts.GroupCreateContent
import com.arduia.expense.feature.plan.ui.groupcosts.GroupCreateForm
import com.arduia.expense.feature.plan.ui.groupcosts.GroupDetailScreen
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
    currencyChoices: List<String> = emptyList(),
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
    ) -> Unit = { _, _, _, _, _ -> },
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
    var showCreate by remember { mutableStateOf(false) }
    var editingEventId by remember { mutableStateOf<String?>(null) }
    var form by remember { mutableStateOf(EventCreateFormState()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showActionsSheet by remember { mutableStateOf(false) }
    var showCloseConfirm by remember { mutableStateOf(false) }
    var archiveTargetId by remember { mutableStateOf<String?>(null) }
    var deleteTargetId by remember { mutableStateOf<String?>(null) }
    var itemForm by remember { mutableStateOf<EventItemFormState?>(null) }
    var showItemSheet by remember { mutableStateOf(false) }
    var showTripBudget by remember { mutableStateOf(false) }
    var settleUndo by remember { mutableStateOf<Pair<String, String>?>(null) }
    var tripBudgetRaw by remember { mutableStateOf("") }
    var tripCategoryRaw by remember { mutableStateOf(emptyMap<String, String>()) }
    var groupForm by remember { mutableStateOf(GroupCreateForm()) }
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
                        form =
                            EventCreateFormState(
                                canChooseType = true,
                                currencyCode = currencyChoices.firstOrNull() ?: "USD",
                                currencyChoices = currencyChoices,
                            )
                        showCreate = true
                    },
                    onEventClick = { selectedEventId = it },
                    selectedTab = HomeNavTab.Budget,
                    onTabSelected = onTabSelected,
                    onAddClick = onAddClick,
                    isLoading = isLoading,
                    archived = archivedEvents,
                    onUnarchive = onUnarchiveEvent,
                )
            } else {
                val detail = detailStateFor(targetId, events, eventDetails)
                val groupUi = detail.group
                if (groupUi != null) {
                    GroupDetailScreen(
                        state = detail,
                        group = groupUi,
                        onBack = { selectedEventId = null },
                        onMore = { if (!detail.readOnly) showActionsSheet = true },
                        onAddFund = { groupSheets.fund = true },
                        onSettle = {
                            groupSheets.partRaw = ""
                            groupSheets.settle = it
                        },
                        onAddExpense = {
                            groupSheets.expenseTitle = ""
                            groupSheets.expenseRaw = ""
                            groupSheets.expensePayer = FUND_PAYER_KEY
                            groupSheets.expenseSaveShare = false
                            groupSheets.expenseCustom = false
                            groupSheets.expenseShares = emptyMap()
                            groupSheets.expense = true
                        },
                    )
                } else {
                    EventDetailScreen(
                        state = detail,
                        onBack = { selectedEventId = null },
                        onMore = { if (!detail.readOnly) showActionsSheet = true },
                        onAddTagged = { onAddTaggedExpense(targetId) },
                        onExpenseClick = onExpenseClick,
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
                    val selected = selectedEventId
                    if (selected != null && eventDetails[selected]?.group != null) {
                        groupSheets.blocked = null
                        groupSheets.edit = true
                    } else {
                        selected?.let { id ->
                            editingEventId = id
                            form = eventEditForms[id] ?: EventCreateFormState()
                            showCreate = true
                        }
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

        ProBottomSheetHost(
            visible = showCreate,
            title =
                stringResource(
                    when {
                        form.isGroup -> R.string.group_create_title
                        editingEventId != null -> R.string.event_edit_title
                        else -> R.string.event_create_title
                    },
                ),
            onClose = {
                showCreate = false
                editingEventId = null
            },
        ) {
            if (form.isGroup) {
                GroupCreateContent(
                    form = form,
                    groupForm = groupForm,
                    suggestions = groupActions.suggestions,
                    kindChooser = {
                        PlanKindChooser(
                            isTrip = false,
                            isGroup = true,
                            onEvent = { form = form.copy(isGroup = false, isTrip = false) },
                            onTrip = { form = form.copy(isGroup = false, isTrip = true) },
                            onGroup = {},
                        )
                    },
                    onGroupForm = { groupForm = it },
                    onPickDates = { showDatePicker = true },
                    onCreate = { request ->
                        groupActions.onCreate(request) { newId ->
                            selectedEventId = newId
                            showCreate = false
                        }
                    },
                )
            } else {
                EventCreateSheetContent(
                    form = form,
                    onPickGroup =
                        {
                            groupForm = GroupCreateForm()
                            form = form.copy(isGroup = true, isTrip = false)
                        }.takeIf { editingEventId == null },
                    onNameChange = { name ->
                        form = form.copy(name = name, isDuplicateName = isDuplicate(name))
                    },
                    onTypeChange = { form = form.copy(isTrip = it) },
                    onTemplateChange = { form = form.copy(template = it) },
                    onCurrencyChange = { form = form.copy(currencyCode = it) },
                    onBudgetChange = { raw ->
                        form = form.copy(budgetRaw = raw, showBudgetError = false)
                    },
                    onPickStart = { showDatePicker = true },
                    onPickEnd = { showDatePicker = true },
                    onSave = {
                        if (!form.canSave) {
                            form = form.copy(showBudgetError = true, isDuplicateName = isDuplicate(form.name))
                        } else {
                            val editingId = editingEventId
                            // Not resetting `form` here: it's still read by this sheet's content
                            // while ProBottomSheetHost's exit animation plays, so clearing it now
                            // would flash an empty form for the animation's duration. Every entry
                            // point (create/edit) already sets a fresh `form` before showing again.
                            if (editingId != null) {
                                onUpdateEvent(
                                    editingId,
                                    form.name.trim(),
                                    form.budgetRaw,
                                    form.startEpochMillis,
                                    form.endEpochMillis,
                                )
                                showCreate = false
                                editingEventId = null
                            } else {
                                // Keep the sheet open until the new id resolves — closing it first
                                // would flash the List screen for a frame before Detail takes over.
                                onCreateEvent(
                                    form.name.trim(),
                                    form.budgetRaw,
                                    form.startEpochMillis,
                                    form.endEpochMillis,
                                    form.isTrip,
                                    form.currencyCode,
                                ) { newId ->
                                    form.template?.let { onApplyTemplate(newId, it) }
                                    selectedEventId = newId
                                    showCreate = false
                                }
                            }
                        }
                    },
                )
            }
        }

        GroupSheetsHost(
            planId = selectedEventId,
            group = selectedEventId?.let { eventDetails[it]?.group },
            state = groupSheets,
            actions = groupActions,
            onSettled = { id -> selectedEventId?.let { settleUndo = it to id } },
        )

        val undo = settleUndo
        com.arduia.expense.ui.design.ProToastHost(
            message = undo?.let { stringResource(R.string.group_settled_toast) },
            onDismiss = { settleUndo = null },
            action =
                undo?.let {
                    com.arduia.expense.ui.design.ProToastAction(stringResource(R.string.group_undo)) {
                        groupActions.onUndoSettle(it.first, it.second)
                        settleUndo = null
                    }
                },
        )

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
        statusEyebrow = "ACTIVE",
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
