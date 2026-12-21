package com.arduia.expense.feature.plan

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Plan
import com.arduia.expense.feature.plan.ui.groupcosts.GroupCreateRequest
import com.arduia.expense.feature.plan.ui.groupcosts.GroupDetailUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupFundUi
import com.arduia.expense.feature.plan.ui.groupcosts.GroupPersonUi
import com.arduia.expense.ui.design.AmountInput

internal class GroupLabels(
    private val r: Resources,
) {
    val you: String = r.getString(R.string.group_you)

    fun friends(n: Int): String = r.getQuantityString(R.plurals.group_friends_count, n, n)

    fun expenses(n: Int): String = r.getQuantityString(R.plurals.group_expenses_count, n, n)

    fun fundCaption(
        put: String,
        paid: String,
        holder: String,
    ): String = r.getString(R.string.group_fund_caption, put, paid, holder)

    fun fundLeft(amount: String): String = r.getString(R.string.group_fund_left, amount)

    fun fundShort(amount: String): String = r.getString(R.string.group_fund_short, amount)

    fun fundShortNote(): String = r.getString(R.string.group_fund_short_note)

    fun putIn(amount: String): String = r.getString(R.string.group_put_in, amount)

    fun paidFromFund(): String = r.getString(R.string.group_paid_from_fund_row)
}

@Composable
internal fun rememberGroupLabels(): GroupLabels {
    val resources = LocalContext.current.resources
    return remember(resources) { GroupLabels(resources) }
}

/** S9 — the fund card and the friends with what each put in; spent and budget come from the plan summary. */
internal fun buildGroupUi(
    plan: Plan,
    snap: GroupSnapshot,
    linked: List<FinanceRecord>,
    names: Map<String, String>,
    symbol: String,
    labels: GroupLabels,
): GroupDetailUi {
    fun m(c: Long) = AmountInput.formatMoney(c, symbol)

    fun nameOf(key: String) = if (key == ME_KEY) labels.you else names[key] ?: key
    val money = groupMoney(plan, snap, linked)
    val holder = snap.fundHolder
    val short = money.fundLeftCents < 0
    val hasFund = money.putInCents > 0 || money.paidFromFundCents > 0
    val fund =
        GroupFundUi(
            headline = if (short) labels.fundShort(m(-money.fundLeftCents)) else labels.fundLeft(m(money.fundLeftCents)),
            short = short,
            progress = if (money.putInCents > 0) (money.paidFromFundCents.toDouble() / money.putInCents).toFloat() else 1f,
            caption =
                if (short) {
                    labels.fundShortNote()
                } else {
                    labels.fundCaption(m(money.putInCents), m(money.paidFromFundCents), nameOf(holder))
                },
        ).takeIf { hasFund || snap.people.size > 1 }
    return GroupDetailUi(
        fund = fund,
        people =
            snap.people.map {
                val put = snap.putInBy(it.personKey)
                GroupPersonUi(
                    key = it.personKey,
                    name = nameOf(it.personKey),
                    isMe = it.personKey == ME_KEY,
                    holdsFund = it.personKey == holder,
                    inUse = snap.isInUse(it.personKey),
                    putInLabel = put.takeIf { c -> c > 0 }?.let { c -> labels.putIn(m(c)) },
                )
            },
        paidFromFundIds = snap.paidRecordIds(linked),
        fundLeftCents = money.fundLeftCents,
        closeWarning = needsCloseConfirm(money),
    )
}

internal fun fundOf(
    request: GroupCreateRequest,
    keys: List<String>,
): Map<String, Long> =
    request.friends.zip(keys).associate { (f, k) ->
        k to (Amount.parseOrNull(request.fundRaws[f.key].orEmpty())?.valueInCents ?: 0L)
    }

internal val loadingGroupUi = GroupDetailUi(fund = null, people = emptyList(), loading = true)
