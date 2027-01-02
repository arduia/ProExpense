package com.arduia.expense.feature.loan.entry

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.data.FriendRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.data.SplitPeopleRepository
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.BillShare
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.feature.loan.AddFriendController
import com.arduia.expense.feature.loan.AddFriendRequest
import com.arduia.expense.feature.loan.AddFriendResult
import com.arduia.expense.feature.loan.AddFriendState
import com.arduia.expense.feature.loan.BillTick
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.ui.people.BillTickUi
import com.arduia.expense.feature.loan.ui.people.PersonTone
import com.arduia.expense.feature.loan.ui.people.SameFriendSheet
import com.arduia.expense.feature.loan.ui.people.WhichBillsSheet
import com.arduia.expense.feature.loan.ui.people.WhichBillsUi
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastKind
import org.koin.compose.koinInject
import com.arduia.expense.shared.R as SharedR

/** The sheets of one add (REQ-SHC-3 R3, R4, R8–R11). They stay mounted, so each slides away with its words. */
@Composable
internal fun AddFriendFlowHost(
    session: FriendFormSession,
    request: AddFriendRequest?,
    onEnd: (AddFriendResult?) -> Unit,
    onFormFailed: () -> Unit,
    formatMoney: (Money) -> String,
) {
    val context = LocalContext.current
    val controller = request?.let { controllerOf(session, it) }
    val state = controller?.state?.collectAsState()?.value ?: AddFriendState.Working
    val answer by session.addResult.collectAsState()
    LaunchedEffect(answer, request?.opening) {
        val ended = answer ?: return@LaunchedEffect
        // An answer nobody waits for any more must not end a later add.
        if (request != null) {
            session.answerRead()
            if (ended.opening == request.opening) onEnd(ended.result)
        }
    }

    val bills = state as? AddFriendState.Bills
    val same = state as? AddFriendState.SameFriend
    val form = state as? AddFriendState.Form
    val close = { onEnd(controller?.close()) }

    WhichBillsSheet(
        visible = bills != null,
        ui = lastShown(bills?.toUi(context, formatMoney)) ?: WhichBillsUi(),
        onToggle = { index -> bills?.rows?.getOrNull(index)?.let { controller?.toggle(it.bill) } },
        onSave = { controller?.let { session.answer(it) { saveBills() } } },
        onClose = { if (bills?.isSaving == false) close() },
    )
    SameFriendSheet(
        visible = same != null,
        name = lastShown(same?.friend?.name).orEmpty(),
        isSaving = same?.isSaving == true,
        onSame = { controller?.let { session.answer(it) { sameFriend() } } },
        onSomeoneElse = { controller?.someoneElse() },
        onClose = { if (same?.isSaving == false) close() },
    )
    NewFriendFormHost(
        session = session,
        visible = form != null,
        opening = lastShown(request?.opening) ?: 0,
        initialName = form?.initialName.orEmpty(),
        // What was typed in Friends is typed on; a name from a bill is to be replaced.
        selectsName = request?.bill != null,
        onSaved = { friend -> controller?.let { session.answer(it) { formSaved(friend) } } },
        onClose = close,
        onFailed = onFormFailed,
        link =
            remember(controller) {
                controller?.let {
                    NewFriendLink(
                        create = it::create,
                        offered = it::offeredFriend,
                        isOnBill = it.request::isOnBill,
                        onUse = { friend -> session.answer(it) { use(friend) } },
                    )
                }
            },
    )
}

@Composable
private fun controllerOf(
    session: FriendFormSession,
    request: AddFriendRequest,
): AddFriendController {
    val people: SplitPeopleRepository = koinInject()
    val friends: FriendRepository = koinInject()
    val splits: SharedCostRepository = koinInject()
    return remember(session, request.opening) {
        session.adding(request.opening) {
            AddFriendController(request, people, friends.observeAll(), splits.observeAllIncludingArchived())
        }
    }
}

/** What a toast says about it; null for a friend used in a split that is not saved, where the icon says it all. */
fun AddFriendResult.toToast(context: Context): ProToastData? =
    when (this) {
        is AddFriendResult.Added ->
            when {
                isNew -> ProToastData(ProToastKind.Done, context.getString(R.string.friends_added_toast, friend.name))
                shareIds.isEmpty() -> null
                else -> {
                    val said = context.getString(R.string.friends_bill_joined_toast, friend.name)
                    ProToastData(ProToastKind.Done, said)
                }
            }
        is AddFriendResult.AlreadyOnBill ->
            ProToastData(ProToastKind.Note, context.getString(R.string.friends_already_on_bill, name))
        AddFriendResult.Failed -> couldNotSave(context)
    }

fun couldNotSave(context: Context): ProToastData {
    val said = context.getString(SharedR.string.could_not_save)
    return ProToastData(ProToastKind.Problem, said)
}

/** What a closing sheet still draws while it slides away. */
@Composable
private fun <T : Any> lastShown(value: T?): T? {
    var last by remember { mutableStateOf<T?>(null) }
    if (value != null && value != last) last = value
    return last
}

private fun AddFriendState.Bills.toUi(
    context: Context,
    formatMoney: (Money) -> String,
) = WhichBillsUi(
    name = name,
    rows = rows.map { it.toUi(context, formatMoney) },
    isStored = saved != null,
    isSaving = isSaving,
)

private fun BillTick.toUi(
    context: Context,
    formatMoney: (Money) -> String,
): BillTickUi {
    val date = PlatformDateFormatter.shortDateLabel(bill.atEpochMillis)
    return BillTickUi(
        title = bill.title,
        caption = if (isThisBill) context.getString(R.string.friends_bills_this, date) else date,
        amountText = if (bill.money.amount.valueInCents == 0L) "" else formatMoney(bill.money),
        tone =
            when {
                !bill.isOpen -> PersonTone.Neutral
                bill.isOwedToYou -> PersonTone.OwesYou
                else -> PersonTone.YouOwe
            },
        isTicked = isTicked,
        canUntick = !isThisBill,
    )
}

/** Bundle-safe, so the questions come back after the PIN lock or a turned phone. */
val AddFriendRequestSaver: Saver<AddFriendRequest?, Any> =
    listSaver(
        save = { request ->
            val bill = request?.bill
            when {
                request == null -> emptyList()
                bill == null -> listOf(request.opening, request.name)
                else ->
                    listOf(
                        request.opening,
                        request.name,
                        ArrayList(request.friendKeysOnBill),
                        ArrayList(request.otherKeysOnBill),
                        bill.shareId.orEmpty(),
                        bill.title,
                        bill.money.amount.valueInCents,
                        bill.money.currency.code,
                        bill.isOwedToYou,
                        bill.atEpochMillis,
                        bill.isOpen,
                    )
            }
        },
        restore = { saved ->
            val values = saved.iterator()
            if (!values.hasNext()) return@listSaver null
            val opening = values.next() as Int
            val name = values.next() as String
            if (!values.hasNext()) return@listSaver AddFriendRequest(opening, name)
            @Suppress("UNCHECKED_CAST")
            val friendKeys = (values.next() as List<String>).toSet()

            @Suppress("UNCHECKED_CAST")
            val otherKeys = (values.next() as List<String>).toSet()
            val bill =
                BillShare(
                    shareId = (values.next() as String).ifEmpty { null },
                    title = values.next() as String,
                    money = Money(Amount(values.next() as Long), CurrencyCode(values.next() as String)),
                    isOwedToYou = values.next() as Boolean,
                    atEpochMillis = values.next() as Long,
                    isOpen = values.next() as Boolean,
                )
            AddFriendRequest(opening, name, bill, friendKeys, otherKeys)
        },
    )
