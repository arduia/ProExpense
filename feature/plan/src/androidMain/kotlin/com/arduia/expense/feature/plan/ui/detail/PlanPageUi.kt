package com.arduia.expense.feature.plan.ui.detail

import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.events.EventItemUi
import com.arduia.expense.feature.plan.ui.events.EventItemsUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupDetailUi
import com.arduia.expense.feature.plan.ui.preview.EventBalanceUi
import com.arduia.expense.feature.plan.ui.trips.CategoryPlanFieldUi
import com.arduia.expense.ui.design.EventBudgetTone
import com.arduia.expense.ui.design.ProInfoPillTone

/** Everything one plan page draws (REQ-PLN-5), already worded and formatted. */
data class PlanPageUi(
    val id: String,
    val title: String,
    val kind: PlanKind,
    val closed: Boolean,
    val meta: String,
    val summary: PlanSummaryUi,
    val notCounted: String? = null,
    val items: EventItemsUi? = null,
    val days: PlanDaysUi? = null,
    val categories: PlanCategoriesUi? = null,
    val fund: PlanFundUi? = null,
    val friends: List<PlanFriendUi> = emptyList(),
    val expenses: List<PlanExpenseUi> = emptyList(),
    val balances: List<EventBalanceUi> = emptyList(),
    val budget: PlanBudgetUi? = null,
    val group: GroupDetailUi? = null,
    val rate: PlanRateUi? = null,
    val currencyCode: String = "USD",
    /** The description; null when the plan has none, and then the page has no About section. */
    val about: String? = null,
)

sealed interface PlanSummaryUi {
    /** A limit with its ring: left, or over it. */
    data class Ring(
        val caption: String,
        val amount: String,
        val percent: Int,
        val tone: EventBudgetTone,
        val spentLine: String,
        val notice: String? = null,
        val action: String? = null,
    ) : PlanSummaryUi

    /** A dated trip with a budget: the amount a day. */
    data class Pace(
        val caption: String,
        val amount: String,
        val suffix: String,
        val notice: String?,
        val noticeOver: Boolean,
        val progress: Float,
        val spentLine: String,
        val leftLine: String,
    ) : PlanSummaryUi

    data class Plain(
        val caption: String,
        val amount: String,
        val sub: String?,
        val canSetBudget: Boolean = false,
    ) : PlanSummaryUi

    data class Final(
        val result: String,
        val over: Boolean?,
        val spentLine: String?,
        val tiles: List<PlanTileUi>,
    ) : PlanSummaryUi
}

data class PlanTileUi(
    val label: String,
    val value: String,
)

data class PlanDaysUi(
    val dailyBudget: String? = null,
    val rows: List<PlanDayUi> = emptyList(),
    val before: String? = null,
    val after: String? = null,
)

data class PlanDayUi(
    val label: String,
    val count: String,
    val amount: String,
    val fraction: Float,
    val over: Boolean,
)

data class PlanCategoriesUi(
    val canEdit: Boolean,
    val rows: List<PlanCategoryUi>,
    val notPlanned: String? = null,
)

data class PlanCategoryUi(
    val name: String,
    val value: String,
    val fraction: Float,
    val over: Boolean = false,
)

data class PlanFundUi(
    val title: String,
    val headline: String,
    val short: Boolean,
    val progress: Float,
    val totals: String,
    val empty: Boolean,
)

data class PlanFriendUi(
    val key: String,
    val name: String,
    val isMe: Boolean,
    val subtitle: String?,
    val putIn: String?,
)

data class PlanExpenseUi(
    val id: String,
    val title: String,
    val categoryId: String,
    val pill: String?,
    val pillTone: ProInfoPillTone,
    val meta: String,
    val amount: String,
    val secondAmount: String? = null,
)

/** What the trip budget sheet starts from. */
data class PlanBudgetUi(
    val raw: String,
    val preview: String?,
    val hasBudget: Boolean,
    val currencyCode: String,
    val categoryFields: List<CategoryPlanFieldUi>,
)

data class PlanRateUi(
    val planCurrency: String,
    val planSymbol: String,
    val fields: List<PlanRateFieldUi>,
)

data class PlanRateFieldUi(
    val currency: String,
    val prefill: String,
    val waiting: Int,
    val sampleCents: Long,
    val sampleSymbol: String,
)

/** Every way out of a plan page. */
data class PlanPageActions(
    val onBack: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onAddExpense: () -> Unit = {},
    val onReopen: () -> Unit = {},
    val onExpense: (recordId: String) -> Unit = {},
    val onRaiseLimit: () -> Unit = {},
    val onSetBudget: () -> Unit = {},
    val onAddRate: () -> Unit = {},
    val onAddItem: (mustHave: Boolean) -> Unit = {},
    val onEditItem: (EventItemUi) -> Unit = {},
    val onRecordItem: (EventItemUi) -> Unit = {},
    val onConfirmItem: (EventItemUi) -> Unit = {},
    val onReorderItems: (orderedIds: List<String>) -> Unit = {},
    val onAddFund: () -> Unit = {},
    val onFundHistory: () -> Unit = {},
    val onEditFriends: () -> Unit = {},
    val onEditPlan: () -> Unit = {},
    val onFriend: (key: String) -> Unit = {},
    val onShareBalances: () -> Unit = {},
)
