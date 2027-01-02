package com.arduia.expense.feature.plan

import android.content.res.Resources
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.ItemPriority
import com.arduia.expense.domain.PersonKey
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.byCurrency
import com.arduia.expense.domain.formatRate
import com.arduia.expense.domain.toSpentLine
import com.arduia.expense.feature.plan.ui.PlanKind
import com.arduia.expense.feature.plan.ui.detail.FundHistoryUi
import com.arduia.expense.feature.plan.ui.detail.FundRowUi
import com.arduia.expense.feature.plan.ui.detail.PlanBudgetUi
import com.arduia.expense.feature.plan.ui.detail.PlanCategoriesUi
import com.arduia.expense.feature.plan.ui.detail.PlanCategoryUi
import com.arduia.expense.feature.plan.ui.detail.PlanDayUi
import com.arduia.expense.feature.plan.ui.detail.PlanDaysUi
import com.arduia.expense.feature.plan.ui.detail.PlanExpenseUi
import com.arduia.expense.feature.plan.ui.detail.PlanFriendUi
import com.arduia.expense.feature.plan.ui.detail.PlanFundUi
import com.arduia.expense.feature.plan.ui.detail.PlanPageUi
import com.arduia.expense.feature.plan.ui.detail.PlanRateFieldUi
import com.arduia.expense.feature.plan.ui.detail.PlanRateUi
import com.arduia.expense.feature.plan.ui.detail.PlanSummaryUi
import com.arduia.expense.feature.plan.ui.detail.PlanTileUi
import com.arduia.expense.feature.plan.ui.events.EventItemUi
import com.arduia.expense.feature.plan.ui.events.EventItemsUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupDetailUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupPersonUi
import com.arduia.expense.feature.plan.ui.trips.CategoryPlanFieldUi
import com.arduia.expense.shared.CurrencyCatalog
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.EventBudgetTone
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProInfoPillTone
import com.arduia.expense.ui.design.expenseCategoryLabel
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

private const val CENTS = 100L

internal fun localDateOf(epochMillis: Long): LocalDate =
    Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault()).date

private fun LocalDate.label(): String =
    PlatformDateFormatter.shortDateLabel(atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds())

private fun dayLabel(epochMillis: Long): String = PlatformDateFormatter.shortDateLabel(epochMillis)

/** Cents as typed text: whole amounts without ".00", anything else keeps its cents. */
internal fun centsToRaw(cents: Long): String =
    if (cents % CENTS == 0L) {
        (cents / CENTS).toString()
    } else {
        "${cents / CENTS}.${(cents % CENTS).toString().padStart(2, '0')}"
    }

