package com.arduia.expense.ui.home

import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.BillsToPay
import com.arduia.expense.domain.BudgetAlert
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.DueItem
import com.arduia.expense.domain.DueItems
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeMainCardChoice
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanConverter
import com.arduia.expense.domain.PlanRate
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.RepeatRule
import com.arduia.expense.domain.SafeToSpend
import com.arduia.expense.domain.UsualDay
import com.arduia.expense.domain.byCurrency
import com.arduia.expense.domain.personalSpending
import com.arduia.expense.domain.toSpentLine
import com.arduia.expense.feature.plan.PlanHomeFigures
import com.arduia.expense.feature.plan.PlanSpending
import com.arduia.expense.feature.plan.RunningPlans
import com.arduia.expense.feature.plan.nextExpenseCurrency
import com.arduia.expense.feature.plan.summarize
import com.arduia.expense.ui.buildHomeWeek
import com.arduia.expense.ui.daysRemainingAfterToday
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.homeStartOfDay
import com.arduia.expense.ui.monthExpenseCents
import com.arduia.expense.ui.preview.HomeTransactionItem
import com.arduia.expense.ui.preview.HomeWeekState
import kotlinx.datetime.LocalDate
import java.util.Calendar

/** The month's own card, as a label and as a saved choice; every other label is a plan's ID. */
internal const val HOME_MONTH_LABEL = "month"

/** Entries the Today section shows before **See all** (REQ-HOME-4 R19). */
internal const val HOME_TODAY_VISIBLE_ROWS = 5

/** The budget once it has been read; [money] is null when none is set. */
internal data class HomeBudget(
    val money: Money?,
)

/** What Home reads. Null always means "not loaded yet", never "none" (REQ-HOME-4 R27). */
internal data class HomeInputs(
    val records: List<FinanceRecord>? = null,
    val loans: List<Loan>? = null,
    val rules: List<RepeatRule>? = null,
    val plans: List<Plan>? = null,
    val rates: List<PlanRate>? = null,
    val budget: HomeBudget? = null,
    val calendarStart: CalendarStart? = null,
    val homeCurrency: CurrencyCode = CurrencyCode("USD"),
    /** Something the main card needs could not be read (R28). */
    val failed: Boolean = false,
    val retrying: Boolean = false,
)

/** What the user chose, and when it is. */
internal data class HomeView(
    /** Its weeks start on the same day as [HomeInputs.calendarStart]. */
    val now: Calendar,
    val layout: HomeLayout = HomeLayout(),
    /** The label tapped since the app started: a plan's ID or [HOME_MONTH_LABEL]. */
    val cardLabel: String? = null,
    val weekOffset: Int = 0,
    val categoryNames: Map<String, String> = emptyMap(),
    val showLoanDot: Boolean = false,
    /** A bill being logged: its entry and its new due date are saved one after the other. */
    val settling: DueItem? = null,
)

data class HomeCardLabel(
    val id: String,
    /** Null for My month. */
    val planName: String?,
    val attention: Boolean = false,
)

/** The one main card (REQ-HOME-4 R1). */
sealed interface HomeCard {
    data object Loading : HomeCard

    data class Error(
        val retrying: Boolean,
    ) : HomeCard

    data class Budget(
        val safe: SafeToSpend,
        val budgetCents: Long,
        val spentCents: Long,
        val bills: BillsToPay,
        /** Null under 80% (R13). */
        val warningPercent: Int?,
        val daysAfterToday: Int,
        val today: LocalDate,
        /** The month's dates, null when it is a month of the calendar and goes by its name (REQ-MORE-4 R14). */
        val period: DateSpan? = null,
        val symbol: String,
    ) : HomeCard

    data class NoBudget(
        val todayCents: Long,
        val usualDayCents: Long?,
        val monthCents: Long,
        val hasEntries: Boolean,
        val today: LocalDate,
        val period: DateSpan? = null,
        val symbol: String,
    ) : HomeCard

    data class RunningPlan(
        val plan: Plan,
        val figures: PlanHomeFigures,
        val addCurrency: CurrencyCode,
    ) : HomeCard
}

data class HomeToday(
    val totalLabel: String,
    val rows: List<HomeTransactionItem>,
)

