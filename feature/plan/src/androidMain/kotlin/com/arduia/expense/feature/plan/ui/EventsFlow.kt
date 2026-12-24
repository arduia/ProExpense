package com.arduia.expense.feature.plan.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.Ref
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.plan.FriendOption
import com.arduia.expense.feature.plan.R
import com.arduia.expense.feature.plan.ui.detail.FundHistoryScreen
import com.arduia.expense.feature.plan.ui.detail.FundHistoryUi
import com.arduia.expense.feature.plan.ui.detail.FundRowUi
import com.arduia.expense.feature.plan.ui.detail.PlanDetailScreen
import com.arduia.expense.feature.plan.ui.detail.PlanPageActions
import com.arduia.expense.feature.plan.ui.detail.PlanPageUi
import com.arduia.expense.feature.plan.ui.detail.RateSheetContent
import com.arduia.expense.feature.plan.ui.events.EventItemFormState
import com.arduia.expense.feature.plan.ui.events.EventItemSheetContent
import com.arduia.expense.feature.plan.ui.events.EventItemUi
import com.arduia.expense.feature.plan.ui.events.ItemCategories
import com.arduia.expense.feature.plan.ui.events.ItemConfirmActions
import com.arduia.expense.feature.plan.ui.events.ItemConfirmDialog
import com.arduia.expense.feature.plan.ui.events.ItemConfirmUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupActions
import com.arduia.expense.feature.plan.ui.groupcosts.GroupCreateRequest
import com.arduia.expense.feature.plan.ui.groupcosts.GroupSheetsHost
import com.arduia.expense.feature.plan.ui.groupcosts.rememberGroupSheetState
import com.arduia.expense.feature.plan.ui.preview.DraftPlanItem
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.feature.plan.ui.preview.previewEventList
import com.arduia.expense.feature.plan.ui.trips.TripBudgetSheetContent
import com.arduia.expense.ui.design.DateRangeKind
import com.arduia.expense.ui.design.DateRangePickerSheet
import com.arduia.expense.ui.design.EventBudgetCardState
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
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
    planPage: @Composable (planId: String) -> PlanPageState = { PlanPageState() },
    fundHistory: @Composable (planId: String) -> FundHistoryUi? = { null },
    onReopenEvent: (id: String) -> Unit = {},
    onRemoveFund: (planId: String, entryId: String) -> Unit = { _, _ -> },
    onSaveRate: (planId: String, currency: String, rateMicros: Long) -> Unit = { _, _, _ -> },
    onOpenFriend: (key: String) -> Unit = {},
    eventEditForms: Map<String, EventCreateFormState> = emptyMap(),
    // `onCreated` fires once the event is actually persisted (id resolved async) — the caller
    // uses it to navigate straight to the new event's detail instead of just closing the sheet.
    onCreateEvent: (
        name: String,
        budgetRaw: String,
        startEpochMillis: Long?,
        endEpochMillis: Long?,
        isTrip: Boolean,
        currencyCode: String,
        description: String,
        // Null when nothing could be saved; the form stays.
        onCreated: (eventId: String?) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onCreateItems: (planId: String, items: List<DraftPlanItem>) -> Unit = { _, _ -> },
    recentCurrencies: List<String> = listOf("USD"),
    friendOptions: List<FriendOption>? = emptyList(),
    recentFriendKeys: Set<String> = emptySet(),
    onNewFriend: (name: String, onSaved: (FriendOption) -> Unit) -> Unit = { _, _ -> },
    fundMarkToast: Pair<String, String>? = null,
    onFundToastDismiss: () -> Unit = {},
    onRecordItem: (planId: String, item: EventItemUi) -> Unit = { _, _ -> },
    itemCategories: ItemCategories = ItemCategories(),
    onConfirmItem: (planId: String, itemId: String) -> Unit = { _, _ -> },
    itemConfirm: ItemConfirmUi? = null,
    itemConfirmActions: ItemConfirmActions = ItemConfirmActions(),
    onSetTripBudget: (planId: String, budgetRaw: String, planned: Map<String, String>) -> Unit = { _, _, _ -> },
    onRemoveTripBudget: (planId: String) -> Unit = {},
    onUpdateEvent: (
        id: String,
        name: String,
        budgetRaw: String,
        startEpochMillis: Long?,
        endEpochMillis: Long?,
        currencyCode: String,
        description: String,
        onSaved: (Boolean) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onCloseEvent: (id: String) -> Unit = {},
    onSaveItem: (planId: String, itemId: String?, form: EventItemFormState) -> Unit = { _, _, _ -> },
    onDeleteItem: (planId: String, itemId: String) -> Unit = { _, _ -> },
    onReorderItems: (planId: String, orderedIds: List<String>) -> Unit = { _, _ -> },
    onShareBalances: (id: String) -> Unit = {},
    onArchiveEvent: (id: String) -> Unit = {},
    onDeleteEvent: (id: String) -> Unit = {},
    initialSelectedEventId: String? = null,
    // With these two the shell owns a plan's page: the list opens it there, and leaving it goes back.
    onOpenPlan: ((planId: String) -> Unit)? = null,
    onLeavePlan: (() -> Unit)? = null,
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

    var selectedEventId by rememberSaveable { mutableStateOf(initialSelectedEventId) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var showRate by rememberSaveable { mutableStateOf(false) }
    var rateCurrency by rememberSaveable { mutableStateOf("") }
    var rateRaw by rememberSaveable { mutableStateOf("") }
    var removeTarget by remember { mutableStateOf<FundRowUi.PutIn?>(null) }
    var focusBudget by rememberSaveable { mutableStateOf(false) }
    var showArchivedOverForm by rememberSaveable { mutableStateOf(false) }
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var editingEventId by rememberSaveable { mutableStateOf<String?>(null) }
    var form by rememberSaveable(stateSaver = EventCreateFormSaver) { mutableStateOf(EventCreateFormState()) }
    var formInitial by rememberSaveable(stateSaver = EventCreateFormSaver) { mutableStateOf(EventCreateFormState()) }
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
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

    fun isArchivedName(name: String): Boolean =
        archivedEvents.any { it.title.equals(name.trim(), ignoreCase = true) && it.id != editingEventId }

    fun openPlan(id: String) {
        if (onOpenPlan != null) onOpenPlan(id) else selectedEventId = id
    }

    fun leavePlan() {
        if (onLeavePlan != null) onLeavePlan() else selectedEventId = null
    }

    val current = selectedEventId?.let { planPage(it) } ?: PlanPageState()
    val page = current.page
    val history = selectedEventId?.takeIf { showHistory }?.let { fundHistory(it) }
    // A plan removed while it is open closes back to the list.
    LaunchedEffect(current.missing) { if (current.missing) leavePlan() }

    fun openEdit(
        id: String,
        raiseBudget: Boolean = false,
    ) {
        editingEventId = id
        focusBudget = raiseBudget
        form = eventEditForms[id] ?: EventCreateFormState(isEdit = true)
        formInitial = form
        showCreate = true
    }

    fun openRate() {
        val field = page?.rate?.fields?.firstOrNull() ?: return
        rateCurrency = field.currency
        rateRaw = field.prefill
        showRate = true
    }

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
                                currencyCode =
                                    recentCurrencies.firstOrNull() ?: "USD",
                            )
                        formInitial = form
                        editingEventId = null
                        showCreate = true
                    },
                    onEventClick = ::openPlan,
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
                // The leaving page keeps what it showed while the next one slides in.
                val held = remember { Ref<PlanPageUi>() }
                if (targetId == selectedEventId) held.value = page
                val shown = held.value
                PlanDetailScreen(
                    state = shown,
                    actions =
                        PlanPageActions(
                            onBack = ::leavePlan,
                            onMore = { showActionsSheet = true },
                            onAddExpense = { onAddTaggedExpense(targetId) },
                            onReopen = { onReopenEvent(targetId) },
                            onExpense = onExpenseClick,
                            onRaiseLimit = { openEdit(targetId, raiseBudget = true) },
                            onSetBudget = {
                                tripBudgetRaw = shown?.budget?.raw.orEmpty()
                                tripCategoryRaw =
                                    shown
                                        ?.budget
                                        ?.categoryFields
                                        .orEmpty()
                                        .associate { it.id to it.raw }
                                showTripBudget = true
                            },
                            onAddRate = ::openRate,
                            onAddItem = { mustHave ->
                                val count = (shown?.items?.mustHave?.size ?: 0) + (shown?.items?.niceToHave?.size ?: 0)
                                itemForm =
                                    EventItemFormState(mustHave = mustHave, capReached = count >= MAX_PLAN_ITEMS_UI)
                                showItemSheet = true
                            },
                            onEditItem = { row ->
                                itemForm =
                                    EventItemFormState(
                                        itemId = row.id,
                                        title = row.title,
                                        costRaw = row.costRaw,
                                        mustHave = row.mustHave,
                                        bought = row.bought,
                                        hasRecordedExpense = row.hasRecordedExpense,
                                        categoryId = row.categoryId,
                                    )
                                showItemSheet = true
                            },
                            onRecordItem = { row -> onRecordItem(targetId, row) },
                            onConfirmItem = { row -> onConfirmItem(targetId, row.id) },
                            onReorderItems = { ids -> onReorderItems(targetId, ids) },
                            onAddFund = {
                                groupSheets.fundKey = "me"
                                groupSheets.fundRaw = ""
                                groupSheets.fund = true
                            },
                            onFundHistory = { showHistory = true },
                            onEditFriends = { openEdit(targetId) },
                            onEditPlan = { openEdit(targetId) },
                            onFriend = onOpenFriend,
                            onShareBalances = { onShareBalances(targetId) },
                        ),
                )
            }
        }

        if (showHistory) {
            history?.let { state ->
                FundHistoryScreen(
                    state = state,
                    readOnly = page?.closed != false,
                    onBack = { showHistory = false },
                    onExpense = onExpenseClick,
                    onRemove = { removeTarget = it },
                    onAddMoney = {
                        groupSheets.fundKey = "me"
                        groupSheets.fundRaw = ""
                        groupSheets.fund = true
                    },
                )
            }
        }

        ProBottomSheetHost(
            visible = showTripBudget,
            title = stringResource(R.string.trip_budget_title),
            onClose = { showTripBudget = false },
        ) {
            val planId = selectedEventId
            val trip = page?.budget
            if (planId != null) {
                TripBudgetSheetContent(
                    budgetRaw = tripBudgetRaw,
                    preview = trip?.preview,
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
                EventItemSheetContent(
                    form = form0,
                    onTitleChange = { itemForm = form0.copy(title = it) },
                    onCostChange = { itemForm = form0.copy(costRaw = it) },
                    onPriorityChange = { itemForm = form0.copy(mustHave = it) },
                    categories = itemCategories,
                    onCategoryChange = { itemForm = form0.copy(categoryId = it) },
                    currencyCode = page?.currencyCode ?: "USD",
                    onSave = {
                        val saved =
                            form0.copy(
                                title = form0.title.trim(),
                                categoryId = itemCategories.resolve(form0.categoryId),
                            )
                        onSaveItem(planId, form0.itemId, saved)
                        showItemSheet = false
                    },
                    onDelete = {
                        form0.itemId?.let { onDeleteItem(planId, it) }
                        showItemSheet = false
                    },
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
                    selectedEventId?.let { openEdit(it) }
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
                closed = page?.closed == true,
                onReopen = {
                    showActionsSheet = false
                    selectedEventId?.let(onReopenEvent)
                },
                rateLine =
                    page?.rate?.let { rate ->
                        rate.fields.singleOrNull()?.takeIf { it.prefill.isNotEmpty() }?.let {
                            stringResource(
                                R.string.plan_action_rate_current,
                                it.currency,
                                it.prefill,
                                rate.planCurrency,
                            )
                        }
                    },
                onRate =
                    page?.rate?.let {
                        {
                            showActionsSheet = false
                            openRate()
                        }
                    },
            )
        }

        GroupSheetsHost(
            planId = selectedEventId,
            group = page?.group,
            state = groupSheets,
            actions = groupActions,
        )

        ProBottomSheetHost(
            visible = showRate && page?.rate != null,
            title = stringResource(R.string.plan_rate_title),
            onClose = { showRate = false },
        ) {
            val rate = page?.rate
            val field = rate?.fields?.firstOrNull { it.currency == rateCurrency }
            val planId = selectedEventId
            if (rate != null && field != null && planId != null) {
                RateSheetContent(
                    rate = rate,
                    field = field,
                    raw = rateRaw,
                    onChange = { rateRaw = it },
                    onSave = {
                        onSaveRate(planId, field.currency, it)
                        showRate = false
                    },
                    onSelectCurrency = { code ->
                        rateCurrency = code
                        rateRaw =
                            rate.fields
                                .firstOrNull { it.currency == code }
                                ?.prefill
                                .orEmpty()
                    },
                )
            }
        }

        removeTarget?.let { entry ->
            ProAlertDialog(
                visible = true,
                icon = ProIconGlyph.Trash,
                iconTint = colors.danger,
                iconBackground = colors.dangerTint,
                title = stringResource(R.string.plan_fund_remove_title),
                body =
                    buildAnnotatedString {
                        append(
                            stringResource(R.string.plan_fund_remove_body, entry.amount, entry.name),
                        )
                    },
                confirmLabel = stringResource(R.string.plan_fund_remove_confirm),
                onConfirm = {
                    removeTarget = null
                    selectedEventId?.let { onRemoveFund(it, entry.entryId) }
                },
                dismissLabel = stringResource(R.string.event_actions_cancel),
                onDismiss = { removeTarget = null },
                confirmVariant = ProButtonVariant.Danger,
            )
        }

        FundPaidToast(
            mark = fundMarkToast,
            onChange = { planId, recordId ->
                groupActions.onSetPaidFromFund(planId, recordId, false)
                onFundToastDismiss()
            },
            onDismiss = onFundToastDismiss,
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
                onNameChange = { name ->
                    form =
                        form.copy(
                            name = name,
                            isDuplicateName = isDuplicate(name),
                            isArchivedName = isArchivedName(name),
                        )
                },
                focusBudget = focusBudget,
                onClearDates = { form = form.copy(hasDates = false) },
                onShowArchived = { showArchivedOverForm = true },
                onTypeChange = { trip, group -> form = form.copy(isTrip = trip, isGroup = group) },
                onBudgetChange = { raw -> form = form.copy(budgetRaw = raw, showBudgetError = false) },
                onFundChange = { key, raw -> form = form.copy(fundRaws = form.fundRaws + (key to raw)) },
                onItemsChange = { items -> form = form.copy(items = items) },
                onDescriptionChange = { text -> form = form.copy(description = text) },
                itemCategories = itemCategories,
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
                    if (!form.canSave || form.isArchivedName) {
                        form = form.copy(showBudgetError = true, isDuplicateName = isDuplicate(form.name))
                    } else {
                        val editingId = editingEventId
                        form = form.copy(saveFailed = false)
                        val f = form
                        val start = f.startEpochMillis.takeIf { f.hasDates }
                        val end = f.endEpochMillis.takeIf { f.hasDates }

                        // Keep the screen until the save is known, so the list never flashes before the plan.
                        fun done(id: String?) {
                            if (id == null) {
                                form = f.copy(saveFailed = true)
                            } else {
                                showCreate = false
                                editingEventId = null
                                if (editingId == null) openPlan(id)
                            }
                        }
                        when {
                            editingId != null ->
                                onUpdateEvent(
                                    editingId,
                                    f.name.trim(),
                                    f.budgetRaw,
                                    start,
                                    end,
                                    f.currencyCode,
                                    f.description,
                                ) { saved ->
                                    if (saved && f.isGroup) groupActions.onSetFriends(editingId, f.friends)
                                    done(editingId.takeIf { saved })
                                }
                            f.isGroup ->
                                groupActions.onCreate(
                                    GroupCreateRequest(
                                        f.name.trim(),
                                        f.friends,
                                        f.fundRaws,
                                        f.budgetRaw,
                                        start,
                                        end,
                                        f.currencyCode,
                                        f.description,
                                    ),
                                    ::done,
                                )
                            else ->
                                onCreateEvent(
                                    f.name.trim(),
                                    f.budgetRaw,
                                    start,
                                    end,
                                    f.isTrip,
                                    f.currencyCode,
                                    f.description,
                                ) { newId ->
                                    if (newId != null && f.items.isNotEmpty()) onCreateItems(newId, f.items)
                                    done(newId)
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
                            stringResource(
                                if (form.isTrip) R.string.trip_currency_title else R.string.plan_currency_title,
                            ),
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

        if (showCreate && showArchivedOverForm) {
            ArchivedPlansList(
                plans = archivedEvents,
                onBack = { showArchivedOverForm = false },
                onOpen = { id ->
                    showArchivedOverForm = false
                    showCreate = false
                    editingEventId = null
                    openPlan(id)
                },
                onUnarchive = onUnarchiveEvent,
            )
        }

        selectedEventId?.let { id ->
            val eventTitle = events.titleOf(id)
            ProAlertDialog(
                visible = showCloseConfirm,
                icon = ProIconGlyph.Close,
                iconTint = colors.danger,
                iconBackground = colors.dangerTint,
                title = stringResource(R.string.event_close_confirm_title, eventTitle),
                body =
                    buildAnnotatedString {
                        append(stringResource(R.string.event_close_confirm_body))
                        if (page?.group?.closeWarning == true) {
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
            val eventTitle = events.titleOf(id)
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
                    if (selectedEventId == id) leavePlan()
                    archiveTargetId = null
                },
                dismissLabel = stringResource(R.string.event_actions_cancel),
                onDismiss = { archiveTargetId = null },
                confirmVariant = ProButtonVariant.Warning,
            )
        }

        deleteTargetId?.let { id ->
            val eventTitle = events.titleOf(id)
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
                    if (selectedEventId == id) leavePlan()
                    deleteTargetId = null
                },
                dismissLabel = stringResource(R.string.event_actions_cancel),
                onDismiss = { deleteTargetId = null },
                confirmVariant = ProButtonVariant.Danger,
            )
        }

        ItemConfirmDialog(state = itemConfirm, actions = itemConfirmActions)

        DateRangePickerSheet(
            visible = showDatePicker,
            title =
                stringResource(
                    when {
                        form.isTrip -> R.string.trip_date_range_picker_title
                        form.isGroup -> R.string.group_date_range_picker_title
                        else -> R.string.event_date_range_picker_title
                    },
                ),
            initial = form.dateSpan(),
            kind = DateRangeKind.Plan,
            onUse = { form = form.withDates(it) },
            onClear = { form = form.copy(hasDates = false) },
            onDismiss = { showDatePicker = false },
        )
    }
}

private const val MAX_PLAN_ITEMS_UI = 50
private const val PICKER_CURRENCY = "currency"

private fun List<EventBudgetCardState>.titleOf(id: String): String = firstOrNull { it.id == id }?.title.orEmpty()

/** The open plan: [page] is null while it loads; [missing] once the plan no longer exists. */
data class PlanPageState(
    val page: PlanPageUi? = null,
    val missing: Boolean = false,
)

/** An expense was marked as paid from the group's fund: (plan id, record id). */
@Composable
private fun FundPaidToast(
    mark: Pair<String, String>?,
    onChange: (planId: String, recordId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val currentOnChange by rememberUpdatedState(onChange)
    val text = stringResource(R.string.group_fund_paid_toast)
    val change = stringResource(R.string.group_fund_change)
    val toast =
        if (mark == null) {
            null
        } else {
            remember(mark) {
                val action = ProToastAction(change) { currentOnChange(mark.first, mark.second) }
                ProToastData(ProToastKind.Done, text, action = action)
            }
        }
    ProToastHost(toast = toast, onDismiss = onDismiss)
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
