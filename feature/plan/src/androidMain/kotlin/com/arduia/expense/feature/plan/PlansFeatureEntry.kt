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
import com.arduia.expense.feature.plan.EventTemplate
import com.arduia.expense.feature.plan.ui.EventsFlow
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

/** An item the user is recording an expense for; [knownRecordIds] lets the next new plan record be linked to it. */
data class PlanItemRecordRequest(
    val planId: String,
    val itemId: String,
    val knownRecordIds: Set<String>,
)

interface PlansFeatureEntry {
    /** My share of each Group cost (PC3), live — for surfaces outside the Plans tab such as Home's header. */
    @Composable
    fun groupShares(plans: List<Plan>): Map<PlanId, Long>

    @Composable
    fun PlansTab(
        plans: List<Plan>,
        onTabSelected: (HomeNavTab) -> Unit,
        onAddClick: () -> Unit,
        records: List<FinanceRecord> = emptyList(),
        groupShareCents: Map<PlanId, Long> = emptyMap(),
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
}

internal class PlansFeatureEntryImpl : PlansFeatureEntry {
    @Composable
    override fun groupShares(plans: List<Plan>): Map<PlanId, Long> {
        val observer: GroupObserver = koinInject()
        val ids = remember(plans) { plans.filter { it.type == PlanType.GROUP }.map { it.id } }
        val snapshots by remember(ids) { observer.observe(ids) }.collectAsState(initial = emptyMap())
        return remember(snapshots) { mergedShares(emptyMap(), snapshots) }
    }

