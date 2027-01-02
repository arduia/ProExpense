package com.arduia.expense.feature.loan.entry

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.data.Result
import com.arduia.expense.data.SplitPeopleRepository
import com.arduia.expense.domain.Money
import com.arduia.expense.feature.loan.FromSplitRow
import com.arduia.expense.feature.loan.FromSplits
import com.arduia.expense.feature.loan.PeopleData
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.ui.people.FromSplitBillUi
import com.arduia.expense.feature.loan.ui.people.FromSplitRowUi
import com.arduia.expense.feature.loan.ui.people.FromSplitsActions
import com.arduia.expense.feature.loan.ui.people.FromSplitsScreen
import com.arduia.expense.feature.loan.ui.people.PersonTone
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastKind
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** The From splits page on live data; [onToast] null takes the toast away after Undo. */
@Composable
internal fun FromSplitsPage(
    data: PeopleData?,
    justAdded: Set<String>,
    canAdd: Boolean,
    actions: FromSplitsActions,
    onToast: (ProToastData?) -> Unit,
    modifier: Modifier = Modifier,
    formatMoney: (Money) -> String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val people: SplitPeopleRepository = koinInject()
    // A share being marked is not marked again by a second tap before its row leaves.
    val marking = remember { mutableStateListOf<String>() }
    val rows = data?.let { FromSplits.rows(it, justAdded) }

    fun mark(
        row: FromSplitRow,
        isPaid: Boolean,
        onDone: () -> Unit,
    ) {
        if (row.paidShareId in marking) return
        marking += row.paidShareId
        scope.launch {
            val stored = people.setPaid(row.paidShareId, isPaid) is Result.Success
            marking -= row.paidShareId
            if (stored) onDone() else onToast(couldNotSave(context))
        }
    }

    FromSplitsScreen(
        bills =
            rows?.let { FromSplits.byBill(it) }?.map { bill ->
                val date = PlatformDateFormatter.shortDateLabel(bill.split.recordedAtEpochMillis)
                FromSplitBillUi(
                    splitId = bill.split.id.value,
                    label = "${bill.split.title} · $date",
                    rows = bill.rows.map { it.toUi(context, formatMoney) },
                )
            },
        actions =
            actions.copy(
                onPaid = { ui ->
                    val row = rows?.firstOrNull { it.shareId == ui.shareId } ?: return@copy
                    mark(row, isPaid = true) {
                        val said =
                            when {
                                row.isOwedToYou -> R.string.from_splits_paid_back_toast
                                else -> R.string.from_splits_paid_toast
                            }
                        onToast(
                            ProToastData(
                                kind = ProToastKind.Done,
                                text = context.getString(said, ui.name, ui.amountText),
                                action =
                                    ProToastAction(context.getString(R.string.from_splits_undo)) {
                                        mark(row, isPaid = false) { onToast(null) }
                                    },
                            ),
                        )
                    }
                },
            ),
        modifier = modifier,
        canAdd = canAdd,
    )
}

internal fun FromSplitRow.toUi(
    context: Context,
    formatMoney: (Money) -> String,
): FromSplitRowUi {
    val amount = formatMoney(money)
    return FromSplitRowUi(
        shareId = shareId,
        splitId = splitId,
        name = name,
        initial = FromSplits.initialOf(name),
        billTitle = split.title,
        amountText = amount,
        owesText =
            context.getString(if (isOwedToYou) R.string.people_owes_you else R.string.people_you_owe_amount, amount),
        tone = if (isOwedToYou) PersonTone.OwesYou else PersonTone.YouOwe,
        isFriend = isFriend,
    )
}
