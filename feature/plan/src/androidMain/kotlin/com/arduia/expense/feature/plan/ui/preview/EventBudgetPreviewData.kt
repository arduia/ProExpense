package com.arduia.expense.feature.plan.ui.preview

import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFriendOption
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.EventBudgetCardState
import com.arduia.expense.ui.design.EventBudgetSummaryState
import com.arduia.expense.ui.design.EventBudgetTone
import com.arduia.expense.ui.design.PlatformDateFormatter

data class EventLinkedExpenseUi(
    val id: String,
    val title: String,
    val categoryId: String,
    val categoryLabel: String,
    val amountLabel: String,
    val note: String? = null,
)

data class EventDetailUiState(
    val id: String,
    val title: String,
    val subtitle: String,
    val statusEyebrow: String? = null,
    val statusInlineChip: String? = null,
    val summary: EventBudgetSummaryState,
    val linkedCount: Int = 0,
    val linkedExpenses: List<EventLinkedExpenseUi> = emptyList(),
    val showAddExpense: Boolean = false,
    val readOnly: Boolean = false,
    val isClosed: Boolean = false,
    val balances: List<EventBalanceUi> = emptyList(),
    val items: com.arduia.expense.feature.plan.ui.events.EventItemsUi? = null,
    val trip: com.arduia.expense.feature.plan.ui.trips.TripUi? = null,
    val hideSummary: Boolean = false,
    val group: com.arduia.expense.feature.plan.ui.groupcosts.GroupDetailUi? = null,
    val recap: PlanRecapUi? = null,
    val withoutRateCount: Int = 0,
)

/** Closed-plan recap lines, money pre-formatted by the caller (E9, T10). */
data class PlanRecapUi(
    val count: Int,
    val biggestTitle: String?,
    val biggestLabel: String?,
    val averageLabel: String?,
)

/** One person's open balance on this event's splits (R20); the label is pre-formatted by the caller. */
data class EventBalanceUi(
    val name: String,
    val line: String,
    val owedToMe: Boolean,
)

/** REQ-PLN-1 E1: an item entered while the event is being set up; it becomes a plan item when the event is saved. */
data class DraftPlanItem(
    val title: String,
    val costRaw: String = "",
    val mustHave: Boolean = true,
)

data class EventCreateFormState(
    val name: String = "",
    val budgetRaw: String = "",
    val startEpochMillis: Long = System.currentTimeMillis(),
    val endEpochMillis: Long = System.currentTimeMillis(),
    // Defaults derived from the epoch fields above, not hardcoded — a bare EventCreateFormState()
    // for a brand-new event must show today's date, not a fixed placeholder month.
    val startLabel: String = PlatformDateFormatter.shortDateLabel(startEpochMillis),
    val endLabel: String = PlatformDateFormatter.shortDateLabel(endEpochMillis),
    val isDuplicateName: Boolean = false,
    val showBudgetError: Boolean = false,
    val isTrip: Boolean = false,
    val canChooseType: Boolean = false,
    val isGroup: Boolean = false,
    val currencyCode: String = "USD",
    val friends: List<GroupFriendOption> = emptyList(),
    val lockedFriendKeys: Set<String> = emptySet(),
    val fundRaws: Map<String, String> = emptyMap(),
    val isEdit: Boolean = false,
    // PC9 — the currency stays as it is once an expense is linked.
    val currencyLocked: Boolean = false,
    val items: List<DraftPlanItem> = emptyList(),
) {
    val budgetIsEmpty: Boolean get() = budgetRaw.isEmpty()

    /** Events need a limit (PC1); a trip's budget and a group's total budget are optional (S5). */
    val budgetIsValid: Boolean get() = AmountInput.canProceed(budgetRaw) || ((isTrip || isGroup) && budgetIsEmpty)
    val canSave: Boolean
        get() = name.isNotBlank() && !isDuplicateName && budgetIsValid && (!isGroup || friends.isNotEmpty())
    val fundTotalCents: Long
        get() =
            fundRaws.values.sumOf {
                com.arduia.expense.domain.Amount
                    .parseOrNull(it)
                    ?.valueInCents ?: 0L
            }

    /** S1 — true once anything typed or chosen differs from what the screen opened with. */
    fun hasEntriesComparedTo(initial: EventCreateFormState): Boolean =
        name != initial.name ||
            budgetRaw != initial.budgetRaw ||
            startEpochMillis != initial.startEpochMillis ||
            endEpochMillis != initial.endEpochMillis ||
            currencyCode != initial.currencyCode ||
            friends != initial.friends ||
            items != initial.items ||
            fundRaws.filterValues { it.isNotEmpty() } != initial.fundRaws.filterValues { it.isNotEmpty() }
}

