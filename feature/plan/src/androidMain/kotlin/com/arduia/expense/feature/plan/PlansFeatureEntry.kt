package com.arduia.expense.feature.plan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.domain.PlanItem
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.feature.plan.ui.EventsFlow
import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.events.EventItemUi
import com.arduia.expense.feature.plan.ui.events.EventItemsUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupActions
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFriendOption
import com.arduia.expense.feature.plan.ui.preview.EventBalanceUi
import com.arduia.expense.feature.plan.ui.preview.EventCreateFormState
import com.arduia.expense.feature.plan.ui.preview.EventDetailUiState
import com.arduia.expense.feature.plan.ui.preview.EventLinkedExpenseUi
import com.arduia.expense.feature.plan.ui.preview.PlanRecapUi
import com.arduia.expense.feature.plan.ui.trips.CategoryPlanFieldUi
import com.arduia.expense.feature.plan.ui.trips.PlannedRowUi
import com.arduia.expense.feature.plan.ui.trips.TripDayUi
import com.arduia.expense.feature.plan.ui.trips.TripUi
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.EventBudgetCardState
import com.arduia.expense.ui.design.EventBudgetSummaryState
import com.arduia.expense.ui.design.EventBudgetTone
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.expenseCategoryLabel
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
        onRecordItem: (PlanItemRecordRequest, title: String, costRaw: String) -> Unit = { _, _, _ -> },
        pendingItemRecord: PlanItemRecordRequest? = null,
        onItemRecordLinked: () -> Unit = {},
    )

    /** Ids of the expenses recorded for a Must-have / Nice-to-have item (REQ-PLN-1 E5). */
    @Composable
    fun itemLinkedRecordIds(): Set<String>
}

