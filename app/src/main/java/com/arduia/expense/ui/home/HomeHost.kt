package com.arduia.expense.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.LateLoanDot
import com.arduia.expense.domain.LedgerSource
import com.arduia.expense.domain.LedgerSummary
import com.arduia.expense.domain.LoanNudge
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.ui.shell.ShellGate
import com.arduia.expense.ui.shell.allowsHomeOverlays
import java.util.Calendar

/** What the user has chosen on Home. Kept above the tab switch, so a trip to another tab changes nothing. */
internal class HomeHost(
    private val store: HomeLayoutStore,
    cardLabel: MutableState<String?>,
    isDebtSheetOpen: MutableState<Boolean>,
) {
    /** The label tapped since the app started (REQ-HOME-4 R4). */
    var cardLabel by cardLabel

    /** The week card's list of weeks; it floats above the page, so it closes with the sheets on lock. */
    var isWeekMenuOpen by mutableStateOf(false)

    var isDebtSheetOpen by isDebtSheetOpen

    var layout by mutableStateOf(store.load())
        private set

    var attempt by mutableIntStateOf(0)
        private set

    private var seenLateLoans by mutableStateOf(store.loadSeenLateLoans())

    fun changeLayout(next: HomeLayout) {
        // A new setting shows at once, even after a label was tapped.
        if (next.mainCard != layout.mainCard) cardLabel = null
        layout = next
        store.save(next)
    }

    fun retry() {
        attempt++
    }

    fun showsDebtDot(lateLoanIds: Set<String>): Boolean = LateLoanDot.isOn(lateLoanIds, seenLateLoans)

    fun sawLateLoans(lateLoanIds: Set<String>) {
        seenLateLoans = LateLoanDot.seenAfterOpening(lateLoanIds)
        store.saveSeenLateLoans(seenLateLoans)
    }
}

@Composable
internal fun rememberHomeHost(): HomeHost {
    val context = LocalContext.current
    val cardLabel = rememberSaveable { mutableStateOf<String?>(null) }
    val isDebtSheetOpen = rememberSaveable { mutableStateOf(false) }
    return remember { HomeHost(HomeLayoutStore(context), cardLabel, isDebtSheetOpen) }
}

/** A sheet never comes back by itself after the app was locked (REQ-HOME-4 R25). */
@Composable
internal fun HomeSheetClosesOnLock(
    host: HomeHost,
    gate: ShellGate,
) {
    LaunchedEffect(gate) {
        if (!gate.allowsHomeOverlays()) {
            host.isDebtSheetOpen = false
            host.isWeekMenuOpen = false
        }
    }
}

/** Loans others should have paid back by now; null while friends' balances are loading. */
internal fun lateLoanIds(
    ledger: PersonLedger?,
    now: Calendar,
): Set<String>? =
    ledger?.let {
        val dayEnd = now.timeInMillis + millisToNextDay(now.timeInMillis)
        LoanNudge.late(it, now.timeInMillis, dayEnd).map { loan -> loan.loanId }.toSet()
    }

/** The Debt sheet. Compose it inside the unlocked shell only, so a lock closes it. */
@Composable
internal fun HomeMoneySheetHost(
    host: HomeHost,
    ledger: PersonLedger?,
    homeCurrency: CurrencyCode,
    now: Calendar,
    actions: MoneySheetActions,
) {
    val open = host.isDebtSheetOpen
    val late = remember(ledger, now) { lateLoanIds(ledger, now) }
    LaunchedEffect(open, late) {
        if (open && late != null) host.sawLateLoans(late)
    }
    val summary =
        remember(ledger, homeCurrency) { ledger?.let { LedgerSummary.of(it, LedgerSource.LOAN, homeCurrency) } }
    MoneySheet(
        visible = open,
        state = MoneySheetState(summary, now.timeInMillis),
        actions = actions,
    )
}
