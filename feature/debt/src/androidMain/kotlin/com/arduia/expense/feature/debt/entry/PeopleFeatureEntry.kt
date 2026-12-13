package com.arduia.expense.feature.debt.entry

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.arduia.expense.domain.DebtDirection
import com.arduia.expense.domain.LedgerItem
import com.arduia.expense.domain.LedgerSource
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PersonBalance
import com.arduia.expense.feature.debt.AnswerSamePersonUseCase
import com.arduia.expense.feature.debt.ObservePeopleUseCase
import com.arduia.expense.feature.debt.PeopleData
import com.arduia.expense.feature.debt.PeopleModel
import com.arduia.expense.feature.debt.PeopleRow
import com.arduia.expense.feature.debt.PeopleTab
import com.arduia.expense.feature.debt.PersonSummary
import com.arduia.expense.feature.debt.R
import com.arduia.expense.feature.debt.RecordSettlementUseCase
import com.arduia.expense.feature.debt.SettleOutcome
import com.arduia.expense.feature.debt.ui.people.PeopleScreen
import com.arduia.expense.feature.debt.ui.people.PeopleUiState
import com.arduia.expense.feature.debt.ui.people.PersonDetailScreen
import com.arduia.expense.feature.debt.ui.people.PersonDetailUi
import com.arduia.expense.feature.debt.ui.people.PersonItemUi
import com.arduia.expense.feature.debt.ui.people.PersonRowUi
import com.arduia.expense.feature.debt.ui.people.SamePersonSheet
import com.arduia.expense.feature.debt.ui.people.SettleProblem
import com.arduia.expense.feature.debt.ui.people.SettleUi
import com.arduia.expense.feature.debt.ui.people.SettleUpSheet
import com.arduia.expense.feature.debt.ui.people.ShareSummarySheet
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.DatePickerScreen
import com.arduia.expense.ui.design.PlatformDateFormatter
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private const val SEARCH_THRESHOLD = 10

interface PeopleFeatureEntry {
    /** People list and Person detail in one overlay; [initialPersonKey] opens a person directly (Home card). */
    @Composable
    fun PeopleOverlay(
        onDismiss: () -> Unit,
        onSplitBill: () -> Unit,
        onRecordLoan: () -> Unit,
        modifier: Modifier = Modifier,
        homeCurrencySymbol: String = "$",
        homeCurrencyCode: String = "USD",
        initialPersonKey: String? = null,
        eventNames: Map<String, String> = emptyMap(),
        startWithShare: Boolean = false,
    )
}

internal class PeopleFeatureEntryImpl : PeopleFeatureEntry {
    @Composable
    override fun PeopleOverlay(
        onDismiss: () -> Unit,
        onSplitBill: () -> Unit,
        onRecordLoan: () -> Unit,
        modifier: Modifier,
        homeCurrencySymbol: String,
        homeCurrencyCode: String,
        initialPersonKey: String?,
        eventNames: Map<String, String>,
        startWithShare: Boolean,
    ) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val observe: ObservePeopleUseCase = koinInject()
        val recordSettlement: RecordSettlementUseCase = koinInject()
        val answerSame: AnswerSamePersonUseCase = koinInject()
        val dataOrNull by remember(observe) { observe() }.collectAsState(initial = null)

        var openTab by rememberSaveable { mutableStateOf(true) }
        var query by rememberSaveable { mutableStateOf("") }
        var selected by rememberSaveable { mutableStateOf(initialPersonKey) }
        var selectedCurrency by rememberSaveable { mutableStateOf<String?>(null) }
        var settleRaw by rememberSaveable { mutableStateOf<String?>(null) }
        var paidOnMillis by rememberSaveable { mutableStateOf<Long?>(null) }
        var paidOnPicker by rememberSaveable { mutableStateOf(false) }
        var shareText by rememberSaveable { mutableStateOf<String?>(null) }
        var reviewPair by rememberSaveable { mutableStateOf(false) }
        val startedOnDetail = remember { initialPersonKey != null }

        val data = dataOrNull
        var shareOpened by rememberSaveable { mutableStateOf(false) }
        val detailBalance =
            data?.let { d ->
                selected?.let { k ->
                    d.ledger.balancesFor(k).firstOrNull {
                        selectedCurrency == null ||
                            it.currency.code == selectedCurrency
                    }
                }
            }
        // A person who disappears (their last item removed) leaves the detail rather than showing a blank one.
        LaunchedEffect(data, selected) {
            if (data != null && selected != null && detailBalance == null) selected = null
        }