/** Everything Home shows. A null section is still loading. */
data class HomeModel(
    val card: HomeCard = HomeCard.Loading,
    /** Empty when no plan is running (R3). */
    val labels: List<HomeCardLabel> = emptyList(),
    val selectedLabel: String = HOME_MONTH_LABEL,
    val bills: List<HomeDueItem>? = null,
    val today: HomeToday? = null,
    val week: HomeWeekState? = null,
    val layout: HomeLayout = HomeLayout(),
    val showLoanDot: Boolean = false,
    /** Loaded, and nothing has ever been logged (R16). */
    val isFirstDay: Boolean = false,
)

/** Keeps the figures Home last showed, for the moment a bill moves from Bills to Spent. */
internal class HomeModelBuilder {
    private var shown: HomeModel? = null

    fun build(
        inputs: HomeInputs,
        view: HomeView,
    ): HomeModel {
        val held = shown?.takeIf { view.settling.isWaitingIn(inputs.rules) }
        val model = held?.copy(layout = view.layout, showLoanDot = view.showLoanDot) ?: buildHomeModel(inputs, view)
        shown = model
        return model
    }

    /** The entry may already be saved, but the bill still has the due date it was logged for. */
    private fun DueItem?.isWaitingIn(rules: List<RepeatRule>?): Boolean =
        this != null && rules.orEmpty().any { it.id == rule.id && it.isActive && it.nextDueEpochDay == dueEpochDay }
}

internal fun buildHomeModel(
    inputs: HomeInputs,
    view: HomeView,
): HomeModel {
    val personal = inputs.records?.personalSpending()
    val card = mainCard(inputs, view, personal.orEmpty())
    return HomeModel(
        card = card.card,
        labels = card.labels,
        selectedLabel = card.selected,
        bills =
            inputs.rules?.let { rules ->
                DueItems.from(rules, view.today().epochDay()).map {
                    it.toHomeDueItem(view.categoryNames, view.today().epochDay())
                }
            },
        today =
            if (personal != null && inputs.loans != null) {
                todayOf(personal, inputs.loans, inputs.homeCurrency, view)
            } else {
                null
            },
        week =
            personal?.takeIf { inputs.calendarStart != null }?.let {
                buildHomeWeek(
                    records = it,
                    symbol = currencySymbol(inputs.homeCurrency.code),
                    now = view.now,
                    weekOffset = view.weekOffset,
                    categoryNames = view.categoryNames,
                )
            },
        layout = view.layout,
        showLoanDot = view.showLoanDot,
        isFirstDay = inputs.records?.isEmpty() == true && inputs.loans?.isEmpty() == true && inputs.plans != null,
    )
}

private class MainCard(
    val card: HomeCard,
    val labels: List<HomeCardLabel> = emptyList(),
    val selected: String = HOME_MONTH_LABEL,
)

private fun mainCard(
    inputs: HomeInputs,
    view: HomeView,
    personal: List<FinanceRecord>,
): MainCard {
    val isReady =
        listOf(inputs.records, inputs.rules, inputs.plans, inputs.rates, inputs.budget, inputs.calendarStart)
            .none { it == null }
    return when {
        inputs.failed -> MainCard(HomeCard.Error(inputs.retrying))
        isReady -> readyCard(inputs, view, personal)
        else -> MainCard(HomeCard.Loading)
    }
}

private fun readyCard(
    inputs: HomeInputs,
    view: HomeView,
    personal: List<FinanceRecord>,
): MainCard {
    val records = inputs.records.orEmpty()
    val spending = planSpending(records, inputs.plans.orEmpty(), inputs.rates.orEmpty())
    val spendingOf = { plan: Plan -> spending[plan.id.value].orEmpty() }
    val running =
        RunningPlans
            .of(summarize(inputs.plans.orEmpty(), records, inputs.rates.orEmpty()), spendingOf, view.today())
            .take(RunningPlans.MAX_ON_HOME)
            .map { it.plan }
    val selected = selectedLabel(running, view)
    val month = monthCard(inputs, view, personal, checkNotNull(inputs.calendarStart))
    val plan = running.firstOrNull { it.id.value == selected }
    val labels =
        if (running.isEmpty()) {
            emptyList()
        } else {
            running.map { HomeCardLabel(it.id.value, it.name) } +
                HomeCardLabel(
                    id = HOME_MONTH_LABEL,
                    planName = null,
                    attention = plan != null && (month as? HomeCard.Budget)?.needsAttention == true,
                )
        }
    val card =
        plan?.let {
            HomeCard.RunningPlan(
                plan = it,
                figures = PlanHomeFigures.of(it, spendingOf(it), view.today()),
                addCurrency = nextExpenseCurrency(it, spendingOf(it)),
            )
        } ?: month
    return MainCard(card, labels, selected)
}