internal class PlansFeatureEntryImpl : PlansFeatureEntry {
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
        onRecordItem: (PlanItemRecordRequest, title: String, costRaw: String) -> Unit,
        pendingItemRecord: PlanItemRecordRequest?,
        onItemRecordLinked: () -> Unit,
    ) {
        val scope = rememberCoroutineScope()
        val useCases: PlanUseCases = koinInject()
        val itemUseCases: PlanItemUseCases = koinInject()
        val allItems by remember { itemUseCases.observeAll() }.collectAsState(initial = emptyList())
        val itemLabels = rememberItemLabels()
        val tripUseCases: TripBudgetUseCases = koinInject()
        val tripLabels = rememberTripLabels()
        val groupObserver: GroupObserver = koinInject()
        val groupUseCases: GroupUseCases = koinInject()
        val friendRepo: FriendRepository = koinInject()
        val groupLabels = rememberGroupLabels()
        val groupIds = remember(plans) { plans.filter { it.type == PlanType.GROUP }.map { it.id } }
        val snapshots by remember(groupIds) { groupObserver.observe(groupIds) }.collectAsState(initial = emptyMap())
        val friends by remember { friendRepo.observeAll() }.collectAsState(initial = emptyList())
        val friendNames = remember(friends) { friends.associate { it.key to it.name } }

        fun nameFor(key: String) = if (key == ME_KEY) groupLabels.you else friendNames[key] ?: key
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
            val linkedBefore = records.filter { r -> (r.link as? RecordLink.ToPlan)?.planId == plan.id && r.id != fresh.id }
            // S8 — paid from the fund only while the fund still had money before this expense.
            if (groupMoney(plan, snap, linkedBefore).fundLeftCents > 0) {
                if (groupUseCases.markPaidFromFund(plan.id, fresh.id.value) is GroupResult.Done) {
                    fundToast = plan.id.value to fresh.id.value
                }
            }
            onItemRecordLinked()
        }
        val planRepo: com.arduia.expense.data.PlanRepository = koinInject()
        var tripPlans by remember { mutableStateOf(emptyMap<String, Map<String, Long>>()) }
        androidx.compose.runtime.LaunchedEffect(plans) {
            tripPlans =
                plans.filter { it.type == PlanType.TRIP }.associate { p ->
                    p.id.value to ((planRepo.getTripCategoryPlans(p.id) as? com.arduia.expense.data.Result.Success)?.data.orEmpty())
                }
        }
        val labels = rememberPlanLabels()
        val noLimit = stringResource(R.string.plan_no_limit)

        val summaries = remember(plans, records) { summarize(plans, records) }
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
                    PlanCardExtras(fundLeftCents = snapshots[plan.id]?.let { groupMoney(plan, it, own).fundLeftCents })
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
        val details =
            summaries.associate { s ->
                s.plan.id.value to
                    s
                        .toDetailState(
                            linked = linkedByPlan[s.plan.id.value].orEmpty(),
                            categoryNames = categoryNames,
                            currencySymbol = CurrencyCatalog.symbolFor(s.plan.currency.code),
                            labels = labels,
                            noLimit = noLimit,
                        ).copy(
                            balances = planBalances[s.plan.id.value].orEmpty(),
                            trip =
                                if (s.plan.type == PlanType.TRIP) {
                                    val own = linkedByPlan[s.plan.id.value].orEmpty()
                                    buildTripUi(
                                        s.plan,
                                        own,
                                        CurrencyCatalog.symbolFor(s.plan.currency.code),
                                        tripLabels,
                                        tripPlans[s.plan.id.value].orEmpty(),
                                        categoryNames,
                                    )
                                } else {
                                    null
                                },
                            hideSummary = s.plan.type == PlanType.TRIP && s.plan.limitCents == null,
                            group =
                                if (s.plan.type != PlanType.GROUP) {
                                    null
                                } else {
                                    snapshots[s.plan.id]?.let {
                                        buildGroupUi(
                                            s.plan,
                                            it,
                                            linkedByPlan[s.plan.id.value].orEmpty(),
                                            friendNames,
                                            CurrencyCatalog.symbolFor(s.plan.currency.code),
                                            groupLabels,
                                        )
                                    }
                                        ?: loadingGroupUi
                                },
                            items =
                                if (s.plan.type == PlanType.EVENT) {
                                    val own = allItems.filter { it.planId == s.plan.id }
                                    buildItemsUi(own, s.plan.limitCents, CurrencyCatalog.symbolFor(s.plan.currency.code), itemLabels)
                                } else {
                                    null
                                },
                        )
            }
        val groupDetails =
            details.mapValues { (id, d) ->
                val snap = snapshots[PlanId(id)]
                val plan = plans.firstOrNull { it.id.value == id }
                if (d.group == null || snap == null || plan == null) {
                    d
                } else {
                    val dates = plan.dateRangeLabel()
                    val parts =
                        listOf(dates, groupLabels.friends(snap.people.size - 1), groupLabels.expenses(d.linkedCount))
                    val paid = d.group.paidFromFundIds
                    d.copy(
                        subtitle = parts.filter { it.isNotBlank() }.joinToString(" · "),
                        linkedExpenses =
                            d.linkedExpenses.map { e -> if (e.id in paid) e.copy(note = groupLabels.paidFromFund()) else e },
                    )
                }
            }
        val planDetails =
            groupDetails.mapValues { (_, d) ->
                val pace = d.trip?.takeIf { it.hasBudget && it.paceLine != null }
                if (pace == null || d.statusEyebrow == null) {
                    d
                } else {
                    val paceWord = if (pace.paceOver) labels.card.overPace else labels.card.onPace
                    d.copy(statusEyebrow = "${d.statusEyebrow} · $paceWord")
                }
            }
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
                                startDate = request.startEpochMillis.toIsoDate(),
                                endDate = request.endEpochMillis.toIsoDate(),
                            )
                        if (result is GroupResult.Done) onCreated(result.planId.value)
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
                            snap.people.filter { p -> p.personKey != ME_KEY && chosen.none { it.key == p.personKey } }.forEach { p ->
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
                        lockedFriendKeys = people.map { it.personKey }.filter { snapshots[p.id]?.isInUse(it) == true }.toSet(),
                        currencyLocked = linkedByPlan[p.id.value].orEmpty().isNotEmpty(),
                    )
            }
        val recentCurrencies =
            remember(plans, homeCurrency) {
                (listOf(homeCurrency.code) + plans.sortedByDescending { it.createdAtEpochMillis }.map { it.currency.code })
                    .distinct()
                    .take(RECENT_CURRENCIES)
            }
        val friendOptions = remember(friends) { friends.map { FriendOption(it.key, it.name) } }
        val recentFriendKeys = remember(snapshots) { snapshots.values.flatMap { s -> s.people.map { it.personKey } }.toSet() - ME_KEY }
        EventsFlow(
            onTabSelected = onTabSelected,
            onAddClick = onAddClick,
            events = cards,
            eventDetails = planDetails,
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
            onCreateEvent = { name, budgetRaw, startMillis, endMillis, isTrip, currencyCode, onCreated ->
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
                            startMillis.toIsoDate(),
                            endMillis.toIsoDate(),
                        )
                    if (result is PlanSaveResult.Saved) onCreated(result.id.value)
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
                        val result = itemUseCases.add(PlanId(planId), added, d.title, cents, priority)
                        if (result is ItemSaveResult.Saved) added = added + result.item
                    }
                }
            },
            onRecordItem = { planId, itemId, title, costRaw ->
                onRecordItem(PlanItemRecordRequest(planId, itemId, records.map { it.id.value }.toSet()), title, costRaw)
            },
            onUpdateEvent = { id, name, budgetRaw, startMillis, endMillis, currencyCode ->
                scope.launch {
                    val cents =
                        com.arduia.expense.domain.Amount
                            .parseOrNull(budgetRaw)
                            ?.valueInCents
                    useCases.edit(
                        PlanId(id),
                        name,
                        cents,
                        startMillis.toIsoDate(),
                        endMillis.toIsoDate(),
                        CurrencyCode(currencyCode),
                        hasLinkedExpenses = linkedByPlan[id].orEmpty().isNotEmpty(),
                    )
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
                        tripPlans = tripPlans + (plan.id.value to planned)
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
                        itemUseCases.edit(existing, itemForm.title, cents, priority, itemForm.bought)
                    } else {
                        itemUseCases.add(PlanId(planId), current, itemForm.title, cents, priority, itemForm.bought)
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
            onAddTaggedExpense = { planId ->
                if (plans.firstOrNull { it.id.value == planId }?.type == PlanType.GROUP) {
                    onRecordItem(PlanItemRecordRequest(planId, null, records.map { it.id.value }.toSet()), "", "")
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

internal data class ItemLabels(
    val mustOver: String,
    val niceOver: String,
    val planned: String,
    val plannedOf: String,
    val recorded: String,
    val allBought: String,
)

@Composable
private fun rememberItemLabels(): ItemLabels =
    ItemLabels(
        mustOver = stringResource(R.string.plan_items_must_over, "%s"),
        niceOver = stringResource(R.string.plan_items_nice_over, "%s"),
        planned = stringResource(R.string.plan_items_planned, "%s"),
        plannedOf = stringResource(R.string.plan_items_planned_of, "%1\$s", "%2\$s"),
        recorded = stringResource(R.string.plan_item_recorded, "%s"),
        allBought = stringResource(R.string.plan_items_all_bought),
    )

internal fun buildItemsUi(
    items: List<PlanItem>,
    limitCents: Long?,
    symbol: String,
    labels: ItemLabels,
): EventItemsUi {
    val overview = summarizeItems(items, limitCents)

    fun money(cents: Long): String = AmountInput.formatMoney(cents, symbol)

    fun rows(priority: ItemPriority): List<EventItemUi> {
        val group = items.filter { it.priority == priority }.sortedBy { it.position }
        return group.map { item ->
            EventItemUi(
                id = item.id,
                title = item.title,
                costLabel = item.expectedCents?.let(::money),
                bought = item.bought,
                recordedLabel =
                    item.linkedRecordId?.let {
                        labels.recorded
                            .replace(
                                "%s",
                                item.expectedCents?.let(::money).orEmpty(),
                            ).trim()
                    },
                mustHave = priority == ItemPriority.MUST_HAVE,
                costRaw = item.expectedCents?.let { (it / CENTS_PER_UNIT).toString() }.orEmpty(),
                hasRecordedExpense = item.linkedRecordId != null,
            )
        }
    }
    val note =
        when {
            overview.mustHaveOverLimitCents > 0 -> labels.mustOver.replace("%s", money(overview.mustHaveOverLimitCents))
            overview.niceToHaveOverLimitCents > 0 ->
                labels.niceOver.replace("%s", money(overview.niceToHaveOverLimitCents))
            else -> null
        }
    return EventItemsUi(
        mustHave = rows(ItemPriority.MUST_HAVE),
        niceToHave = rows(ItemPriority.NICE_TO_HAVE),
        mustPlannedLabel =
            overview.mustHavePlannedCents.takeIf { it > 0 }?.let { cents ->
                limitCents?.let { labels.plannedOf.replace("%1\$s", money(cents)).replace("%2\$s", money(it)) }
                    ?: labels.planned.replace("%s", money(cents))
            },
        nicePlannedLabel =
            overview.niceToHavePlannedCents
                .takeIf { it > 0 }
                ?.let { labels.planned.replace("%s", money(it)) },
        plannedNote = note,
        allBoughtLabel = labels.allBought.takeIf { overview.allMustHavesBought },
    )
}

internal data class TripLabels(
    val daysSpent: (Int, String) -> String,
    val spent: (String) -> String,
    val startsIn: (Int) -> String,
    val average: (String) -> String,
    val dailyBudget: (String) -> String,
    val canSpend: (String, Int) -> String,
    val onPace: String,
    val overPace: (String) -> String,
    val daysOver: (Int, String) -> String,
    val before: (String) -> String,
    val after: (String) -> String,
    val preview: (String, Int) -> String,
)

@Composable
private fun rememberTripLabels(): TripLabels {
    val res = androidx.compose.ui.platform.LocalContext.current.resources
    return remember(res) {
        TripLabels(
            daysSpent = { d, m -> res.getString(R.string.trip_headline_days_spent, d, m) },
            spent = { m -> res.getString(R.string.trip_headline_spent, m) },
            startsIn = { d -> res.getString(R.string.trip_headline_starts_in, d) },
            average = { m -> res.getString(R.string.trip_avg_per_day, m) },
            dailyBudget = { m -> res.getString(R.string.trip_daily_budget, m) },
            canSpend = { m, d -> res.getString(R.string.trip_can_spend, m, d) },
            onPace = res.getString(R.string.trip_on_pace),
            overPace = { m -> res.getString(R.string.trip_over_pace, m) },
            daysOver = { d, m -> res.getString(R.string.trip_days_over, d, m) },
            before = { m -> res.getString(R.string.trip_before, m) },
            after = { m -> res.getString(R.string.trip_after, m) },
            preview = { m, d -> res.getString(R.string.trip_budget_preview, m, d) },
        )
    }
}

private fun localDateOf(epochMillis: Long): LocalDate = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(localZone()).date

private fun LocalDate.millis(): Long = atStartOfDayIn(localZone()).toEpochMilliseconds()

internal fun buildTripUi(
    plan: Plan,
    linked: List<FinanceRecord>,
    symbol: String,
    labels: TripLabels,
    categoryPlans: Map<String, Long> = emptyMap(),
    categoryNames: Map<String, String> = emptyMap(),
    today: LocalDate = localDateOf(System.currentTimeMillis()),
): TripUi {
    fun money(cents: Long): String = AmountInput.formatMoney(cents, symbol)
    val start = plan.startDate?.let(LocalDate::parse)
    val end = plan.endDate?.let(LocalDate::parse)
    val expenses = linked.map { TripExpense(localDateOf(it.recordedAtEpochMillis), it.money.amount.valueInCents) }
    val o = computeTripOverview(expenses, start, end, plan.limitCents, today)
    val maxDay = o.days.maxOfOrNull { it.totalCents }?.coerceAtLeast(1L) ?: 1L
    val headline =
        when {
            o.startsInDays != null -> labels.startsIn(o.startsInDays)
            o.dayCount != null -> labels.daysSpent(o.daysElapsed ?: 0, money(o.spentCents))
            else -> labels.spent(money(o.spentCents))
        }
    return TripUi(
        headline = headline,
        averageLine = o.averagePerDayCents?.let { labels.average(money(it)) },
        dailyBudgetLine = o.dailyBudgetCents?.let { labels.dailyBudget(money(it)) },
        canSpendLine =
            o.canSpendPerDayCents?.let { labels.canSpend(money(it), o.daysRemainingIncludingToday ?: 0) },
        paceLine =
            o.overPaceCents?.let { if (it > 0) labels.overPace(money(it)) else labels.onPace },
        paceOver = (o.overPaceCents ?: 0L) > 0,
        daysOverLine =
            o.daysOverBudget.takeIf { it > 0 && o.dailyBudgetCents != null }?.let {
                labels.daysOver(it, money(o.dailyBudgetCents ?: 0L))
            },
        days =
            o.days.filter { it.count > 0 }.map {
                TripDayUi(
                    dateLabel = PlatformDateFormatter.shortDateLabel(it.date.millis()),
                    totalLabel = money(it.totalCents),
                    count = it.count,
                    fraction = it.totalCents.toFloat() / maxDay,
                    over = it.overBudget,
                    today = it.date == today,
                )
            },
        beforeLine = o.beforeCents.takeIf { it > 0 }?.let { labels.before(money(it)) },
        afterLine = o.afterCents.takeIf { it > 0 }?.let { labels.after(money(it)) },
        hasBudget = plan.limitCents != null,
        budgetRaw = plan.limitCents?.let { (it / CENTS_PER_UNIT).toString() }.orEmpty(),
        budgetPreview =
            plan.limitCents?.let { limit -> o.dayCount?.let { labels.preview(money(limit / it), it) } },
        planned = plannedRows(linked, categoryPlans, categoryNames, ::money),
        notPlannedLabel = notPlannedLabel(linked, categoryPlans, ::money),
        currencyCode = plan.currency.code,
        categoryFields =
            categoryNames.entries.sortedBy { it.value }.map { (id, name) ->
                CategoryPlanFieldUi(id, name, categoryPlans[id]?.let { (it / CENTS_PER_UNIT).toString() }.orEmpty())
            },
    )
}

private fun spentByCategory(linked: List<FinanceRecord>): Map<String, Long> =
    linked.groupBy { it.categoryId.value }.mapValues { (_, rs) -> rs.sumOf { it.money.amount.valueInCents } }

private fun plannedRows(
    linked: List<FinanceRecord>,
    plans: Map<String, Long>,
    names: Map<String, String>,
    money: (Long) -> String,
): List<PlannedRowUi> =
    plannedVsSpent(plans, spentByCategory(linked)).first.map {
        PlannedRowUi(
            label = names[it.categoryId] ?: expenseCategoryLabel(it.categoryId),
            plannedLabel = money(it.plannedCents),
            spentLabel = money(it.spentCents),
            over = it.overCents > 0,
            fraction = if (it.plannedCents > 0) it.spentCents.toFloat() / it.plannedCents else 0f,
        )
    }

private fun notPlannedLabel(
    linked: List<FinanceRecord>,
    plans: Map<String, Long>,
    money: (Long) -> String,
): String? = if (plans.isEmpty()) null else plannedVsSpent(plans, spentByCategory(linked)).second.takeIf { it > 0 }?.let(money)

private const val CENTS_PER_UNIT = 100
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
        name = name,
        budgetRaw = limitCents?.let { (it / CENTS_PER_UNIT).toString() }.orEmpty(),
        startLabel = PlatformDateFormatter.shortDateLabel(s),
        endLabel = PlatformDateFormatter.shortDateLabel(e),
        startEpochMillis = s,
        endEpochMillis = e,
        isTrip = type == PlanType.TRIP,
        isGroup = type == PlanType.GROUP,
        currencyCode = currency.code,
        isEdit = true,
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

private fun PlanSummary.toDetailState(
    linked: List<FinanceRecord>,
    categoryNames: Map<String, String>,
    currencySymbol: String,
    labels: PlanLabels,
    noLimit: String,
): EventDetailUiState {
    val closed = plan.status == PlanStatus.CLOSED
    val p = progress
    val expenses =
        linked.sortedByDescending { it.recordedAtEpochMillis }.map { r ->
            val label = categoryNames[r.categoryId.value] ?: expenseCategoryLabel(r.categoryId.value)
            EventLinkedExpenseUi(
                id = r.id.value,
                title =
                    r.note
                        ?.trim()
                        .orEmpty()
                        .ifEmpty { label },
                categoryId = r.categoryId.value,
                categoryLabel = label,
                amountLabel =
                    AmountInput.formatMoney(r.money.amount.valueInCents, CurrencyCatalog.symbolFor(r.money.currency.code)),
            )
        }
    return EventDetailUiState(
        id = plan.id.value,
        title = plan.name,
        subtitle = plan.dateRangeLabel(),
        statusEyebrow = labels.statusActive.takeIf { !closed }?.let { "$it · ${labels.card.eyebrowType(plan.type)}" },
        statusInlineChip = labels.statusClosed.takeIf { closed },
        summary =
            EventBudgetSummaryState(
                eyebrow = labels.summaryEyebrow(closed, p?.exceeded == true),
                remainingLabel = AmountInput.formatMoneySigned(p?.leftCents ?: 0L, currencySymbol),
                spentLabel = AmountInput.formatMoney(spentCents, currencySymbol),
                budgetLabel = p?.let { AmountInput.formatMoney(it.limitCents, currencySymbol) } ?: noLimit,
                spentCaption = labels.spent,
                budgetCaption = labels.limit,
                progress = (p?.ratio ?: 0.0).toFloat().coerceIn(0f, 1f),
                tone =
                    when (p?.tone) {
                        PlanTone.WARNING -> EventBudgetTone.OverBudget
                        PlanTone.DANGER -> EventBudgetTone.SignificantlyOver
                        else -> EventBudgetTone.OnTrack
                    },
                isFinal = closed,
                percentLabel = "${p?.percent ?: 0}%",
                ringCaption = if (closed) labels.final else labels.spent,
            ),
        linkedCount = expenses.size,
        linkedExpenses = expenses,
        showAddExpense = !closed,
        readOnly = closed,
        isClosed = closed,
        withoutRateCount = withoutRate,
        recap = if (closed) recapUi(linked, currencySymbol) else null,
    )
}

private fun PlanSummary.recapUi(
    linked: List<FinanceRecord>,
    currencySymbol: String,
): PlanRecapUi {
    val days =
        if (plan.startDate != null && plan.endDate != null) {
            tripDayCount(LocalDate.parse(plan.startDate!!), LocalDate.parse(plan.endDate!!))
        } else {
            null
        }
    val recap =
        computePlanRecap(
            linked.map { RecapExpense(it.note?.trim().orEmpty(), it.money.amount.valueInCents) },
            spentCents,
            days,
        )
    return PlanRecapUi(
        count = recap.count,
        biggestTitle = recap.biggest?.title?.ifEmpty { null },
        biggestLabel = recap.biggest?.let { AmountInput.formatMoney(it.cents, currencySymbol) },
        averageLabel = recap.averagePerDayCents?.let { AmountInput.formatMoney(it, currencySymbol) },
    )
}