    @Composable
    override fun PlansTab(
        plans: List<Plan>,
        onTabSelected: (HomeNavTab) -> Unit,
        onAddClick: () -> Unit,
        records: List<FinanceRecord>,
        groupShareCents: Map<PlanId, Long>,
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
        val expenseUseCases: GroupExpenseUseCases = koinInject()
        val friendRepo: FriendRepository = koinInject()
        val groupLabels = rememberGroupLabels()
        val groupTypeLabel = stringResource(R.string.plan_type_group).uppercase()
        val groupIds = remember(plans) { plans.filter { it.type == PlanType.GROUP }.map { it.id } }
        val snapshots by remember(groupIds) { groupObserver.observe(groupIds) }.collectAsState(initial = emptyMap())
        val friends by remember { friendRepo.observeAll() }.collectAsState(initial = emptyList())
        val friendNames = remember(friends) { friends.associate { it.key to it.name } }

        fun nameFor(key: String) = if (key == ME_KEY) groupLabels.you else friendNames[key] ?: key
        androidx.compose.runtime.LaunchedEffect(pendingItemRecord, records, allItems) {
            val pending = pendingItemRecord ?: return@LaunchedEffect
            val fresh =
                records.firstOrNull { r ->
                    r.id.value !in pending.knownRecordIds &&
                        (r.link as? RecordLink.ToPlan)?.planId?.value == pending.planId
                }
            val item = allItems.firstOrNull { it.id == pending.itemId }
            if (fresh != null && item != null) {
                itemUseCases.linkRecord(item, fresh.id.value)
                onItemRecordLinked()
            }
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

        val shares = remember(groupShareCents, snapshots) { mergedShares(groupShareCents, snapshots) }
        val summaries = remember(plans, records, shares) { summarize(plans, records, shares) }
        val linkedByPlan =
            remember(records) {
                records
                    .filter { it.link is RecordLink.ToPlan }
                    .groupBy { (it.link as RecordLink.ToPlan).planId.value }
            }
        // The legacy list screen shows Active then Closed (PC5 order); archived plans stay reachable by id.
        val visible = filterAndSort(summaries, PlanHubFilter.ALL)
        val cards = visible.map { it.toCardState(CurrencyCatalog.symbolFor(it.plan.currency.code), labels, noLimit) }
        val archivedCards =
            archivedPlans(
                summaries,
            ).map { it.toCardState(CurrencyCatalog.symbolFor(it.plan.currency.code), labels, noLimit) }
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
                                        buildGroupUi(s.plan, it, friendNames, CurrencyCatalog.symbolFor(s.plan.currency.code), groupLabels)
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
                        listOf(dates, groupLabels.friends(snap.people.size - 1), groupLabels.expenses(snap.costs.size))
                    d.copy(
                        subtitle = parts.filter { it.isNotBlank() }.joinToString(" · "),
                        statusEyebrow = d.statusEyebrow?.let { "$it · $groupTypeLabel" },
                    )
                }
            }
        val groupActions =
            GroupActions(
                suggestions = friends.map { GroupFriendOption(it.key, it.name) },
                onCreate = { request, onCreated ->
                    scope.launch {
                        val keys = request.friends.mapNotNull { f -> friendKey(friendRepo, f.name) }

                        fun cents(raw: String?) =
                            raw?.let {
                                com.arduia.expense.domain.Amount
                                    .parseOrNull(it)
                                    ?.valueInCents
                            }
                        val fund =
                            fundOf(request, keys) +
                                (ME_KEY to (cents(request.fundRaws[ME_KEY]) ?: 0L))
                        val result =
                            groupUseCases.create(
                                request.name,
                                homeCurrency,
                                keys,
                                fund,
                                limitCents = cents(request.limitRaw),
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
                onSettle = { planId, owe, cents, onSettled ->
                    val pair = PairMoney(owe.fromKey, owe.toKey, owe.cents)
                    scope.launch {
                        val done = groupUseCases.settle(PlanId(planId), pair, cents) as? GroupResult.Done
                        done?.ref?.let(onSettled)
                    }
                },
                onUndoSettle = { planId, settlementId ->
                    scope.launch { groupUseCases.undoSettle(PlanId(planId), settlementId) }
                },
                onAddExpense = { planId, title, raw, payer, sharesRaw, saveShare ->
                    val c =
                        com.arduia.expense.domain.Amount
                            .parseOrNull(raw)
                            ?.valueInCents
                    val people = snapshots[PlanId(planId)]?.people.orEmpty()
                    val names =
                        people.associate {
                            it.personKey to nameFor(it.personKey)
                        }
                    val custom =
                        sharesRaw?.mapValues { (_, r) ->
                            com.arduia.expense.domain.Amount
                                .parseOrNull(r)
                                ?.valueInCents ?: 0L
                        }
                    if (c != null) scope.launch { expenseUseCases.add(PlanId(planId), names, title, c, payer, custom, saveShare) }
                },
                onAddFriend = { planId, name ->
                    scope.launch {
                        val friend = (friendRepo.ensure(name) as? Result.Success)?.data
                        val people = snapshots[PlanId(planId)]?.people.orEmpty()
                        if (friend != null) groupUseCases.addFriend(PlanId(planId), people, friend.key)
                    }
                },
                onRemoveFriend = { planId, key ->
                    val snap = snapshots[PlanId(planId)]
                    if (snap != null) {
                        scope.launch { groupUseCases.removeFriend(PlanId(planId), snap.people, key, snap.isInUse(key)) }
                    }
                },
            )
        val editForms = plans.associate { it.id.value to it.toEditForm() }

        val currencyChoices =
            remember(homeCurrency) {
                (listOf(homeCurrency.code) + listOf("USD", "EUR", "GBP", "THB", "JPY", "SGD", "AUD")).distinct()
            }
        EventsFlow(
            onTabSelected = onTabSelected,
            onAddClick = onAddClick,
            events = cards,
            eventDetails = groupDetails,
            groupActions = groupActions,
            archivedEvents = archivedCards,
            onUnarchiveEvent = { id -> scope.launch { useCases.unarchive(PlanId(id)) } },
            onShareBalances = onShareBalances,
            eventEditForms = editForms,
            currencyChoices = currencyChoices,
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
                            if (isTrip) CurrencyCode(currencyCode) else homeCurrency,
                            cents,
                            startMillis.toIsoDate(),
                            endMillis.toIsoDate(),
                        )
                    if (result is PlanSaveResult.Saved) onCreated(result.id.value)
                }
            },
            onRecordItem = { planId, itemId, title, costRaw ->
                onRecordItem(PlanItemRecordRequest(planId, itemId, records.map { it.id.value }.toSet()), title, costRaw)
            },
            onApplyTemplate = { id, key ->
                val template = EventTemplate.entries.firstOrNull { it.name == key }
                if (template != null) scope.launch { itemUseCases.applyTemplate(PlanId(id), template) }
            },
            onUpdateEvent = { id, name, budgetRaw, startMillis, endMillis ->
                scope.launch {
                    val cents =
                        com.arduia.expense.domain.Amount
                            .parseOrNull(budgetRaw)
                            ?.valueInCents
                    useCases.edit(PlanId(id), name, cents, startMillis.toIsoDate(), endMillis.toIsoDate())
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
            onToggleItem = { _, itemId ->
                val item = allItems.firstOrNull { it.id == itemId }
                if (item != null) scope.launch { itemUseCases.setBought(item, !item.bought) }
            },
            onSaveItem = { planId, itemId, title, costRaw, mustHave ->
                scope.launch {
                    val cents =
                        com.arduia.expense.domain.Amount
                            .parseOrNull(costRaw)
                            ?.valueInCents
                    val priority = if (mustHave) ItemPriority.MUST_HAVE else ItemPriority.NICE_TO_HAVE
                    val current = allItems.filter { it.planId.value == planId }
                    val existing = current.firstOrNull { it.id == itemId }
                    if (existing != null) {
                        itemUseCases.edit(existing, title, cents, priority)
                    } else {
                        itemUseCases.add(PlanId(planId), current, title, cents, priority)
                    }
                }
            },
            onDeleteItem = { _, itemId ->
                allItems.firstOrNull { it.id == itemId }?.let { scope.launch { itemUseCases.delete(it) } }
            },
            onMoveItem = { _, itemId, up ->
                allItems.firstOrNull { it.id == itemId }?.let { item ->
                    scope.launch { itemUseCases.move(allItems.filter { it.planId == item.planId }, item, up) }
                }
            },
            onArchiveEvent = { id -> scope.launch { useCases.archive(PlanId(id)) } },
            onDeleteEvent = { id -> scope.launch { useCases.delete(PlanId(id)) } },
            initialSelectedEventId = initialSelectedPlanId,
            onAddTaggedExpense = onAddTaggedExpense,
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
    )
}

internal data class ItemLabels(
    val mustOver: String,
    val niceOver: String,
    val planned: String,
    val recorded: String,
    val allBought: String,
)

@Composable
private fun rememberItemLabels(): ItemLabels =
    ItemLabels(
        mustOver = stringResource(R.string.plan_items_must_over, "%s"),
        niceOver = stringResource(R.string.plan_items_nice_over, "%s"),
        planned = stringResource(R.string.plan_items_planned, "%s"),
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
        return group.mapIndexed { index, item ->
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
                canMoveUp = index > 0,
                canMoveDown = index < group.lastIndex,
                costRaw = item.expectedCents?.let { (it / CENTS_PER_UNIT).toString() }.orEmpty(),
                hasRecordedExpense = item.linkedRecordId != null,
            )
        }
    }
    val planned = overview.mustHavePlannedCents + overview.niceToHavePlannedCents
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
        plannedLabel = planned.takeIf { it > 0 }?.let { labels.planned.replace("%s", money(it)) },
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
    )
}

private fun PlanSummary.toCardState(
    symbol: String,
    labels: PlanLabels,
    noLimit: String,
): EventBudgetCardState {
    val p = progress
    val closed = plan.status == PlanStatus.CLOSED
    val range = plan.dateRangeLabel()
    return EventBudgetCardState(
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
                amountLabel = AmountInput.formatMoney(r.money.amount.valueInCents, currencySymbol),
            )
        }
    return EventDetailUiState(
        id = plan.id.value,
        title = plan.name,
        subtitle = plan.dateRangeLabel(),
        statusEyebrow = labels.statusActive.takeIf { !closed },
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
        showAddExpense = !closed && plan.type != PlanType.GROUP,
        readOnly = closed,
        isClosed = closed,
        withoutRateCount = withoutRate,
        recap = if (closed && plan.type != PlanType.GROUP) recapUi(linked, currencySymbol) else null,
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