        val sheetBalance = detailBalance
        // Remind (REQ-PRD-2 R3) lands on the person with the editable summary already open, once.
        LaunchedEffect(sheetBalance, startWithShare) {
            if (startWithShare && !shareOpened && sheetBalance != null) {
                shareOpened = true
                shareText =
                    buildSummaryText(
                        context,
                        sheetBalance,
                        symbolFor(sheetBalance, homeCurrencySymbol, homeCurrencyCode),
                    )
            }
        }
        if (sheetBalance != null) {
            val symbol = symbolFor(sheetBalance, homeCurrencySymbol, homeCurrencyCode)
            PersonDetailScreen(
                detail = sheetBalance.toDetailUi(context, symbol, eventNames),
                onSettleUp = {
                    paidOnMillis = null
                    settleRaw = plainAmount(sheetBalance.net.amount.valueInCents)
                },
                onShare = { shareText = buildSummaryText(context, sheetBalance, symbol) },
                onBack = { if (startedOnDetail) onDismiss() else selected = null },
                modifier = modifier,
            )
            val raw = settleRaw
            val settleUi = raw?.let { settleUi(context, sheetBalance, it, symbol, paidOnMillis) }
            SettleUpSheet(
                visible = raw != null,
                settle = settleUi ?: SettleUi(sheetBalance.displayName, "", ""),
                onAmountChange = { settleRaw = it },
                onRecord = {
                    val amount = settleRaw ?: return@SettleUpSheet
                    scope.launch {
                        val at = paidOnMillis ?: System.currentTimeMillis()
                        if (recordSettlement(sheetBalance, amount, at) == SettleOutcome.Recorded) settleRaw = null
                    }
                },
                onClose = { settleRaw = null },
                onPickPaidOn = { paidOnPicker = true },
            )
            DatePickerScreen(
                visible = paidOnPicker,
                title = stringResource(R.string.people_settle_paid_on),
                initialEpochMillis = paidOnMillis ?: System.currentTimeMillis(),
                allowClear = false,
                onApply = { picked ->
                    paidOnMillis = pickedToPaidOn(picked, System.currentTimeMillis())
                    paidOnPicker = false
                },
                onClear = {},
                onDismiss = { paidOnPicker = false },
                maxEpochMillis = todayAsUtcMidnight(System.currentTimeMillis()),
            )
            ShareSummarySheet(
                visible = shareText != null,
                text = shareText.orEmpty(),
                onTextChange = { shareText = it },
                onShare = {
                    shareText?.let { sendText(context, it) }
                    shareText = null
                },
                onClose = { shareText = null },
            )
        } else {
            val state = peopleState(context, data, openTab, query, homeCurrencySymbol, homeCurrencyCode, eventNames)
            PeopleScreen(
                state = state,
                onTabChange = { openTab = it },
                onQueryChange = { query = it },
                onPersonClick = {
                    selected = it.key
                    selectedCurrency = it.currencyCode
                },
                onSplitBill = onSplitBill,
                onRecordLoan = onRecordLoan,
                onReviewPair = { reviewPair = true },
                onBack = onDismiss,
                modifier = modifier,
            )
            val pair = data?.pendingPairs?.firstOrNull()
            SamePersonSheet(
                visible = reviewPair && pair != null,
                pair = pair?.let { (a, b) -> displayName(data, a) to displayName(data, b) },
                onSame = { pair?.let { (a, b) -> scope.launch { answerSame(a, b, true) } } },
                onDifferent = { pair?.let { (a, b) -> scope.launch { answerSame(a, b, false) } } },
                onClose = { reviewPair = false },
            )
        }
    }
}

object PeopleFeatureUi : PeopleFeatureEntry by PeopleFeatureEntryImpl()

private fun displayName(
    data: PeopleData?,
    key: String,
): String =
    data
        ?.ledger
        ?.people()
        ?.firstOrNull { it.personKey == key }
        ?.displayName ?: key

private fun symbolFor(
    balance: PersonBalance,
    homeSymbol: String,
    homeCurrencyCode: String,
): String = if (balance.currency.code == homeCurrencyCode) homeSymbol else "${balance.currency.code} "

private const val CENTS_PER_UNIT = 100L

private fun plainAmount(cents: Long): String {
    val fraction = (cents % CENTS_PER_UNIT).toString().padStart(2, '0')
    return "${cents / CENTS_PER_UNIT}.$fraction"
}

private fun money(
    value: Money,
    symbol: String,
): String = AmountInput.formatMoney(value.amount.valueInCents, symbol)