const val EVENT_NAME_MAX = 30

val previewEventList =
    listOf(
        EventBudgetCardState(
            id = "bali",
            title = "Bali Trip",
            dateRange = "May 20 — Jun 3",
            spentLabel = "$760",
            budgetLabel = "of $2,000",
            progress = 0.38f,
            remainingLabel = "$1,240 left",
            typeGlyph = PlanKind.Trip.glyph,
            typeLabel = "Trip",
            overPillLabel = "Over",
            amountLabel = "$1,240",
            amountCaption = "left · on pace",
        ),
        EventBudgetCardState(
            id = "wedding",
            title = "John's Wedding",
            dateRange = "Jun 4 — Jun 6",
            spentLabel = "$460",
            budgetLabel = "of $800",
            progress = 0.57f,
            remainingLabel = "$340 left",
            typeGlyph = PlanKind.Event.glyph,
            typeLabel = "Event",
            overPillLabel = "Over",
            amountLabel = "$340",
            amountCaption = "left",
        ),
        EventBudgetCardState(
            id = "chiangmai",
            title = "Chiang Mai",
            dateRange = "Jul 2 — Jul 5",
            spentLabel = "$420",
            budgetLabel = "No limit",
            progress = 0f,
            typeGlyph = PlanKind.Trip.glyph,
            typeLabel = "Trip",
            overPillLabel = "Over",
            amountLabel = "$420",
            amountCaption = "spent · 4 days",
            hasRing = false,
        ),
        EventBudgetCardState(
            id = "penang",
            title = "Penang weekend",
            dateRange = "Jun 6 — Jun 8",
            spentLabel = "$192",
            budgetLabel = "No limit",
            progress = 0f,
            typeGlyph = PlanKind.Group.glyph,
            typeLabel = "Group",
            overPillLabel = "Over",
            amountLabel = "$108",
            amountCaption = "left in the fund",
            hasRing = false,
        ),
        EventBudgetCardState(
            id = "party",
            title = "Birthday party",
            dateRange = "Apr 28",
            spentLabel = "$445",
            budgetLabel = "of $400",
            progress = 1f,
            isOverBudget = true,
            overAmountLabel = "$45",
            overBudgetPercent = 11,
            remainingLabel = "$45 over",
            typeGlyph = PlanKind.Event.glyph,
            typeLabel = "Event",
            overPillLabel = "Over",
            amountLabel = "$45",
            amountCaption = "over",
        ),
        EventBudgetCardState(
            id = "birthday",
            title = "Housewarming",
            dateRange = "Mar 2 · Closed",
            spentLabel = "$380",
            budgetLabel = "of $400",
            progress = 0.95f,
            remainingLabel = "$20 left",
            typeGlyph = PlanKind.Event.glyph,
            typeLabel = "Event",
            overPillLabel = "Over",
            amountLabel = "$20",
            amountCaption = "left",
            isClosed = true,
        ),
    )

val previewEventCreateValid =
    EventCreateFormState(
        name = "Bali Trip 2026",
        budgetRaw = "2000",
        startLabel = "May 12",
        endLabel = "May 26",
    )

val previewEventCreateErrors =
    EventCreateFormState(
        name = "Bali Trip",
        budgetRaw = "",
        startLabel = "May 12",
        endLabel = "May 26",
        isDuplicateName = true,
        showBudgetError = true,
    )

private val previewBaliLinkedExpenses =
    listOf(
        EventLinkedExpenseUi("1", "Hotel night", "bills", "Bills", "$180"),
        EventLinkedExpenseUi("2", "Lunch · beach", "food", "Food", "$22"),
        EventLinkedExpenseUi("3", "Scooter rental", "transport", "Transport", "$15"),
        EventLinkedExpenseUi("4", "Souvenirs", "shopping", "Shopping", "$48"),
        EventLinkedExpenseUi("5", "Dinner · seafood", "food", "Food", "$64"),
    )

