package com.arduia.expense.feature.plan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.SameName
import com.arduia.expense.domain.byCurrency
import com.arduia.expense.feature.plan.ui.EventsFlow
import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.PlanPageState
import com.arduia.expense.feature.plan.ui.events.ItemCategories
import com.arduia.expense.feature.plan.ui.events.ItemConfirmActions
import com.arduia.expense.feature.plan.ui.groupcosts.GroupActions
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFriendOption
import com.arduia.expense.feature.plan.ui.links.PartOfCard
import com.arduia.expense.feature.plan.ui.preview.EventBalanceUi
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.EventBudgetCardState
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.connectedOnLabel
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.koinInject

/**
 * An expense being recorded from a plan; [knownRecordIds] lets the next new record of the plan be found.
 * With an [itemId] the record is linked to that item; without one (a Group cost) it may be paid from the fund (S8).
 */
data class PlanItemRecordRequest(
    val planId: String,
    val itemId: String?,
    val knownRecordIds: Set<String>,
)

interface PlansFeatureEntry {
    @Composable
    fun PlansTab(
        plans: List<Plan>,
        onTabSelected: (HomeNavTab) -> Unit,
        onAddClick: () -> Unit,
        records: List<FinanceRecord> = emptyList(),
        categoryNames: Map<String, String> = emptyMap(),
        modifier: Modifier = Modifier,
        initialSelectedPlanId: String? = null,
        onAddTaggedExpense: (planId: String) -> Unit = { onAddClick() },
        onExpenseClick: (recordId: String) -> Unit = {},
        homeCurrencySymbol: String = "$",
        homeCurrency: CurrencyCode = CurrencyCode("USD"),
        isLoading: Boolean = false,
        planBalances: Map<String, List<EventBalanceUi>> = emptyMap(),
        onShareBalances: (planId: String) -> Unit = {},
        /** [categoryId] is null when the expense is not for an item. */
        onRecordItem: (PlanItemRecordRequest, title: String, costRaw: String, categoryId: String?) -> Unit =
            { _, _, _, _ -> },
        itemCategories: ItemCategories = ItemCategories(),
        pendingItemRecord: PlanItemRecordRequest? = null,
        onItemRecordLinked: () -> Unit = {},
        onOpenFriend: (personKey: String) -> Unit = {},
        onOpenPlan: ((planId: String) -> Unit)? = null,
        onLeavePlan: (() -> Unit)? = null,
    )

    /** The "Part of" card of an expense that belongs to a plan (REQ-PLN-5 R14). */
    @Composable
    fun PartOfPlan(
        record: FinanceRecord,
        onOpenPlan: (planId: String) -> Unit,
        modifier: Modifier = Modifier,
    )

    /** The plans the friend is in (REQ-PLN-5 R18, R19); null while they load. */
    @Composable
    fun friendPlans(personKey: String): List<FriendPlanSummary>?

    /** Ids of the expenses recorded for a Must-have / Nice-to-have item (REQ-PLN-1 E5). */
    @Composable
    fun itemLinkedRecordIds(): Set<String>
}

internal class PlansFeatureEntryImpl : PlansFeatureEntry {
    @Composable
    override fun PartOfPlan(
        record: FinanceRecord,
        onOpenPlan: (planId: String) -> Unit,
        modifier: Modifier,
    ) {
        val planId = (record.link as? RecordLink.ToPlan)?.planId ?: return
        val observeDetail: ObservePlanDetail = koinInject()
        val groupUseCases: GroupUseCases = koinInject()
        val scope = rememberCoroutineScope()
        val resources = androidx.compose.ui.platform.LocalContext.current.resources
        val state =
            key(planId) {
                remember { observeDetail(planId) }.collectAsState(initial = PlanDetailState.Loading).value
            }
        val detail = (state as? PlanDetailState.Loaded)?.detail ?: return
        val card = partOf(detail, record.id.value, resources) ?: return
        PartOfCard(
            state = card,
            onOpen = onOpenPlan,
            onSetPaidFromFund = { paid ->
                scope.launch {
                    if (paid) {
                        groupUseCases.markPaidFromFund(planId, record.id.value)
                    } else {
                        groupUseCases.unmarkPaidFromFund(planId, record.id.value)
                    }
                }
            },
            modifier = modifier,
        )
    }

