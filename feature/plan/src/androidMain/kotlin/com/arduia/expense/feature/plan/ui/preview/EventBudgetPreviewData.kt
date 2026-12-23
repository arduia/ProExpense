package com.arduia.expense.feature.plan.ui.preview

import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFriendOption
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.EventBudgetCardState
import com.arduia.expense.ui.design.PlatformDateFormatter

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
    val categoryId: String? = null,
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
    // The name belongs to an archived plan, which the list does not show.
    val isArchivedName: Boolean = false,
    val saveFailed: Boolean = false,
    // Dates are optional; the epoch fields only count once this is set.
    val hasDates: Boolean = false,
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
    val description: String = "",
) {
    val budgetIsEmpty: Boolean get() = budgetRaw.isEmpty()

    /** Events need a limit (PC1); a trip's budget and a group's total budget are optional (S5). */
    val budgetIsValid: Boolean get() = AmountInput.canProceed(budgetRaw) || ((isTrip || isGroup) && budgetIsEmpty)
    val canSave: Boolean
        get() =
            name.isNotBlank() &&
                !isDuplicateName &&
                !isArchivedName &&
                budgetIsValid &&
                (!isGroup || friends.isNotEmpty())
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
            hasDates != initial.hasDates ||
            currencyCode != initial.currencyCode ||
            friends != initial.friends ||
            items != initial.items ||
            description != initial.description ||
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