val previewEventDetail =
    EventDetailUiState(
        id = "bali",
        title = "Bali Trip",
        subtitle = "May 12 — May 26 · 14 days left",
        statusEyebrow = "ACTIVE · TRIP",
        summary =
            EventBudgetSummaryState(
                eyebrow = "REMAINING",
                remainingLabel = "$1,240",
                spentLabel = "$760",
                budgetLabel = "$2,000",
                spentCaption = "Spent",
                budgetCaption = "Budget",
                progress = 0.38f,
                tone = EventBudgetTone.OnTrack,
                ringCaption = "Spent",
                footerStartLabel = "38% spent",
                footerEndLabel = "$88/day pace",
            ),
        linkedCount = 5,
        linkedExpenses = previewBaliLinkedExpenses,
        showAddExpense = true,
    )

val previewEventDetailWarn =
    EventDetailUiState(
        id = "birthday",
        title = "Birthday party",
        subtitle = "Apr 28 · active",
        summary =
            EventBudgetSummaryState(
                eyebrow = "OVER BUDGET",
                remainingLabel = "−$22",
                spentLabel = "$422",
                budgetLabel = "$400",
                spentCaption = "Spent",
                budgetCaption = "Budget",
                progress = 1f,
                tone = EventBudgetTone.OverBudget,
                ringCaption = "Spent",
                percentLabel = "111%",
                overNoticeLabel = "Over budget by $22 (105%)",
            ),
    )

val previewEventDetailNoLinked =
    EventDetailUiState(
        id = "birthday",
        title = "Birthday party",
        subtitle = "Apr 28 · active",
        statusEyebrow = "ACTIVE · EVENT",
        summary =
            EventBudgetSummaryState(
                eyebrow = "REMAINING",
                remainingLabel = "$400",
                spentLabel = "$0",
                budgetLabel = "$400",
                spentCaption = "Spent",
                budgetCaption = "Budget",
                progress = 0f,
                tone = EventBudgetTone.OnTrack,
                ringCaption = "Spent",
                footerStartLabel = "0% spent",
                footerEndLabel = "$0/day pace",
            ),
        linkedCount = 0,
        linkedExpenses = emptyList(),
        showAddExpense = true,
    )

val previewEventDetailClosed =
    EventDetailUiState(
        id = "wedding",
        title = "John's Wedding",
        subtitle = "Jun 04 — Jun 06 · archived",
        statusInlineChip = "CLOSED",
        summary =
            EventBudgetSummaryState(
                eyebrow = "FINAL · REMAINING",
                remainingLabel = "$340",
                progress = 0.575f,
                isFinal = true,
                ringCaption = "Final",
            ),
        readOnly = true,
        isClosed = true,
    )

val previewEventDetailItems: EventDetailUiState =
    EventDetailUiState(
        id = "wedding",
        title = "John's Wedding",
        subtitle = "Jun 04 — Jun 06 · 2 days left",
        statusEyebrow = "ACTIVE · EVENT",
        summary =
            EventBudgetSummaryState(
                eyebrow = "LEFT",
                remainingLabel = "$360",
                spentLabel = "$1,640",
                budgetLabel = "$2,000",
                spentCaption = "Spent",
                budgetCaption = "Limit",
                progress = 0.82f,
                tone = EventBudgetTone.OnTrack,
                ringCaption = "of limit",
                footerStartLabel = "82% of limit",
                footerEndLabel = "$120/day pace",
            ),
        items = com.arduia.expense.feature.plan.ui.events.previewEventItems,
        linkedCount = 2,
        linkedExpenses =
            listOf(
                EventLinkedExpenseUi("1", "Venue deposit", "events", "Jun 01", "$800"),
                EventLinkedExpenseUi("2", "Rings", "shopping", "May 28", "$840"),
            ),
        showAddExpense = true,
    )

val previewTripDetailNoBudget: EventDetailUiState =
    previewEventDetail.copy(
        title = "Chiang Mai",
        hideSummary = true,
        trip =
            com.arduia.expense.feature.plan.ui.trips.TripUi(
                headline = "3 days · $760 spent",
                averageLine = "Average $253 a day",
                days =
                    listOf(
                        com.arduia.expense.feature.plan.ui.trips
                            .TripDayUi("May 12", "$310", 3, 1f, over = false, today = false),
                        com.arduia.expense.feature.plan.ui.trips
                            .TripDayUi("May 13", "$180", 2, 0.58f, over = false, today = true),
                    ),
                beforeLine = "Before the trip $40",
            ),
    )

val previewTripDetailOverPace: EventDetailUiState =
    previewEventDetail.copy(
        title = "Bali Trip",
        statusEyebrow = "ACTIVE · TRIP · OVER PACE",
        trip = com.arduia.expense.feature.plan.ui.trips.previewTripUi,
    )