    @Composable
    override fun friendPlans(personKey: String): List<FriendPlanSummary>? {
        val planRepo: PlanRepository = koinInject()
        val groupObserver: GroupObserver = koinInject()
        val resources = androidx.compose.ui.platform.LocalContext.current.resources
        val plans = remember { planRepo.observeAll() }.collectAsState(initial = null).value ?: return null
        val groupIds = remember(plans) { plans.filter { it.type == PlanType.GROUP }.map { it.id } }
        val snapshots =
            key(groupIds) { remember { groupObserver.observe(groupIds) }.collectAsState(initial = null).value }
        return snapshots?.let { friendPlans(personKey, plans, it, resources) }
    }

    @Composable
    override fun itemLinkedRecordIds(): Set<String> {
        val itemUseCases: PlanItemUseCases = koinInject()
        val items by remember { itemUseCases.observeAll() }.collectAsState(initial = emptyList())
        return remember(items) { items.mapNotNull { it.linkedRecordId }.toSet() }
    }

    @Composable
    override fun PlansTab(
        plans: List<Plan>,
        onTabSelected: (HomeNavTab) -> Unit,
        onAddClick: () -> Unit,
        records: List<FinanceRecord>,
        categoryNames: Map<String, String>,
        modifier: Modifier,
        initialSelectedPlanId: String?,
        onAddTaggedExpense: (planId: String) -> Unit,
        onExpenseClick: (recordId: String) -> Unit,
        homeCurrencySymbol: String,
        homeCurrency: CurrencyCode,
        isLoading: Boolean,
        planBalances: Map<String, List<EventBalanceUi>>,
        onShareBalances: (planId: String) -> Unit,
        onRecordItem: (PlanItemRecordRequest, title: String, costRaw: String, categoryId: String?) -> Unit,
        itemCategories: ItemCategories,
        pendingItemRecord: PlanItemRecordRequest?,
        onItemRecordLinked: () -> Unit,
        onOpenFriend: (personKey: String) -> Unit,
        onOpenPlan: ((planId: String) -> Unit)?,
        onLeavePlan: (() -> Unit)?,
    ) {
        val scope = rememberCoroutineScope()
        val useCases: PlanUseCases = koinInject()
        val itemUseCases: PlanItemUseCases = koinInject()
        val allItems by remember { itemUseCases.observeAll() }.collectAsState(initial = emptyList())
        val tripUseCases: TripBudgetUseCases = koinInject()
        val planRepo: PlanRepository = koinInject()
        val observeDetail: ObservePlanDetail = koinInject()
        val resources = androidx.compose.ui.platform.LocalContext.current.resources
        val rates by remember { planRepo.observeAllRates() }.collectAsState(initial = emptyList())
        val groupObserver: GroupObserver = koinInject()
        val groupUseCases: GroupUseCases = koinInject()
        val friendRepo: FriendRepository = koinInject()
        val youLabel = stringResource(R.string.group_you)
        val groupIds = remember(plans) { plans.filter { it.type == PlanType.GROUP }.map { it.id } }
        val snapshots by remember(groupIds) { groupObserver.observe(groupIds) }.collectAsState(initial = emptyMap())
        val friends by remember { friendRepo.observeAll() }.collectAsState(initial = emptyList())
        val friendNames = remember(friends) { friends.associate { it.key to it.name } }

        fun nameFor(key: String) = if (key == ME_KEY) youLabel else friendNames[key] ?: PersonKey.nameIn(key)
        var fundToast by remember { mutableStateOf<Pair<String, String>?>(null) }
        androidx.compose.runtime.LaunchedEffect(pendingItemRecord, records, allItems, snapshots) {
            val pending = pendingItemRecord ?: return@LaunchedEffect
            val fresh =
                records.firstOrNull { r ->
                    r.id.value !in pending.knownRecordIds &&
                        (r.link as? RecordLink.ToPlan)?.planId?.value == pending.planId
                } ?: return@LaunchedEffect
            val itemId = pending.itemId
            if (itemId != null) {
                allItems.firstOrNull { it.id == itemId }?.let { itemUseCases.linkRecord(it, fresh.id.value) }
                onItemRecordLinked()
                return@LaunchedEffect
            }
            val plan = plans.firstOrNull { it.id.value == pending.planId }
            val snap = plan?.let { snapshots[it.id] } ?: return@LaunchedEffect
            val linkedBefore =
                records.filter { r ->
                    (r.link as? RecordLink.ToPlan)?.planId == plan.id &&
                        r.id != fresh.id
                }
            // S8 — paid from the fund only while the fund still had money before this expense.
            val planRates = rates.filter { it.planId == plan.id }.byCurrency()
            if (groupMoney(plan, snap, linkedBefore, planRates).fundLeftCents > 0) {
                if (groupUseCases.markPaidFromFund(plan.id, fresh.id.value) is GroupResult.Done) {
                    fundToast = plan.id.value to fresh.id.value
                }
            }
            onItemRecordLinked()
        }
        val labels = rememberPlanLabels()
        val noLimit = stringResource(R.string.plan_no_limit)

        val summaries = remember(plans, records, rates) { summarize(plans, records, rates) }
        val linkedByPlan =
            remember(records) {
                records
                    .filter { it.link is RecordLink.ToPlan }
                    .groupBy { (it.link as RecordLink.ToPlan).planId.value }
            }
        // The legacy list screen shows Active then Closed (PC5 order); archived plans stay reachable by id.
        val visible = filterAndSort(summaries, PlanHubFilter.ALL)

        fun extrasOf(summary: com.arduia.expense.feature.plan.PlanSummary): PlanCardExtras {
            val plan = summary.plan
            val own = linkedByPlan[plan.id.value].orEmpty()
            return when (plan.type) {
                PlanType.TRIP -> {
                    val start = plan.startDate?.let(LocalDate::parse)
                    val end = plan.endDate?.let(LocalDate::parse)
                    val o =
                        computeTripOverview(
                            own.map { r ->
                                TripExpense(localDateOf(r.recordedAtEpochMillis), r.money.amount.valueInCents)
                            },
                            start,
                            end,
                            plan.limitCents,
                            localDateOf(System.currentTimeMillis()),
                        )
                    PlanCardExtras(tripDays = o.dayCount, paceOver = o.overPaceCents?.let { it > 0 })
                }
                PlanType.GROUP ->
                    PlanCardExtras(
                        fundLeftCents =
                            snapshots[plan.id]?.let {
                                groupMoney(
                                    plan,
                                    it,
                                    own,
                                    rates
                                        .filter { r ->
                                            r.planId == plan.id
                                        }.byCurrency(),
                                ).fundLeftCents
                            },
                    )
                PlanType.EVENT -> PlanCardExtras()
            }
        }

        fun cardOf(summary: com.arduia.expense.feature.plan.PlanSummary) =
            summary.toCardState(
                symbol = CurrencyCatalog.symbolFor(summary.plan.currency.code),
                labels = labels,
                noLimit = noLimit,
                extras = extrasOf(summary),
            )
        val cards = visible.map(::cardOf)
        val archivedCards = archivedPlans(summaries).map(::cardOf)
        val groupActions =
            GroupActions(
                onCreate = { request, onCreated ->
                    scope.launch {
                        val keys = request.friends.map { it.key }

                        fun cents(raw: String?) =
                            raw?.let {
                                com.arduia.expense.domain.Amount
                                    .parseOrNull(it)
                                    ?.valueInCents
                            }
                        val fund = fundOf(request, keys) + (ME_KEY to (cents(request.fundRaws[ME_KEY]) ?: 0L))
                        val result =
                            groupUseCases.create(
                                request.name,
                                CurrencyCode(request.currencyCode),
                                keys,
                                fund,
                                limitCents = cents(request.budgetRaw),
                                startDate = request.startEpochMillis?.toIsoDate(),
                                endDate = request.endEpochMillis?.toIsoDate(),
                                description = request.description,
                            )
                        onCreated((result as? GroupResult.Done)?.planId?.value)
                    }
                },
                onAddFund = { planId, key, raw ->
                    val c =
                        com.arduia.expense.domain.Amount
                            .parseOrNull(raw)
                            ?.valueInCents
                    if (c != null) scope.launch { groupUseCases.addFund(PlanId(planId), key, c) }
                },
                onSetPaidFromFund = { planId, recordId, paid ->
                    scope.launch {
                        if (paid) {
                            groupUseCases.markPaidFromFund(PlanId(planId), recordId)
                        } else {
                            groupUseCases.unmarkPaidFromFund(PlanId(planId), recordId)
                        }
                    }
                },
                onSetFriends = { planId, chosen ->
                    val snap = snapshots[PlanId(planId)]
                    if (snap != null) {
                        scope.launch {
                            var people = snap.people
                            snap.people
                                .filter { p ->
                                    p.personKey != ME_KEY && chosen.none { it.key == p.personKey }
                                }.forEach { p ->
                                    if (groupUseCases.removeFriend(
                                            PlanId(planId),
                                            people,
                                            p.personKey,
                                            snap.isInUse(p.personKey),
                                        ) is GroupResult.Done
                                    ) {
                                        people = people.filter { it.personKey != p.personKey }
                                    }
                                }
                            chosen.filter { c -> people.none { it.personKey == c.key } }.forEach { c ->
                                if (groupUseCases.addFriend(PlanId(planId), people, c.key) is GroupResult.Done) {
                                    people = people +
                                        com.arduia.expense.domain
                                            .PlanPerson(PlanId(planId), c.key)
                                }
                            }
                        }
                    }
                },
            )
        val editForms =
            plans.associate { p ->
                val people = snapshots[p.id]?.people.orEmpty().filter { it.personKey != ME_KEY }
                p.id.value to
                    p.toEditForm().copy(
                        friends = people.map { GroupFriendOption(it.personKey, nameFor(it.personKey)) },
                        lockedFriendKeys =
                            people
                                .map { it.personKey }
                                .filter {
                                    snapshots[p.id]?.isInUse(
                                        it,
                                    ) == true
                                }.toSet(),
                        currencyLocked = linkedByPlan[p.id.value].orEmpty().isNotEmpty(),
                    )
            }
        val recentCurrencies =
            remember(plans, homeCurrency) {
                (
                    listOf(homeCurrency.code) +
                        plans.sortedByDescending { it.createdAtEpochMillis }.map { it.currency.code }
                ).distinct()
                    .take(RECENT_CURRENCIES)
            }
        val connectRepository: ConnectRepository = koinInject()
        val links by remember { connectRepository.observe() }.collectAsState(initial = emptyList())
        val friendOptions =
            remember(friends, links) {
                val days = SameName.connectedDays(friends, links)
                friends.map { friend ->
                    val caption = if (friend.key in days) connectedOnLabel(resources, days[friend.key]) else null
                    FriendOption(friend.key, friend.name, caption)
                }
            }
        val recentFriendKeys =
            remember(snapshots) {
                snapshots.values.flatMap { s -> s.people.map { it.personKey } }.toSet() -
                    ME_KEY
            }

        fun detailFor(state: PlanDetailState): PlanDetail? = (state as? PlanDetailState.Loaded)?.detail

        @Composable
        fun detailState(planId: String): PlanDetailState =
            key(planId) {
                remember { observeDetail(PlanId(planId)) }.collectAsState(initial = PlanDetailState.Loading).value
            }

        val confirm = rememberItemConfirmHolder(scope)
        val confirmState by confirm.state.collectAsState()
        var confirmPage by remember { mutableStateOf<ItemConfirmPage?>(null) }

        fun planCurrency(planId: String?): String = (plans.firstOrNull { it.id.value == planId }?.currency ?: homeCurrency).code

        fun recordItem(
            planId: String,
            itemId: String,
            title: String,
            costRaw: String,
            categoryId: String?,
        ) = onRecordItem(
            PlanItemRecordRequest(planId, itemId, records.map { it.id.value }.toSet()),
            title,
            costRaw,
            itemCategories.resolve(categoryId),
        )

        val builder = PlanPageBuilder(resources, categoryNames, friendNames)
        EventsFlow(
            onTabSelected = onTabSelected,
            onAddClick = onAddClick,
            events = cards,
            planPage = { planId ->
                val state = detailState(planId)
                LaunchedEffect(state, homeCurrency) {
                    if (state == PlanDetailState.Loading) return@LaunchedEffect
                    confirmPage = detailFor(state)?.confirmPage(homeCurrency)
                    confirm.onPage(confirmPage)
                }
                PlanPageState(
                    page = detailFor(state)?.let { builder.page(it).copy(balances = planBalances[planId].orEmpty()) },
                    missing = state is PlanDetailState.Missing,
                )
            },
            fundHistory = { planId -> detailFor(detailState(planId))?.let(builder::fundHistoryOf) },
            onReopenEvent = { id -> scope.launch { useCases.reopen(PlanId(id)) } },
            onRemoveFund = { planId, entryId -> scope.launch { groupUseCases.removeFund(PlanId(planId), entryId) } },
            onSaveRate = { planId, currency, micros ->
                scope.launch { planRepo.setRate(PlanRate(PlanId(planId), CurrencyCode(currency), micros)) }
            },
            onOpenFriend = onOpenFriend,
            groupActions = groupActions,
            archivedEvents = archivedCards,
            onUnarchiveEvent = { id -> scope.launch { useCases.unarchive(PlanId(id)) } },
            onShareBalances = onShareBalances,
            eventEditForms = editForms,
            recentCurrencies = recentCurrencies,
            friendOptions = friendOptions,
            recentFriendKeys = recentFriendKeys,
            onNewFriend = { name, onSaved ->
                scope.launch {
                    (friendRepo.ensure(name) as? Result.Success)?.data?.let { onSaved(FriendOption(it.key, it.name)) }
                }
            },
            fundMarkToast = fundToast,
            onFundToastDismiss = { fundToast = null },
            onCreateEvent = { name, budgetRaw, startMillis, endMillis, isTrip, currencyCode, description, onCreated ->
                scope.launch {
                    val cents =
                        com.arduia.expense.domain.Amount
                            .parseOrNull(budgetRaw)
                            ?.valueInCents
                    val result =
                        useCases.create(
                            if (isTrip) PlanType.TRIP else PlanType.EVENT,
                            name,
                            CurrencyCode(currencyCode),
                            cents,
                            startMillis?.toIsoDate(),
                            endMillis?.toIsoDate(),
                            description,
                        )
                    onCreated((result as? PlanSaveResult.Saved)?.id?.value)
                }
            },
            onCreateItems = { planId, drafts ->
                scope.launch {
                    var added = emptyList<com.arduia.expense.domain.PlanItem>()
                    drafts.forEach { d ->
                        val cents =
                            com.arduia.expense.domain.Amount
                                .parseOrNull(d.costRaw)
                                ?.valueInCents
                        val priority = if (d.mustHave) ItemPriority.MUST_HAVE else ItemPriority.NICE_TO_HAVE
                        val result =
                            itemUseCases.add(
                                PlanId(planId),
                                added,
                                d.title,
                                cents,
                                priority,
                                categoryId = d.categoryId,
                            )
                        if (result is ItemSaveResult.Saved) added = added + result.item
                    }
                }
            },
            onRecordItem = { planId, item ->
                recordItem(planId, item.id, item.title, item.costRaw, item.categoryId)
            },
            itemCategories = itemCategories,
            onConfirmItem = { planId, itemId ->
                confirmPage?.takeIf { it.planId.value == planId }?.let { confirm.open(it, itemId) }
            },
            itemConfirm = confirmState?.toUi(planCurrency(confirmState?.planId), itemCategories),
            itemConfirmActions =
                ItemConfirmActions(
                    onSaveExpenseChange = confirm::setSaveExpense,
                    onAmountChange = confirm::setAmount,
                    onDismiss = confirm::dismiss,
                    onConfirm = {
                        confirm.confirm(homeCurrency, itemCategories::resolve) {
                            val costRaw = it.fixedCents?.let(::centsToRaw) ?: it.amountRaw
                            recordItem(it.planId, it.itemId, it.title, costRaw, it.categoryId)
                        }
                    },
                ),
            onUpdateEvent = { id, name, budgetRaw, startMillis, endMillis, currencyCode, description, onSaved ->
                scope.launch {
                    val cents =
                        com.arduia.expense.domain.Amount
                            .parseOrNull(budgetRaw)
                            ?.valueInCents
                    val result =
                        useCases.edit(
                            PlanId(id),
                            name,
                            cents,
                            startMillis?.toIsoDate(),
                            endMillis?.toIsoDate(),
                            CurrencyCode(currencyCode),
                            hasLinkedExpenses = linkedByPlan[id].orEmpty().isNotEmpty(),
                            description = description,
                        )
                    onSaved(result is PlanSaveResult.Saved)
                }
            },
            onCloseEvent = { id -> scope.launch { useCases.close(PlanId(id)) } },
            onSetTripBudget = { planId, budgetRaw, plannedRaw ->
                scope.launch {
                    val cents =
                        com.arduia.expense.domain.Amount
                            .parseOrNull(budgetRaw)
                            ?.valueInCents
                    val plan = plans.firstOrNull { it.id.value == planId }
                    if (cents != null && plan != null) {
                        val planned =
                            plannedRaw
                                .mapNotNull { (id, raw) ->
                                    com.arduia.expense.domain.Amount
                                        .parseOrNull(raw)
                                        ?.valueInCents
                                        ?.let { id to it }
                                }.toMap()
                        tripUseCases.setBudget(plan.id, cents, plan.tripCurrency ?: plan.currency, planned)
                    }
                }
            },
            onRemoveTripBudget = { planId -> scope.launch { tripUseCases.removeBudget(PlanId(planId)) } },
            onSaveItem = { planId, itemId, itemForm ->
                scope.launch {
                    val cents =
                        com.arduia.expense.domain.Amount
                            .parseOrNull(itemForm.costRaw)
                            ?.valueInCents
                    val priority = if (itemForm.mustHave) ItemPriority.MUST_HAVE else ItemPriority.NICE_TO_HAVE
                    val current = allItems.filter { it.planId.value == planId }
                    val existing = current.firstOrNull { it.id == itemId }
                    if (existing != null) {
                        itemUseCases.edit(
                            existing,
                            itemForm.title,
                            cents,
                            priority,
                            categoryId = itemForm.categoryId,
                        )
                    } else {
                        itemUseCases.add(
                            PlanId(planId),
                            current,
                            itemForm.title,
                            cents,
                            priority,
                            categoryId = itemForm.categoryId,
                        )
                    }
                }
            },
            onDeleteItem = { _, itemId ->
                allItems.firstOrNull { it.id == itemId }?.let { scope.launch { itemUseCases.delete(it) } }
            },
            onReorderItems = { planId, orderedIds ->
                scope.launch { itemUseCases.reorder(allItems.filter { it.planId.value == planId }, orderedIds) }
            },
            onArchiveEvent = { id -> scope.launch { useCases.archive(PlanId(id)) } },
            onDeleteEvent = { id -> scope.launch { useCases.delete(PlanId(id)) } },
            initialSelectedEventId = initialSelectedPlanId,
            onOpenPlan = onOpenPlan,
            onLeavePlan = onLeavePlan,
            onAddTaggedExpense = { planId ->
                if (plans.firstOrNull { it.id.value == planId }?.type == PlanType.GROUP) {
                    onRecordItem(PlanItemRecordRequest(planId, null, records.map { it.id.value }.toSet()), "", "", null)
                } else {
                    onAddTaggedExpense(planId)
                }
            },
            onExpenseClick = onExpenseClick,
            isLoading = isLoading,
            modifier = modifier,
        )
    }
}