private fun peopleState(
    context: Context,
    data: PeopleData?,
    openTab: Boolean,
    query: String,
    homeSymbol: String,
    homeCode: String,
    eventNames: Map<String, String>,
): PeopleUiState {
    if (data == null) return PeopleUiState(isLoading = true, openTab = openTab)
    val now = System.currentTimeMillis()
    val all = PeopleModel.rows(data.ledger, if (openTab) PeopleTab.OPEN else PeopleTab.SETTLED, now)
    val shown = PeopleModel.filterByName(all, query)
    val totals =
        data.ledger.totals(
            com.arduia.expense.domain
                .CurrencyCode(homeCode),
        )
    return PeopleUiState(
        openTab = openTab,
        owedToYouLabel = money(totals.owedToYou, homeSymbol),
        youOweLabel = money(totals.youOwe, homeSymbol),
        rows = shown.map { it.toRowUi(context, homeSymbol, homeCode, eventNames) },
        totalInTab = all.size,
        query = query,
        showSearch = all.size > SEARCH_THRESHOLD,
        pendingPair = data.pendingPairs.firstOrNull()?.let { (a, b) -> displayName(data, a) to displayName(data, b) },
    )
}

private fun PeopleRow.toRowUi(
    context: Context,
    homeSymbol: String,
    homeCode: String,
    eventNames: Map<String, String>,
): PersonRowUi {
    val res = context.resources
    val parts = mutableListOf<String>()
    if (openSplits > 0) parts += res.getQuantityString(R.plurals.people_row_splits, openSplits, openSplits)
    if (openLoans > 0) parts += res.getQuantityString(R.plurals.people_row_loans, openLoans, openLoans)
    eventId?.let { eventNames[it.value] }?.let { parts += it }
    val warn = (oldestOpenLoanAgeDays ?: 0) >= LOAN_AGE_WARN_DAYS
    if (warn && oldestOpenLoanAgeDays != null) {
        parts += res.getQuantityString(R.plurals.people_age_days, oldestOpenLoanAgeDays, oldestOpenLoanAgeDays)
    }
    val symbol = symbolFor(balance, homeSymbol, homeCode)
    val amount = money(balance.net, symbol)
    val settled = balance.openItems.isEmpty()
    return PersonRowUi(
        key = balance.personKey,
        currencyCode = balance.currency.code,
        name = balance.displayName,
        subtitle = if (settled) "" else parts.joinToString(" · "),
        subtitleWarn = warn,
        amountText =
            when {
                settled -> context.getString(R.string.people_settled_label)
                balance.isOwedToYou -> context.getString(R.string.people_owes_you, amount)
                else -> context.getString(R.string.people_you_owe_amount, amount)
            },
        owedToYou = balance.isOwedToYou,
    )
}

private const val LOAN_AGE_WARN_DAYS = 30

private fun PersonBalance.toDetailUi(
    context: Context,
    symbol: String,
    eventNames: Map<String, String>,
): PersonDetailUi {
    val even = openItems.isEmpty()
    return PersonDetailUi(
        name = displayName,
        netLabel = money(net, symbol),
        netCaption =
            when {
                even -> context.getString(R.string.people_net_even)
                isOwedToYou -> context.getString(R.string.people_net_owes_you, displayName)
                else -> context.getString(R.string.people_net_you_owe, displayName)
            },
        owedToYou = isOwedToYou,
        isEven = even,
        openItems = openItems.map { it.toItemUi(context, symbol, eventNames, settled = false) },
        settledItems = settledItems.map { it.toItemUi(context, symbol, eventNames, settled = true) },
    )
}

private fun LedgerItem.toItemUi(
    context: Context,
    symbol: String,
    eventNames: Map<String, String>,
    settled: Boolean,
): PersonItemUi {
    val kind =
        context.getString(
            if (source == LedgerSource.SPLIT) R.string.people_item_split else R.string.people_item_loan,
        )
    val meta =
        listOfNotNull(
            kind,
            eventId?.let { eventNames[it.value] },
            PlatformDateFormatter.shortDateLabel(atEpochMillis),
        )
    val owedToMe = direction == DebtDirection.OWED_TO_ME
    val shown = if (settled) money else openAmount
    val amount = money(shown, symbol)
    return PersonItemUi(
        title = title,
        meta = meta.joinToString(" · "),
        amountText = if (settled) amount else (if (owedToMe) "+" else "−") + amount,
        owedToYou = owedToMe,
        isLoan = source == LedgerSource.LOAN,
    )
}

