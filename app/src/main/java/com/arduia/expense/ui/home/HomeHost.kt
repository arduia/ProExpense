package com.arduia.expense.ui.home

import androidx.activity.compose.LocalActivity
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.LateLoanDot
import com.arduia.expense.domain.LoanNudge
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.ui.shell.ShellGate
import com.arduia.expense.ui.shell.allowsHomeOverlays
import java.util.Calendar

/** What the user has chosen on Home. Kept above the tab switch, so a trip to another tab changes nothing. */
internal class HomeHost(
    private val store: HomeLayoutStore,
    cardLabel: MutableState<String?>,
    drivePinCardClosed: MutableState<Boolean> = mutableStateOf(false),
) {
    /** The label tapped since the app started (REQ-HOME-4 R4). */
    var cardLabel by cardLabel

    /** Closed for as long as the app stays open (REQ-SYNC-3 R36). */
    var isDrivePinCardClosed by drivePinCardClosed

    /** The week card's list of weeks; it floats above the page, so it closes on lock. */
    var isWeekMenuOpen by mutableStateOf(false)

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

    fun showsLoanDot(lateLoanIds: Set<String>): Boolean = LateLoanDot.isOn(lateLoanIds, seenLateLoans)

    /** Opening the Loans screen shows them, so the dot goes out; null while they are still being read. */
    fun sawLateLoans(lateLoanIds: Set<String>?) {
        if (lateLoanIds == null) return
        seenLateLoans = LateLoanDot.seenAfterOpening(lateLoanIds)
        store.saveSeenLateLoans(seenLateLoans)
    }
}

@Composable
internal fun rememberHomeHost(): HomeHost {
    val context = LocalContext.current
    val cardLabel = rememberSaveable { mutableStateOf<String?>(null) }
    val drivePinCardClosed = rememberSaveable { mutableStateOf(false) }
    return remember { HomeHost(HomeLayoutStore(context), cardLabel, drivePinCardClosed) }
}

/** A closed Drive PIN card is back the next time the app is opened, but not after a turn of the phone. */
@Composable
internal fun DrivePinCardReturns(host: HomeHost) {
    val activity = LocalActivity.current
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (activity?.isChangingConfigurations != true) host.isDrivePinCardClosed = false
    }
}

/** The list of weeks never comes back by itself after the app was locked (REQ-HOME-5 C17). */
@Composable
internal fun WeekMenuClosesOnLock(
    host: HomeHost,
    gate: ShellGate,
) {
    LaunchedEffect(gate) {
        if (!gate.allowsHomeOverlays()) host.isWeekMenuOpen = false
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