object PlansFeatureUi : PlansFeatureEntry by PlansFeatureEntryImpl()

internal data class PlanLabels(
    val statusActive: String,
    val statusClosed: String,
    val remaining: String,
    val finalRemaining: String,
    val overBudget: String,
    val finalOverBudget: String,
    val spent: String,
    val limit: String,
    val limitOf: (String) -> String,
    val final: String,
    val left: (String) -> String,
    val over: (String) -> String,
    val closedOn: (String) -> String,
    val card: PlanCardLabels = PlanCardLabels(),
) {
    fun summaryEyebrow(
        isClosed: Boolean,
        isOver: Boolean,
    ): String =
        when {
            isClosed && isOver -> finalOverBudget
            isClosed -> finalRemaining
            isOver -> overBudget
            else -> remaining
        }
}

@Composable
private fun rememberPlanLabels(): PlanLabels {
    val limitOf = stringResource(R.string.event_budget_of, "%s")
    val left = stringResource(R.string.event_card_left, "%s")
    val over = stringResource(R.string.event_card_over, "%s")
    val closed = stringResource(R.string.event_card_closed, "%s")
    return PlanLabels(
        statusActive = stringResource(R.string.event_status_active),
        statusClosed = stringResource(R.string.event_status_closed),
        remaining = stringResource(R.string.event_remaining),
        finalRemaining = stringResource(R.string.event_final_remaining),
        overBudget = stringResource(R.string.event_over_budget_eyebrow),
        finalOverBudget = stringResource(R.string.event_final_over_budget),
        spent = stringResource(R.string.event_spent_label),
        limit = stringResource(R.string.event_budget_label),
        limitOf = { limitOf.replace("%s", it) },
        final = stringResource(R.string.event_ring_final),
        left = { left.replace("%s", it) },
        over = { over.replace("%s", it) },
        closedOn = { closed.replace("%s", it) },
        card = rememberPlanCardLabels(),
    )
}