private fun settleUi(
    context: Context,
    balance: PersonBalance,
    raw: String,
    symbol: String,
    paidOnMillis: Long?,
): SettleUi {
    val now = System.currentTimeMillis()
    val paidOn = paidOnMillis ?: now
    val open = balance.openItems
    val cents =
        com.arduia.expense.domain.Amount
            .parseOrNull(raw)
            ?.valueInCents ?: 0L
    val check =
        com.arduia.expense.domain.PersonLedger
            .checkSettle(balance, cents)
    val net = balance.net.amount.valueInCents
    return SettleUi(
        personName = balance.displayName,
        openLabel =
            context.getString(
                R.string.people_settle_open,
                money(balance.net, symbol),
                context.resources.getQuantityString(R.plurals.people_item_count, open.size, open.size),
            ),
        amountRaw = raw,
        paidOnLabel = PlatformDateFormatter.shortDateLabel(paidOn),
        problem =
            when {
                paidOn > now -> SettleProblem.InFuture
                else -> amountProblem(check, raw)
            },
        maxLabel = money(balance.net, symbol),
        partRemainingLabel =
            if (check == com.arduia.expense.domain.SettleCheck.Ok && cents < net) {
                AmountInput.formatMoney(net - cents, symbol)
            } else {
                null
            },
    )
}

private fun amountProblem(
    check: com.arduia.expense.domain.SettleCheck,
    raw: String,
): SettleProblem =
    when (check) {
        com.arduia.expense.domain.SettleCheck.Ok -> SettleProblem.None
        com.arduia.expense.domain.SettleCheck.TooMuch -> SettleProblem.TooMuch
        com.arduia.expense.domain.SettleCheck.NotPositive ->
            if (raw.isBlank()) SettleProblem.None else SettleProblem.NotPositive
        com.arduia.expense.domain.SettleCheck.InFuture -> SettleProblem.InFuture
    }

/** The date picker speaks UTC midnights; this is today's local date as one, the latest day it may pick. */
private fun todayAsUtcMidnight(now: Long): Long {
    val local =
        java.util.Calendar
            .getInstance()
            .apply { timeInMillis = now }
    return java.util.Calendar
        .getInstance(java.util.TimeZone.getTimeZone("UTC"))
        .apply {
            clear()
            set(
                local.get(java.util.Calendar.YEAR),
                local.get(java.util.Calendar.MONTH),
                local.get(java.util.Calendar.DAY_OF_MONTH),
            )
        }.timeInMillis
}

/** A picked day at the current time of day, never later than now (so picking today records now). */
private fun pickedToPaidOn(
    pickedUtcMidnight: Long,
    now: Long,
): Long {
    val picked =
        java.util.Calendar
            .getInstance(java.util.TimeZone.getTimeZone("UTC"))
            .apply { timeInMillis = pickedUtcMidnight }
    val nowLocal =
        java.util.Calendar
            .getInstance()
            .apply { timeInMillis = now }
    val at =
        java.util.Calendar
            .getInstance()
            .apply {
                timeInMillis = now
                set(
                    picked.get(java.util.Calendar.YEAR),
                    picked.get(java.util.Calendar.MONTH),
                    picked.get(java.util.Calendar.DAY_OF_MONTH),
                )
                set(java.util.Calendar.HOUR_OF_DAY, nowLocal.get(java.util.Calendar.HOUR_OF_DAY))
                set(java.util.Calendar.MINUTE, nowLocal.get(java.util.Calendar.MINUTE))
            }.timeInMillis
    return minOf(at, now)
}

private fun buildSummaryText(
    context: Context,
    balance: PersonBalance,
    symbol: String,
): String {
    val summary = PersonSummary.of(balance)
    val name = summary.personName
    val lines =
        summary.lines.map {
            val amount = AmountInput.formatMoney(it.money.amount.valueInCents, symbol)
            val date = PlatformDateFormatter.shortDateLabel(it.atEpochMillis)
            if (it.isOwedToYou) {
                context.getString(R.string.people_summary_owes_me, it.title, name, amount, date)
            } else {
                context.getString(R.string.people_summary_i_owe, it.title, name, amount, date)
            }
        }
    val net = AmountInput.formatMoney(summary.net.amount.valueInCents, symbol)
    val total =
        if (summary.isOwedToYou) {
            context.getString(R.string.people_summary_total_owes_me, name, net)
        } else {
            context.getString(R.string.people_summary_total_i_owe, name, net)
        }
    return (listOf(context.getString(R.string.people_summary_title, name)) + lines + total).joinToString("\n")
}

/** Hands the text to the system share sheet; nothing leaves the phone except through the app the user picks. */
internal fun sendText(
    context: Context,
    text: String,
) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
