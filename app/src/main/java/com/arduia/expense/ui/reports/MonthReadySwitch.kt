package com.arduia.expense.ui.reports

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.arduia.expense.R
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.feature.notifications.NotificationPermission
import com.arduia.expense.feature.notifications.RemindersController
import com.arduia.expense.reminders.ReminderFactsBuilder
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastKind
import org.koin.compose.koinInject
import java.util.Calendar

/** "Tell me when a month is ready" (REQ-REP-2 R14): on only while Android lets the app notify. */
@Stable
class MonthReadySwitch internal constructor(
    private val context: Context,
    private val reminders: RemindersController,
    private val calendarStart: () -> CalendarStart,
) {
    var isOn by mutableStateOf(false)
        private set
    internal var onAsk: () -> Unit = {}
    internal var onBlocked: () -> Unit = {}

    init {
        refresh()
    }

    /** Permission can change in system settings while the app is away. */
    internal fun refresh() {
        isOn = reminders.isMonthReadyOn() && NotificationPermission.isGranted(context)
    }

    fun set(on: Boolean) =
        when {
            !on -> store(false)
            NotificationPermission.needsRuntimeRequest(context) -> onAsk()
            NotificationPermission.isGranted(context) -> store(true)
            else -> onBlocked()
        }

    internal fun answered(isGranted: Boolean) = if (isGranted) store(true) else onBlocked()

    private fun store(on: Boolean) {
        reminders.setMonthReady(on, ReminderFactsBuilder.endedMonth(Calendar.getInstance(), calendarStart()))
        refresh()
    }
}

/** [onBlocked] gets the message that says where to allow notifications. */
@Composable
fun rememberMonthReadySwitch(
    calendarStart: CalendarStart,
    onBlocked: (ProToastData) -> Unit,
): MonthReadySwitch {
    val context = LocalContext.current
    val reminders: RemindersController = koinInject()
    val currentStart by rememberUpdatedState(calendarStart)
    val switch = remember(context, reminders) { MonthReadySwitch(context, reminders) { currentStart } }
    val text = stringResource(R.string.month_ready_permission_denied)
    val settings = stringResource(R.string.reminders_blocked_action)
    val show by rememberUpdatedState(onBlocked)
    val ask =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { switch.answered(it) }
    switch.onAsk = { ask.launch(Manifest.permission.POST_NOTIFICATIONS) }
    switch.onBlocked = {
        val openSettings = ProToastAction(settings) { NotificationPermission.openSystemSettings(context) }
        show(ProToastData(ProToastKind.Note, text, action = openSettings))
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { switch.refresh() }
    return switch
}