/** Hub card and detail eyebrow words per plan type (REQ-PLN-4 hub cards). */
internal data class PlanCardLabels(
    val event: String = "Event",
    val trip: String = "Trip",
    val group: String = "Group",
    val groupLong: String = "Group cost",
    val overPill: String = "Over",
    val left: String = "left",
    val over: String = "over",
    val leftOnPace: String = "left · on pace",
    val leftOverPace: String = "left · over pace",
    val spent: String = "spent",
    val spentDays: (Int) -> String = { "spent · $it days" },
    val fundLeft: String = "left in the fund",
    val onPace: String = "ON PACE",
    val overPace: String = "OVER PACE",
) {
    fun pill(type: PlanType): String =
        when (type) {
            PlanType.EVENT -> event
            PlanType.TRIP -> trip
            PlanType.GROUP -> group
        }

    fun caption(c: PlanCardSummary): String =
        when (c.line) {
            PlanCardLine.LEFT -> left
            PlanCardLine.LEFT_ON_PACE -> leftOnPace
            PlanCardLine.LEFT_OVER_PACE -> leftOverPace
            PlanCardLine.OVER -> over
            PlanCardLine.FUND_LEFT -> fundLeft
            PlanCardLine.SPENT_DAYS -> spentDays(c.days ?: 0)
            PlanCardLine.SPENT -> spent
        }

    fun eyebrowType(type: PlanType): String =
        when (type) {
            PlanType.EVENT -> event
            PlanType.TRIP -> trip
            PlanType.GROUP -> groupLong
        }.uppercase()
}