private val HomeCard.Budget.needsAttention: Boolean
    get() = warningPercent != null || safe is SafeToSpend.Over

/** The tapped label while it still exists, else what the user set to open on (R4, R20). */
private fun selectedLabel(
    running: List<Plan>,
    view: HomeView,
): String {
    val ids = running.map { it.id.value }
    return when {
        view.cardLabel == HOME_MONTH_LABEL || view.cardLabel in ids -> view.cardLabel.orEmpty()
        view.layout.mainCard == HomeMainCardChoice.MyMonth -> HOME_MONTH_LABEL
        else -> ids.firstOrNull() ?: HOME_MONTH_LABEL
    }
}

private fun monthCard(
    inputs: HomeInputs,
    view: HomeView,
    personal: List<FinanceRecord>,
    calendarStart: CalendarStart,
): HomeCard {
    val now = view.now
    val month = calendarStart.month(view.today())
    val period = month.takeUnless { calendarStart.isCalendarMonth }
    val symbol = currencySymbol(inputs.homeCurrency.code)
    val spent = monthExpenseCents(personal, now, month)
    val budget =
        inputs.budget
            ?.money
            ?.amount
            ?.valueInCents ?: 0L
    if (budget <= 0L) return noBudgetCard(personal, now, spent, symbol).copy(period = period)

    val daysAfterToday = daysRemainingAfterToday(view.today(), month)
    val bills = BillsToPay.of(inputs.rules.orEmpty(), month.end.epochDay(), inputs.homeCurrency)
    return HomeCard.Budget(
        safe = SafeToSpend.of(budget, spent, bills.totalCents, daysAfterToday),
        budgetCents = budget,
        spentCents = spent,
        bills = bills,
        warningPercent =
            BudgetAlert.percentUsed(spent, budget).takeIf {
                spent <= budget && BudgetAlert.from(spent, budget) != BudgetAlert.NONE
            },
        daysAfterToday = daysAfterToday,
        today = view.today(),
        period = period,
        symbol = symbol,
    )
}

private fun noBudgetCard(
    personal: List<FinanceRecord>,
    now: Calendar,
    monthCents: Long,
    symbol: String,
): HomeCard.NoBudget {
    val todayStart = homeStartOfDay(now.timeInMillis, now)
    val windowStart =
        (now.clone() as Calendar)
            .apply {
                timeInMillis = todayStart
                add(Calendar.DAY_OF_YEAR, -UsualDay.WINDOW_DAYS)
            }.timeInMillis
    val expenses = personal.filter { it.type == RecordType.EXPENSE }
    val dayTotals =
        expenses
            .filter { it.recordedAtEpochMillis in windowStart until todayStart }
            .groupBy { PlatformDateFormatter.dayKey(it.recordedAtEpochMillis) }
            .values
            .map { it.homeCents() }
    return HomeCard.NoBudget(
        todayCents = expenses.onDayOf(now).homeCents(),
        usualDayCents = UsualDay.of(dayTotals),
        monthCents = monthCents,
        hasEntries = personal.isNotEmpty(),
        today = now.toLocalDate(),
        symbol = symbol,
    )
}

private fun planSpending(
    records: List<FinanceRecord>,
    plans: List<Plan>,
    rates: List<PlanRate>,
): Map<String, List<PlanSpending>> {
    val linked =
        records
            .filter { it.link is RecordLink.ToPlan }
            .groupBy { (it.link as RecordLink.ToPlan).planId.value }
    return plans.associate { plan ->
        val converter = PlanConverter(plan.currency.code, rates.filter { it.planId == plan.id }.byCurrency())
        plan.id.value to
            linked[plan.id.value].orEmpty().map {
                PlanSpending(
                    date = Calendar.getInstance().apply { timeInMillis = it.recordedAtEpochMillis }.toLocalDate(),
                    atEpochMillis = it.recordedAtEpochMillis,
                    currency = it.money.currency,
                    planCents = converter.toPlanCents(it.toSpentLine()),
                )
            }
    }
}

private fun HomeView.today(): LocalDate = now.toLocalDate()

internal fun Calendar.toLocalDate(): LocalDate {
    val month = get(Calendar.MONTH) + 1
    return LocalDate(get(Calendar.YEAR), month, get(Calendar.DAY_OF_MONTH))
}

private fun LocalDate.epochDay(): Long = toEpochDays().toLong()
