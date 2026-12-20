package com.arduia.expense.feature.plan

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.Plan
import com.arduia.expense.domain.PlanId
import com.arduia.expense.feature.plan.ui.groupcosts.GroupCreateRequest
import com.arduia.expense.feature.plan.ui.groupcosts.GroupDetailUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupExpenseUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFundUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupOweUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupPersonUi
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.EventBudgetSummaryState
import com.arduia.expense.ui.design.EventBudgetTone

internal class GroupLabels(
    private val r: Resources,
) {
    val you: String = r.getString(R.string.group_you)
    val fundName: String = r.getString(R.string.group_paid_fund)

    fun share(
        left: Long?,
        limit: Long?,
        total: Long,
        symbol: String,
    ): String {
        fun m(c: Long) = AmountInput.formatMoney(c, symbol)
        return when {
            limit == null -> r.getString(R.string.group_share_line, m(total), m(total))
            else -> r.getString(R.string.group_share_left, m(left ?: 0), m(limit), m(total))
        }
    }

    fun friends(n: Int): String = r.getQuantityString(R.plurals.group_friends_count, n, n)

    fun expenses(n: Int): String = r.getQuantityString(R.plurals.group_expenses_count, n, n)

    fun toSettle(n: Int): String = r.getQuantityString(R.plurals.group_to_settle, n, n)

    fun owe(
        from: String,
        to: String,
        amount: String,
        fromMe: Boolean,
        toMe: Boolean,
    ): String =
        when {
            fromMe -> r.getString(R.string.group_you_owe, to, amount)
            toMe -> r.getString(R.string.group_owes_you, from, amount)
            else -> r.getString(R.string.group_owes, from, to, amount)
        }

    fun fundCaption(
        put: String,
        paid: String,
        holder: String,
    ): String = r.getString(R.string.group_fund_caption, put, paid, holder)

    fun fundLeft(amount: String): String = r.getString(R.string.group_fund_left, amount)

    fun fundShort(amount: String): String = r.getString(R.string.group_fund_short, amount)

    fun paidFromFund(): String = r.getString(R.string.group_expense_from_fund)

    fun paidBy(name: String): String = r.getString(R.string.group_expense_paid_by, name)

    fun myLimit(): String = r.getString(R.string.group_my_limit)

    fun myShare(): String = r.getString(R.string.group_my_share)

    fun fundShortNote(): String = r.getString(R.string.group_fund_short_note)

    fun ownNote(): String = r.getString(R.string.group_owe_note_fund)
}

@Composable
internal fun rememberGroupLabels(): GroupLabels {
    val resources = LocalContext.current.resources
    return remember(resources) { GroupLabels(resources) }
}

internal fun buildGroupUi(
    plan: Plan,
    snap: GroupSnapshot,
    names: Map<String, String>,
    symbol: String,
    labels: GroupLabels,
): GroupDetailUi {
    fun m(c: Long) = AmountInput.formatMoney(c, symbol)

    fun nameOf(key: String) = if (key == ME_KEY) labels.you else names[key] ?: key
    val b = snap.balances
    val limit = plan.limitCents
    val left = limit?.let { it - b.myShareCents }
    val ratio = limit?.let { (b.myShareCents.toDouble() / it).coerceAtLeast(0.0) } ?: 0.0
    val share =
        limit?.let {
            EventBudgetSummaryState(
                eyebrow = labels.myShare(),
                remainingLabel = m(b.myShareCents),
                progress = ratio.toFloat().coerceIn(0f, 1f),
                tone =
                    when {
                        ratio > OVER_DANGER -> EventBudgetTone.SignificantlyOver
                        ratio > 1.0 -> EventBudgetTone.OverBudget
                        else -> EventBudgetTone.OnTrack
                    },
                percentLabel = "${(ratio * PERCENT).toInt()}%",
                ringCaption = labels.myLimit(),
                footerStartLabel = labels.share(left, limit, b.groupTotalCents, symbol),
                isFinal = plan.isReadOnly,
            )
        }
    val holder = snap.fundHolder
    val hasFund = b.fundInCents > 0 || b.fundPaidCents > 0
    val short = b.fundLeftCents < 0
    val fund =
        GroupFundUi(
            headline = if (short) labels.fundShort(m(-b.fundLeftCents)) else labels.fundLeft(m(b.fundLeftCents)),
            short = short,
            progress = if (b.fundInCents > 0) (b.fundPaidCents.toDouble() / b.fundInCents).toFloat() else 1f,
            caption =
                if (short) {
                    labels.fundShortNote()
                } else {
                    labels.fundCaption(m(b.fundInCents), m(b.fundPaidCents), nameOf(holder))
                },
        ).takeIf { hasFund || snap.people.size > 1 }
    val owes =
        b.owes.map { o ->
            val fromMe = o.fromKey == ME_KEY
            val toMe = o.toKey == ME_KEY
            GroupOweUi(
                fromKey = o.fromKey,
                toKey = o.toKey,
                line = labels.owe(nameOf(o.fromKey), nameOf(o.toKey), m(o.cents), fromMe, toMe),
                cents = o.cents,
                amountLabel = m(o.cents),
                initial = nameOf(o.fromKey).take(1).uppercase(),
            )
        }
    val expenses =
        snap.costs.sortedByDescending { it.recordedAtEpochMillis }.map { c ->
            val payer = c.payerId?.value
            GroupExpenseUi(
                id = c.id.value,
                title = c.title,
                amountLabel = m(c.total.amount.valueInCents),
                note = if (payer == FUND_KEY) labels.paidFromFund() else labels.paidBy(nameOf(payer ?: ME_KEY)),
            )
        }
    return GroupDetailUi(
        share = share,
        shareLine = labels.share(left, limit, b.groupTotalCents, symbol),
        fund = fund,
        owes = owes,
        expenses = expenses,
        people =
            snap.people.map {
                GroupPersonUi(
                    it.personKey,
                    nameOf(it.personKey),
                    it.personKey == ME_KEY,
                    it.personKey == holder,
                    snap.isInUse(it.personKey),
                )
            },
        toSettleLabel = labels.toSettle(owes.size),
        closeWarning = closeWarning(b).needsConfirm,
    )
}

internal fun mergedShares(
    base: Map<PlanId, Long>,
    snapshots: Map<PlanId, GroupSnapshot>,
): Map<PlanId, Long> = base + snapshots.mapValues { it.value.balances.myShareCents }

internal suspend fun friendKey(
    repo: com.arduia.expense.data.FriendRepository,
    name: String,
): String? = (repo.ensure(name) as? com.arduia.expense.data.Result.Success)?.data?.key

internal fun fundOf(
    request: GroupCreateRequest,
    keys: List<String>,
): Map<String, Long> =
    request.friends.zip(keys).associate { (f, k) ->
        k to (Amount.parseOrNull(request.fundRaws[f.key].orEmpty())?.valueInCents ?: 0L)
    }

internal val loadingGroupUi =
    GroupDetailUi(null, "", null, emptyList(), emptyList(), emptyList(), "", loading = true)

private const val OVER_DANGER = 1.1
private const val PERCENT = 100