@Composable
private fun rememberPlanCardLabels(): PlanCardLabels {
    val res = androidx.compose.ui.platform.LocalContext.current.resources
    return PlanCardLabels(
        event = stringResource(R.string.plan_type_event),
        trip = stringResource(R.string.plan_type_trip),
        group = stringResource(R.string.plan_pill_group),
        groupLong = stringResource(R.string.plan_type_group),
        overPill = stringResource(R.string.plan_pill_over),
        left = stringResource(R.string.plan_card_left),
        over = stringResource(R.string.plan_card_over),
        leftOnPace = stringResource(R.string.plan_card_left_on_pace),
        leftOverPace = stringResource(R.string.plan_card_left_over_pace),
        spent = stringResource(R.string.plan_card_spent),
        spentDays = { n -> res.getQuantityString(R.plurals.plan_card_spent_days, n, n) },
        fundLeft = stringResource(R.string.plan_card_fund_left),
        onPace = stringResource(R.string.plan_eyebrow_on_pace),
        overPace = stringResource(R.string.plan_eyebrow_over_pace),
    )
}

private const val FULL_PERCENT = 100
private const val RECENT_CURRENCIES = 5

private fun Long.toIsoDate(): String =
    Instant
        .fromEpochMilliseconds(this)
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date
        .toString()

