package com.arduia.expense.reminders

import android.content.Context
import android.content.res.Configuration
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.arduia.expense.R
import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.CalendarStartRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.PersonAliasRepository
import com.arduia.expense.data.SettlementRepository
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.PersonAlias
import com.arduia.expense.domain.PersonLedger
import com.arduia.expense.feature.notifications.NotificationCategory
import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.feature.notifications.NotificationPermission
import com.arduia.expense.feature.notifications.NotificationPoster
import com.arduia.expense.feature.notifications.PushNotification
import com.arduia.expense.feature.notifications.Reminder
import com.arduia.expense.feature.notifications.ReminderFacts
import com.arduia.expense.feature.notifications.ReminderKind
import com.arduia.expense.feature.notifications.ReminderScheduler
import com.arduia.expense.feature.notifications.RemindersController
import com.arduia.expense.feature.sync.StartsOnDemand
import com.arduia.expense.storage.repository.peekLanguageTag
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.DateRangeText
import com.arduia.expense.ui.design.regionFirstDayOfWeek
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import com.arduia.expense.data.Result as DataResult

/** The once-a-day local check behind the Reminders switch (R18, R21, R22). It never touches the network. */
class ReminderWorker(
    private val context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {
    private val controller: RemindersController by inject()
    private val loans: LoanRepository by inject()
    private val splits: SharedCostRepository by inject()
    private val settlements: SettlementRepository by inject()
    private val aliases: PersonAliasRepository by inject()
    private val records: FinanceRecordRepository by inject()
    private val budget: BudgetRepository by inject()
    private val calendarStarts: CalendarStartRepository by inject()

    override suspend fun doWork(): Result {
        (context.applicationContext as? StartsOnDemand)?.ensureStarted()
        val poster = NotificationPoster(context)
        val words = context.inAppLanguage()
        val calendarStart = calendarStarts.observe().first().resolve(regionFirstDayOfWeek())
        RunRemindersUseCase(
            controller = controller,
            loadFacts = { loadFacts(calendarStart) },
            isPermitted = { NotificationPermission.isGranted(context) },
            post = { poster.post(it.toNotification(words, calendarStart)) },
        )()
        return Result.success()
    }

    private suspend fun loadFacts(calendarStart: CalendarStart): ReminderFacts {
        val loanList = loans.getAll().dataOrNull().orEmpty()
        val ledger =
            PersonLedger.build(
                splits.getAll().dataOrNull().orEmpty(),
                loanList,
                settlements.getAll().dataOrNull().orEmpty(),
                PersonAlias.canonicalMap(aliases.getAll().dataOrNull().orEmpty()),
            )
        return ReminderFactsBuilder.build(
            Calendar.getInstance(),
            loanList,
            ledger,
            records.getAll().dataOrNull().orEmpty(),
            budget
                .getMonthlyBudget()
                .dataOrNull()
                ?.amount
                ?.valueInCents,
            calendarStart,
        )
    }

    private fun <T> DataResult<T>.dataOrNull(): T? = (this as? DataResult.Success)?.data
}

/** The app's own language, not the phone's: a check runs without the screen that sets it. */
private fun Context.inAppLanguage(): Context {
    val locale = Locale.forLanguageTag(peekLanguageTag(this) ?: AppLanguage.DEFAULT.tag)
    return createConfigurationContext(Configuration(resources.configuration).apply { setLocale(locale) })
}

internal fun Reminder.toNotification(
    context: Context,
    calendarStart: CalendarStart,
): PushNotification {
    if (kind == ReminderKind.MONTH_READY) return monthReady(context, calendarStart)
    val (body, category) =
        when (kind) {
            ReminderKind.LOAN_30_DAYS -> R.string.reminder_loan_30_days to NotificationCategory.Reminder
            ReminderKind.LOAN_DUE_TODAY -> R.string.reminder_loan_due_today to NotificationCategory.Reminder
            ReminderKind.BUDGET_CLOSE -> R.string.reminder_budget_close to NotificationCategory.Budget
            else -> R.string.reminder_budget_used_up to NotificationCategory.Budget
        }
    // Fixed text only: no names or amounts ever reach the lock screen (R18, R24).
    return PushNotification(
        id = key,
        title = context.getString(R.string.app_name),
        body = context.getString(body),
        category = category,
        destination = NotificationDestination.Home,
        collapseKey = key,
    )
}

/**
 * Names the month, or its dates, and nothing else (REQ-REP-2 R14, REQ-MORE-4 R14).
 * A newer month takes the place of an unread one.
 */
private fun Reminder.monthReady(
    context: Context,
    calendarStart: CalendarStart,
): PushNotification {
    val locale = context.resources.configuration.locales[0]
    val title =
        if (calendarStart.isCalendarMonth) {
            val firstDay = checkNotNull(SimpleDateFormat("yyyy-MM", Locale.ROOT).parse(key))
            context.getString(R.string.reminder_month_ready, SimpleDateFormat("LLLL", locale).format(firstDay))
        } else {
            val month = calendarStart.month(LocalDate.parse(key))
            val dates = DateRangeText(context.resources, locale, month.end.year).monthDates(month, today = month.end)
            context.getString(R.string.reminder_month_ready_dates, dates)
        }
    return PushNotification(
        id = key,
        title = title,
        body = context.getString(R.string.reminder_month_ready_body),
        category = NotificationCategory.Reminder,
        destination = NotificationDestination.Reports,
        collapseKey = "month-ready",
    )
}

class WorkManagerReminderScheduler(
    private val context: Context,
) : ReminderScheduler {
    override fun setScheduled(scheduled: Boolean) {
        val manager = WorkManager.getInstance(context)
        if (scheduled) {
            val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS).build()
            manager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        } else {
            manager.cancelUniqueWork(WORK_NAME)
        }
    }

    private companion object {
        const val WORK_NAME = "reminders-daily"
    }
}