/** Words the loaded [PlanDetail] into what one plan page draws (REQ-PLN-5). */
internal class PlanPageBuilder(
    private val resources: Resources,
    private val categoryNames: Map<String, String>,
    private val friendNames: Map<String, String>,
    private val today: LocalDate = localDateOf(System.currentTimeMillis()),
) {
    private fun text(
        id: Int,
        vararg args: Any,
    ): String = resources.getString(id, *args)

    private fun nameOf(key: String): String = if (key == ME_KEY) text(R.string.group_you) else friendNames[key] ?: PersonKey.nameIn(key)

    private fun categoryName(id: String): String = categoryNames[id] ?: expenseCategoryLabel(id)

    fun page(detail: PlanDetail): PlanPageUi = Page(detail).build()

    fun fundHistoryOf(detail: PlanDetail): FundHistoryUi = Page(detail).history()

    private inner class Page(
        private val detail: PlanDetail,
    ) {
        private val plan = detail.plan
        private val symbol = CurrencyCatalog.symbolFor(plan.currency.code)
        private val converter = detail.converter
        private val closed = plan.status == PlanStatus.CLOSED
        private val start = plan.startDate?.let(LocalDate::parse)
        private val end = plan.endDate?.let(LocalDate::parse)
        private val linked = detail.linked.sortedByDescending { it.recordedAtEpochMillis }
        private val cents: Map<String, Long?> =
            linked.associate {
                it.id.value to
                    converter.toPlanCents(it.toSpentLine())
            }
        private val spent = cents.values.sumOf { it ?: 0L }
        private val notCounted = cents.values.count { it == null }
        private val progress = computePlanProgress(spent, plan.limitCents)
        private val dayCount = if (start != null && end != null) tripDayCount(start, end) else null
        private val paidIds = detail.group.paidRecordIds(linked)
        private val money = groupMoney(plan, detail.group, linked, detail.rates.byCurrency())
        private val trip =
            computeTripOverview(
                linked.map { TripExpense(localDateOf(it.recordedAtEpochMillis), cents[it.id.value] ?: 0L) },
                start,
                end,
                plan.limitCents,
                today,
            )

        private fun money(cents: Long): String = AmountInput.formatMoney(cents, symbol)

        fun build(): PlanPageUi {
            val isTrip = plan.type == PlanType.TRIP
            val isGroup = plan.type == PlanType.GROUP
            return PlanPageUi(
                id = plan.id.value,
                title = plan.name,
                kind = PlanKind.of(isTrip, isGroup),
                currencyCode = plan.currency.code,
                closed = closed,
                meta = meta(),
                summary = summary(),
                notCounted =
                    notCounted.takeIf { it > 0 }?.let {
                        resources.getQuantityString(R.plurals.plan_not_counted, it, it)
                    },
                items = items().takeIf { plan.type == PlanType.EVENT },
                days = days().takeIf { isTrip && (it.rows.isNotEmpty() || it.before != null || it.after != null) },
                categories = categories().takeIf { isTrip && it.rows.isNotEmpty() },
                fund = fund().takeIf { isGroup && !(closed && money.putInCents == 0L && paidIds.isEmpty()) },
                friends = if (isGroup) friends() else emptyList(),
                expenses = linked.map(::expense),
                budget = budget().takeIf { isTrip },
                group = group().takeIf { isGroup },
                rate = rate(),
                about = plan.description,
            )
        }

        private fun meta(): String {
            val type =
                text(
                    when (plan.type) {
                        PlanType.EVENT -> R.string.plan_type_event
                        PlanType.TRIP -> R.string.plan_type_trip
                        PlanType.GROUP -> R.string.plan_type_group
                    },
                )
            val startsIn = trip.startsInDays
            val elapsed = trip.daysElapsed ?: 0
            val tripNow = plan.type == PlanType.TRIP && !closed && start != null && end != null
            val when0 =
                when {
                    tripNow && startsIn != null -> text(R.string.plan_meta_starts_in, startsIn)
                    tripNow && today <= end!! -> text(R.string.plan_meta_day, elapsed, dayCount ?: 0)
                    start == null || end == null -> text(R.string.plan_meta_no_dates)
                    start == end -> start.label()
                    else -> "${start.label()} – ${end.label()}"
                }
            return "$type · $when0"
        }

        private fun summary(): PlanSummaryUi {
            val p = progress
            return when {
                closed -> final()
                plan.type == PlanType.TRIP && p == null -> noBudgetTrip()
                p == null ->
                    PlanSummaryUi.Plain(
                        text(R.string.plan_spent_together),
                        money(spent),
                        text(R.string.plan_no_budget_set),
                    )
                plan.type == PlanType.TRIP && !p.exceeded -> pace(p) ?: ring(p)
                else -> ring(p)
            }
        }

        private fun final(): PlanSummaryUi.Final {
            val limit = plan.limitCents
            val diff = limit?.let { it - spent }
            val recap =
                computePlanRecap(
                    linked.mapNotNull { r -> cents[r.id.value]?.let { RecapExpense(r.note.orEmpty(), it) } },
                    spent,
                    dayCount,
                )
            return PlanSummaryUi.Final(
                result =
                    when {
                        diff == null -> money(spent)
                        diff >= 0 -> text(R.string.plan_under, money(diff))
                        else -> text(R.string.plan_over, money(-diff))
                    },
                over = diff?.let { it < 0 },
                spentLine = limit?.let { text(R.string.plan_spent_of, money(spent), money(it)) },
                tiles =
                    listOf(
                        PlanTileUi(text(R.string.plan_tile_expenses), linked.size.toString()),
                        PlanTileUi(text(R.string.plan_tile_biggest), recap.biggest?.let { money(it.cents) } ?: "—"),
                        PlanTileUi(text(R.string.plan_tile_a_day), recap.averagePerDayCents?.let(::money) ?: "—"),
                    ),
            )
        }

        private fun noBudgetTrip(): PlanSummaryUi.Plain {
            val elapsed = trip.daysElapsed
            return PlanSummaryUi.Plain(
                caption =
                    if (elapsed != null && elapsed > 0) {
                        text(R.string.plan_spent_in_days, elapsed)
                    } else {
                        text(R.string.plan_spent_plain)
                    },
                amount = money(spent),
                sub = trip.averagePerDayCents?.let { text(R.string.plan_average_day, money(it)) },
                canSetBudget = true,
            )
        }

        private fun pace(p: PlanProgress): PlanSummaryUi.Pace? {
            val first = start ?: return null
            val days = dayCount ?: return null
            val before = trip.startsInDays != null
            val remaining = if (before) days else trip.daysRemainingIncludingToday ?: return null
            val perDay = trip.canSpendPerDayCents ?: (p.leftCents / remaining)
            val over = trip.overPaceCents ?: 0L
            return PlanSummaryUi.Pace(
                caption = text(if (before) R.string.plan_will_have else R.string.plan_can_spend),
                amount = money(perDay),
                suffix = text(R.string.plan_a_day_for, remaining),
                notice =
                    when {
                        before -> text(R.string.plan_starts_on, first.label())
                        over > 0 -> text(R.string.trip_over_pace, money(over))
                        else -> text(R.string.trip_on_pace)
                    },
                noticeOver = !before && over > 0,
                progress = p.ratio.toFloat(),
                spentLine = text(R.string.plan_spent_of, money(spent), money(p.limitCents)),
                leftLine = text(R.string.plan_left_amount, money(p.leftCents)),
            )
        }

        private fun ring(p: PlanProgress): PlanSummaryUi.Ring {
            val isEvent = plan.type == PlanType.EVENT
            val raise = text(if (isEvent) R.string.plan_raise_limit else R.string.plan_raise_budget)
            return PlanSummaryUi.Ring(
                caption =
                    text(
                        when {
                            p.exceeded -> R.string.plan_over_by
                            plan.type == PlanType.GROUP -> R.string.plan_left_group
                            else -> R.string.plan_left_to_spend
                        },
                    ),
                amount = money(if (p.exceeded) -p.leftCents else p.leftCents),
                percent = p.percent,
                tone =
                    when (p.tone) {
                        PlanTone.ON_TRACK -> EventBudgetTone.OnTrack
                        PlanTone.WARNING -> EventBudgetTone.OverBudget
                        PlanTone.DANGER -> EventBudgetTone.SignificantlyOver
                    },
                spentLine = text(R.string.plan_spent_of, money(spent), money(p.limitCents)),
                notice = if (p.exceeded) text(R.string.plan_overspend_note) else mustHaveNotice(),
                action = raise.takeIf { p.exceeded },
            )
        }

        private fun mustHaveNotice(): String? {
            val musts = detail.items.filter { it.priority == ItemPriority.MUST_HAVE }
            if (plan.type != PlanType.EVENT || musts.isEmpty()) return null
            val bought = musts.count { it.bought }
            val toBuy = musts.filterNot { it.bought }.sumOf { it.expectedCents ?: 0L }
            return when {
                bought == musts.size -> text(R.string.plan_items_all_bought)
                toBuy > 0 -> text(R.string.plan_musts_bought, bought, musts.size, money(toBuy))
                else -> text(R.string.plan_musts_count, bought, musts.size)
            }
        }

        private fun items(): EventItemsUi {
            val overview = summarizeItems(detail.items, plan.limitCents)
            val byId = linked.associateBy { it.id.value }

            fun paid(record: FinanceRecord): String =
                cents[record.id.value]?.let(::money)
                    ?: (original(record) + " · " + text(R.string.plan_not_counted_row))

            fun rows(priority: ItemPriority): List<EventItemUi> =
                detail.items.filter { it.priority == priority }.sortedBy { it.position }.map { item ->
                    val record = item.linkedRecordId?.let(byId::get)
                    EventItemUi(
                        id = item.id,
                        title = item.title,
                        costLabel = item.expectedCents?.let(::money),
                        bought = item.bought,
                        paidLabel = record?.let(::paid),
                        recordId = record?.id?.value,
                        mustHave = priority == ItemPriority.MUST_HAVE,
                        costRaw = item.expectedCents?.let(::centsToRaw).orEmpty(),
                        hasRecordedExpense = record != null,
                        categoryId = item.categoryId,
                    )
                }

            fun planned(total: Long): String? {
                val shown = total.takeIf { it > 0 } ?: return null
                return text(R.string.plan_items_planned_short, money(shown))
            }
            return EventItemsUi(
                mustHave = rows(ItemPriority.MUST_HAVE),
                niceToHave = rows(ItemPriority.NICE_TO_HAVE),
                mustPlannedLabel = planned(overview.mustHavePlannedCents),
                nicePlannedLabel = planned(overview.niceToHavePlannedCents),
                plannedNote =
                    when {
                        closed -> null
                        overview.mustHaveOverLimitCents > 0 ->
                            text(R.string.plan_items_must_over, money(overview.mustHaveOverLimitCents))
                        overview.niceToHaveOverLimitCents > 0 ->
                            text(R.string.plan_items_nice_over, money(overview.niceToHaveOverLimitCents))
                        else -> null
                    },
            )
        }

        private fun days(): PlanDaysUi {
            val used = trip.days.filter { it.count > 0 }.sortedByDescending { it.date }
            val most = used.maxOfOrNull { it.totalCents }?.coerceAtLeast(1L) ?: 1L
            val daily = trip.dailyBudgetCents
            return PlanDaysUi(
                dailyBudget = daily?.let { text(R.string.plan_daily_budget, money(it)) },
                rows =
                    used.map {
                        PlanDayUi(
                            label =
                                if (it.date ==
                                    today
                                ) {
                                    text(R.string.plan_today_date, it.date.label())
                                } else {
                                    it.date.label()
                                },
                            count = resources.getQuantityString(R.plurals.trip_day_expenses, it.count, it.count),
                            amount = money(it.totalCents),
                            fraction = it.totalCents.toFloat() / (daily?.coerceAtLeast(1L) ?: most),
                            over = it.overBudget,
                        )
                    },
                before = trip.beforeCents.takeIf { it > 0 }?.let(::money),
                after = trip.afterCents.takeIf { it > 0 }?.let(::money),
            )
        }

        private fun categories(): PlanCategoriesUi {
            val byCategory =
                linked
                    .groupBy { it.categoryId.value }
                    .mapValues { (_, list) -> list.sumOf { cents[it.id.value] ?: 0L } }
                    .filterValues { it > 0 }
            val planned = detail.categoryPlans
            if (planned.isEmpty()) {
                val most = byCategory.values.maxOrNull() ?: 1L
                return PlanCategoriesUi(
                    canEdit = !closed,
                    rows =
                        byCategory.entries.sortedByDescending { it.value }.map { (id, c) ->
                            PlanCategoryUi(categoryName(id), money(c), c.toFloat() / most)
                        },
                )
            }
            val (rows, notPlanned) = plannedVsSpent(planned, byCategory)
            return PlanCategoriesUi(
                canEdit = !closed,
                rows =
                    rows.map {
                        PlanCategoryUi(
                            name = categoryName(it.categoryId),
                            value = text(R.string.plan_category_of, money(it.spentCents), money(it.plannedCents)),
                            fraction = if (it.plannedCents > 0) it.spentCents.toFloat() / it.plannedCents else 0f,
                            over = it.overCents > 0,
                        )
                    },
                notPlanned = notPlanned.takeIf { it > 0 }?.let(::money),
            )
        }

        private fun budget(): PlanBudgetUi =
            PlanBudgetUi(
                raw = plan.limitCents?.let(::centsToRaw).orEmpty(),
                preview =
                    plan.limitCents?.let { limit ->
                        dayCount?.let { text(R.string.trip_budget_preview, money(limit / it), it) }
                    },
                hasBudget = plan.limitCents != null,
                currencyCode = plan.currency.code,
                categoryFields =
                    categoryNames.entries.sortedBy { it.value }.map { (id, name) ->
                        CategoryPlanFieldUi(id, name, detail.categoryPlans[id]?.let(::centsToRaw).orEmpty())
                    },
            )

        private fun totals(): String {
            val putIn = money(money.putInCents)
            return text(R.string.plan_fund_totals, putIn, money(money.paidFromFundCents))
        }

        private fun fundLeft(): String =
            if (money.fundLeftCents < 0) {
                text(R.string.plan_fund_short_by, money(-money.fundLeftCents))
            } else {
                text(R.string.plan_fund_left, money(money.fundLeftCents))
            }

        private fun fund(): PlanFundUi {
            val empty = money.putInCents == 0L && money.paidFromFundCents == 0L
            val holder = detail.group.fundHolder
            val holderName = if (holder == ME_KEY) text(R.string.plan_fund_holder_you) else nameOf(holder)
            return PlanFundUi(
                title = if (empty) text(R.string.plan_fund_name) else text(R.string.plan_fund_title, holderName),
                headline = fundLeft(),
                short = money.fundLeftCents < 0,
                progress =
                    if (money.putInCents > 0) money.paidFromFundCents.toFloat() / money.putInCents else 1f,
                totals = totals(),
                empty = empty,
            )
        }

        fun history(): FundHistoryUi {
            val rows =
                fundHistory(plan, detail.group, linked, detail.rates.byCurrency()).map { row ->
                    when (row) {
                        is FundRow.PutIn ->
                            FundRowUi.PutIn(
                                entryId = row.entry.id,
                                name = nameOf(row.entry.personKey),
                                date = dayLabel(row.entry.createdAtEpochMillis),
                                amount = money(row.entry.cents),
                            )
                        is FundRow.PaidOut -> {
                            val record = row.record
                            FundRowUi.Paid(
                                PlanExpenseUi(
                                    id = record.id.value,
                                    title = title(record),
                                    categoryId = record.categoryId.value,
                                    pill = null,
                                    pillTone = ProInfoPillTone.Info,
                                    meta = text(R.string.plan_fund_row_paid, dayLabel(record.recordedAtEpochMillis)),
                                    amount = row.cents?.let { "-" + money(it) } ?: original(record),
                                ),
                            )
                        }
                    }
                }
            val empty = rows.isEmpty()
            return FundHistoryUi(
                left = money(money.fundLeftCents.coerceAtLeast(0)).takeIf { money.fundLeftCents >= 0 } ?: fundLeft(),
                short = money.fundLeftCents < 0,
                totals = if (empty) text(R.string.plan_fund_history_none) else totals(),
                empty = empty,
                rows = rows,
            )
        }

        private fun friends(): List<PlanFriendUi> =
            detail.group.people.map {
                val put = detail.group.putInBy(it.personKey)
                val isMe = it.personKey == ME_KEY
                PlanFriendUi(
                    key = it.personKey,
                    name = nameOf(it.personKey),
                    isMe = isMe,
                    subtitle =
                        when {
                            it.personKey == detail.group.fundHolder -> text(R.string.group_holds_fund_short)
                            isMe -> null
                            else -> text(R.string.group_friend_caption)
                        },
                    putIn = put.takeIf { c -> c > 0 }?.let(::money),
                )
            }

        private fun group(): GroupDetailUi =
            GroupDetailUi(
                people =
                    detail.group.people.map {
                        GroupPersonUi(
                            key = it.personKey,
                            name = nameOf(it.personKey),
                            isMe = it.personKey == ME_KEY,
                            holdsFund = it.personKey == detail.group.fundHolder,
                            inUse = detail.group.isInUse(it.personKey),
                        )
                    },
                paidFromFundIds = paidIds,
                fundLeftCents = money.fundLeftCents,
                closeWarning = needsCloseConfirm(money),
            )

        private fun title(record: FinanceRecord): String =
            record.note
                ?.trim()
                .orEmpty()
                .ifEmpty { categoryName(record.categoryId.value) }

        private fun original(record: FinanceRecord): String =
            AmountInput.formatMoney(
                record.money.amount.valueInCents,
                CurrencyCatalog.symbolFor(record.money.currency.code),
            )

        private fun expense(record: FinanceRecord): PlanExpenseUi {
            val id = record.id.value
            val counted = cents[id]
            val item = detail.items.firstOrNull { it.linkedRecordId == id }
            val category = categoryName(record.categoryId.value)
            val date = dayLabel(record.recordedAtEpochMillis)
            val (pill, tone) =
                when {
                    counted == null -> text(R.string.plan_pill_no_rate) to ProInfoPillTone.Warning
                    item != null -> text(R.string.plan_pill_for, item.title) to ProInfoPillTone.Info
                    id in paidIds -> text(R.string.plan_pill_from_fund) to ProInfoPillTone.Info
                    plan.type == PlanType.GROUP -> text(R.string.plan_pill_paid_by_you) to ProInfoPillTone.Neutral
                    else -> null to ProInfoPillTone.Neutral
                }
            val foreign = record.money.currency != plan.currency
            return PlanExpenseUi(
                id = id,
                title = title(record),
                categoryId = record.categoryId.value,
                pill = pill,
                pillTone = tone,
                meta = if (pill == null) "$category · $date" else date,
                amount = if (foreign) original(record) else money(counted ?: record.money.amount.valueInCents),
                secondAmount =
                    when {
                        counted == null -> text(R.string.plan_not_counted_row)
                        foreign -> money(counted)
                        else -> null
                    },
            )
        }

        private fun rate(): PlanRateUi? {
            val foreign = linked.filter { it.money.currency != plan.currency }.groupBy { it.money.currency.code }
            if (foreign.isEmpty()) return null
            val saved = detail.rates.byCurrency()
            val fields =
                foreign
                    .map { (code, records) ->
                        val waiting = records.filter { cents[it.id.value] == null }
                        PlanRateFieldUi(
                            currency = code,
                            prefill = saved[code]?.let(::formatRate).orEmpty(),
                            waiting = waiting.size,
                            sampleCents = (waiting.firstOrNull() ?: records.first()).money.amount.valueInCents,
                            sampleSymbol = CurrencyCatalog.symbolFor(code),
                        )
                    }.sortedByDescending { it.waiting }
            return PlanRateUi(plan.currency.code, symbol, fields)
        }
    }
}