private fun String.toEpochMillis(): Long = LocalDate.parse(this).atStartOfDayIn(localZone()).toEpochMilliseconds()

private fun localZone(): TimeZone = TimeZone.currentSystemDefault()

private fun Plan.dateRangeLabel(noDates: String = ""): String {
    val s = startDate?.toEpochMillis()
    val e = endDate?.toEpochMillis()
    return if (s == null || e == null) {
        noDates
    } else if (s == e) {
        PlatformDateFormatter.shortDateLabel(s)
    } else {
        "${PlatformDateFormatter.shortDateLabel(s)} — ${PlatformDateFormatter.shortDateLabel(e)}"
    }
}

private fun Plan.toEditForm(): EventCreateFormState {
    val s = startDate?.toEpochMillis() ?: System.currentTimeMillis()
    val e = endDate?.toEpochMillis() ?: s
    return EventCreateFormState(
        hasDates = startDate != null,
        name = name,
        budgetRaw = limitCents?.let(::centsToRaw).orEmpty(),
        startLabel = PlatformDateFormatter.shortDateLabel(s),
        endLabel = PlatformDateFormatter.shortDateLabel(e),
        startEpochMillis = s,
        endEpochMillis = e,
        isTrip = type == PlanType.TRIP,
        isGroup = type == PlanType.GROUP,
        currencyCode = currency.code,
        isEdit = true,
        description = description.orEmpty(),
    )
}

/** What a hub card needs beyond the summary: trip length and pace, and the group fund left. */
internal data class PlanCardExtras(
    val tripDays: Int? = null,
    val paceOver: Boolean? = null,
    val fundLeftCents: Long? = null,
)

private fun PlanSummary.toCardState(
    symbol: String,
    labels: PlanLabels,
    noLimit: String,
    extras: PlanCardExtras = PlanCardExtras(),
): EventBudgetCardState {
    val p = progress
    val closed = plan.status == PlanStatus.CLOSED
    val range = plan.dateRangeLabel()
    val card = labels.card
    val c = planCardSummary(this, extras.tripDays, extras.paceOver, extras.fundLeftCents)
    val caption = card.caption(c)
    return EventBudgetCardState(
        typeGlyph = PlanKind.of(plan.type == PlanType.TRIP, plan.type == PlanType.GROUP).glyph,
        typeLabel = card.pill(plan.type),
        overPillLabel = card.overPill,
        amountLabel = AmountInput.formatMoney(c.amountCents, symbol),
        amountCaption = caption,
        hasRing = c.showsRing,
        id = plan.id.value,
        title = plan.name,
        dateRange = if (closed) labels.closedOn(range) else range,
        spentLabel = AmountInput.formatMoney(spentCents, symbol),
        budgetLabel = p?.let { labels.limitOf(AmountInput.formatMoney(it.limitCents, symbol)) } ?: noLimit,
        progress = (p?.ratio ?: 0.0).toFloat().coerceIn(0f, 1f),
        isOverBudget = p?.exceeded == true,
        overAmountLabel = p?.takeIf { it.exceeded }?.let { AmountInput.formatMoney(-it.leftCents, symbol) },
        overBudgetPercent = p?.takeIf { it.exceeded }?.let { it.percent - FULL_PERCENT } ?: 0,
        remainingLabel =
            p?.let {
                if (it.leftCents <
                    0
                ) {
                    labels.over(AmountInput.formatMoney(-it.leftCents, symbol))
                } else {
                    labels.left(AmountInput.formatMoney(it.leftCents, symbol))
                }
            },
        isClosed = closed,
    )
}
