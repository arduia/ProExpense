package com.arduia.expense.ui

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.arduia.expense.R
import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.CategoryRepository
import com.arduia.expense.data.DebtRepository
import com.arduia.expense.data.DefaultCategoryRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.LocaleRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.data.ThemeRepository
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Debt
import com.arduia.expense.domain.DebtDirection
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.FriendPicture
import com.arduia.expense.domain.LoanNudge
import com.arduia.expense.domain.LoanNudgeResult
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordKind
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.SHOW_SPLIT_AND_DEBT_ROWS
import com.arduia.expense.domain.SPLIT_ROW_SUBTITLE_TYPE
import com.arduia.expense.domain.countsAsPersonal
import com.arduia.expense.domain.debtRowSubtitleType
import com.arduia.expense.domain.debtRowTitle
import com.arduia.expense.domain.isVisibleInHomeRecents
import com.arduia.expense.domain.kind
import com.arduia.expense.domain.linkedRowId
import com.arduia.expense.domain.splitRowTitle
import com.arduia.expense.domain.tagLabel
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.feature.auth.shouldRelockOnBackground
import com.arduia.expense.feature.currency.CurrencyRepository
import com.arduia.expense.feature.debt.ObservePeopleUseCase
import com.arduia.expense.feature.debt.PeopleModel
import com.arduia.expense.feature.debt.PeopleRow
import com.arduia.expense.feature.debt.PeopleTab
import com.arduia.expense.feature.debt.ui.people.PersonPlanUi
import com.arduia.expense.feature.history.entry.JournalEntryActions
import com.arduia.expense.feature.logging.LogExpenseUseCase
import com.arduia.expense.feature.logging.LoggedExpenseHandoff
import com.arduia.expense.feature.logging.capture.CaptureSession
import com.arduia.expense.feature.logging.capture.captureAvailability
import com.arduia.expense.feature.logging.capture.modelSizeBytes
import com.arduia.expense.feature.logging.capture.ui.CaptureCallbacks
import com.arduia.expense.feature.logging.capture.ui.CaptureDeps
import com.arduia.expense.feature.logging.capture.ui.CaptureHost
import com.arduia.expense.feature.logging.capture.ui.CaptureMode
import com.arduia.expense.feature.logging.capture.ui.OnDeviceAiRoute
import com.arduia.expense.feature.logging.capture.ui.rememberAiModelStatus
import com.arduia.expense.feature.logging.dueDateTimeMillisInSystemZone
import com.arduia.expense.feature.logging.entry.planEntryState
import com.arduia.expense.feature.logging.entry.toCopyEntryState
import com.arduia.expense.feature.logging.entry.toDueEntryState
import com.arduia.expense.feature.logging.ui.ExpenseDraftPrefs
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.feature.onboarding.CompleteOnboardingUseCase
import com.arduia.expense.feature.onboarding.GetOnboardingStatusUseCase
import com.arduia.expense.feature.plan.PlanHubFilter
import com.arduia.expense.feature.plan.filterAndSort
import com.arduia.expense.feature.plan.summarize
import com.arduia.expense.feature.plan.ui.events.ItemCategories
import com.arduia.expense.feature.plan.ui.preview.EventBalanceUi
import com.arduia.expense.feature.sharedcost.ui.SplitPrefill
import com.arduia.expense.feature.sharedcost.ui.preview.EventOptionUi
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.PlatformDateFormatter
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.ProToastAction
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.rememberProSwipeGroupState
import com.arduia.expense.ui.design.resolveCategoryLabel
import com.arduia.expense.ui.home.HomeCaptureActions
import com.arduia.expense.ui.home.HomeCaptureRowState
import com.arduia.expense.ui.home.HomeDeleteRecordDialog
import com.arduia.expense.ui.home.HomeDeletedToast
import com.arduia.expense.ui.home.HomeOutcome
import com.arduia.expense.ui.home.HomePrefs
import com.arduia.expense.ui.home.HomeShell
import com.arduia.expense.ui.home.HomeWeekActions
import com.arduia.expense.ui.home.HomeWeekControl
import com.arduia.expense.ui.home.QuickAccessOrder
import com.arduia.expense.ui.home.QuickAccessPickerSheetContent
import com.arduia.expense.ui.home.QuickAccessPrefs
import com.arduia.expense.ui.home.dueDayLabel
import com.arduia.expense.ui.home.homeBudgetAlertState
import com.arduia.expense.ui.home.rememberHomeCaptureController
import com.arduia.expense.ui.home.rememberJournalRepeatBridge
import com.arduia.expense.ui.home.toHomeDueItem
import com.arduia.expense.ui.more.MoreBudgetScreen
import com.arduia.expense.ui.more.MoreFlow
import com.arduia.expense.ui.notifications.NotificationRouteHost
import com.arduia.expense.ui.notifications.NotificationsScreen
import com.arduia.expense.ui.notifications.applyNotificationRoute
import com.arduia.expense.ui.onboarding.saveIntroLanguage
import com.arduia.expense.ui.onboarding.saveIntroTheme
import com.arduia.expense.ui.preview.HomeActiveEventState
import com.arduia.expense.ui.preview.HomeBudgetSummaryState
import com.arduia.expense.ui.preview.HomeDayGroup
import com.arduia.expense.ui.preview.HomeLoanNudge
import com.arduia.expense.ui.preview.HomePersonItem
import com.arduia.expense.ui.preview.HomeTransactionItem
import com.arduia.expense.ui.preview.previewHomeEmpty
import com.arduia.expense.ui.shell.RecordRouteView
import com.arduia.expense.ui.shell.ShellGate
import com.arduia.expense.ui.shell.ShellNavDisplay
import com.arduia.expense.ui.shell.ShellRoute
import com.arduia.expense.ui.shell.allowsHomeOverlays
import com.arduia.expense.ui.shell.recordRouteView
import com.arduia.expense.ui.shell.rememberShellBackStack
import com.arduia.expense.ui.shell.shellGate
import com.arduia.expense.ui.splash.SplashScreen
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.tabTransition
import com.arduia.expense.widget.CaptureWidget
import com.arduia.expense.widget.WidgetLaunchTarget
import com.arduia.expense.widget.widgetLaunchTarget
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.atStartOfDayIn
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.arduia.expense.feature.sharedcost.R as SharedCostR

private const val SPLASH_DURATION_MILLIS = 1800L
private const val RECENT_HOME_LIMIT = 8

@Composable
fun ExpenseApp(
    features: FeatureUiRegistry = FeatureUiRegistry(),
    modifier: Modifier = Modifier,
    getOnboardingStatus: GetOnboardingStatusUseCase = koinInject(),
    completeOnboarding: CompleteOnboardingUseCase = koinInject(),
    financeRecordRepository: FinanceRecordRepository = koinInject(),
    categoryRepository: CategoryRepository = koinInject(),
    planRepository: PlanRepository = koinInject(),
    debtRepository: DebtRepository = koinInject(),
    sharedCostRepository: SharedCostRepository = koinInject(),
    observePeople: ObservePeopleUseCase = koinInject(),
    pinAuthRepository: PinAuthRepository = koinInject(),
    themeRepository: ThemeRepository = koinInject(),
    localeRepository: LocaleRepository = koinInject(),
    currencyRepository: CurrencyRepository = koinInject(),
    budgetRepository: BudgetRepository = koinInject(),
    defaultCategoryRepository: DefaultCategoryRepository = koinInject(),
    logExpense: LogExpenseUseCase = koinInject(),
    onThemeModeChanged: (com.arduia.expense.data.ThemeMode) -> Unit = {},
    onLanguageChanged: () -> Unit = {},
    pendingDestination: NotificationDestination? = null,
    onDestinationHandled: () -> Unit = {},
    pendingCapture: CaptureMode? = null,
    onCaptureHandled: () -> Unit = {},
) {
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var onboardingComplete by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var pinConfigured by remember { mutableStateOf<Boolean?>(null) }
    // Deliberately `remember`, not `rememberSaveable` — on API < 29, onSaveInstanceState can run
    // before the ON_STOP observer below resets this to false, so a saved-instance-state bundle
    // could restore `unlocked = true` after process death and skip the PIN gate entirely. Losing
    // this across process death is the correct behavior anyway (US-AUTH-4: always re-prompt).
    var unlocked by remember { mutableStateOf(false) }
    // Opt-in (Settings > "Stay unlocked while switching apps", default off) — loaded alongside
    // pinConfigured below and kept live by MoreFlow's onStayUnlockedInBackgroundChanged callback.
    var stayUnlockedInBackground by remember { mutableStateOf(false) }
    // Set when a Split/Debt-kind Recents/Journal row is tapped, so the overlay opens straight to
    // that record's own detail screen instead of its default list/history step.
    var sharedCostInitialViewingId by rememberSaveable { mutableStateOf<String?>(null) }
    var debtInitialSelectedRecordId by rememberSaveable { mutableStateOf<String?>(null) }
    // Which tab a deep-linked Debt/Split open came from (Journal vs Home Recents) — drives the
    // one-tap back-to-origin label/action on Debt Detail / Split Summary. Null for non-deep-link
    // opens (More tab, quick access), which keep their existing list/history back behavior.
    var debtDeepLinkOrigin by rememberSaveable { mutableStateOf<HomeNavTab?>(null) }
    var sharedCostDeepLinkOrigin by rememberSaveable { mutableStateOf<HomeNavTab?>(null) }
    // Set by Home's Split quick-access tile so the Split flow opens straight on the New Split
    // amount input instead of its History list.
    var sharedCostStartAtNewSplit by rememberSaveable { mutableStateOf(false) }
    var peopleInitialKey by rememberSaveable { mutableStateOf<String?>(null) }
    var peopleStartShare by rememberSaveable { mutableStateOf(false) }
    var sharedCostSplitPrefill by remember { mutableStateOf<SplitPrefill?>(null) }
    // REQ-PRD-1 R6/R8: the Voice or Scan receipt sheet over Home; null when closed.
    var captureMode by rememberSaveable { mutableStateOf<CaptureMode?>(null) }
    val aiModelStatus = rememberAiModelStatus()
    // TD-UI-2: tabs are the root entry; every full-screen flow is a route pushed above them.
    val shellStack = rememberShellBackStack()
    var selectedTab by rememberSaveable { mutableStateOf(HomeNavTab.Home) }
    var homeSelectedRecordId by rememberSaveable { mutableStateOf<String?>(null) }
    var quickLogLinkedEventId by rememberSaveable { mutableStateOf<String?>(null) }
    // An entry started from a plan is written in the plan's currency, so it counts toward that plan's spent.
    var quickLogCurrencyCode by rememberSaveable { mutableStateOf<String?>(null) }
    // REQ-HOME-2 R13–R17: Home's selected day (local start of day, null = today), kept above the
    // tab switch so the week and day survive a trip to Journal; the date a long-press adds for;
    // and whether Journal's day filter was set from Home (cleared when Journal is left, Q11).
    var homeSelectedDayMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var quickLogRecordedAtMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var journalDayFromHome by rememberSaveable { mutableStateOf(false) }
    var pendingDraftState by remember { mutableStateOf<ExpenseEntryState?>(null) }
    var draftCategoriesOpen by rememberSaveable { mutableStateOf(false) }
    var userName by rememberSaveable { mutableStateOf("") }
    var userCurrency by rememberSaveable { mutableStateOf("") }
    var homeCurrencyCode by rememberSaveable { mutableStateOf("USD") }
    var monthlyBudget by remember { mutableStateOf<Money?>(null) }
    var monthlyBudgetLoaded by remember { mutableStateOf(false) }
    var defaultCategoryId by rememberSaveable { mutableStateOf("food") }
    var showQuickAccessPicker by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    var quickAccessVisible by remember { mutableStateOf(QuickAccessPrefs.load(context)) }
    var budgetInviteDismissed by remember { mutableStateOf(HomePrefs.loadBudgetInviteDismissed(context)) }
    val coroutineScope = rememberCoroutineScope()
    var introThemeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    var introLanguage by remember { mutableStateOf(AppLanguage.DEFAULT) }
    LaunchedEffect(Unit) {
        (themeRepository.getThemeMode() as? Result.Success)?.let { introThemeMode = it.data }
        (localeRepository.getLanguageTag() as? Result.Success)?.let { introLanguage = AppLanguage.fromTag(it.data) }
    }
    // REQ-PRD-1 phase A: Due card, Skip/Undo, Recent swipe (Log again, Edit, Delete).
    val homeCapture = rememberHomeCaptureController()
    val homeDueRaw by homeCapture.dueItems.collectAsState()
    val homeLastSkip by homeCapture.lastSkip.collectAsState()
    val homeDeleteTarget by homeCapture.deleteTarget.collectAsState()
    val homeLastDelete by homeCapture.lastDelete.collectAsState()
    val homeOutcome by homeCapture.outcome.collectAsState()
    val homeSwipeGroup = rememberProSwipeGroupState()
    val peopleData by remember(observePeople) { observePeople() }.collectAsState(initial = null)
    val journalRepeatBridge = rememberJournalRepeatBridge()
    var quickLogPrefill by remember { mutableStateOf<ExpenseEntryState?>(null) }
    var pendingItemRecord by remember { mutableStateOf<com.arduia.expense.feature.plan.PlanItemRecordRequest?>(null) }
    // Hoisted above tab switching (same reason as spentByEvent below) — Journal's loaded pages
    // and filters live here so reselecting the tab resumes instantly instead of reloading.
    val journalTabState = features.history.rememberJournalTabState()

    // null (not emptyList()) until the first Flow emission arrives, so the empty-state
    // illustration doesn't flash on cold start before real data has had a chance to load.
    val recordsOrNull by financeRecordRepository.observeAll().collectAsState(initial = null)
    val recordsLoading = recordsOrNull == null
    val allRecords = recordsOrNull.orEmpty()
    // Event-only expenses (REQ-PLN-1 E12) stay out of every personal list and total; Plans still sees them.
    val records = remember(allRecords) { allRecords.filter { it.countsAsPersonal() } }
    // Collected once here (not re-subscribed every time Add Expense opens) so the category
    // chips are already resolved by the time the user taps Add — collectAsState(emptyList())
    // in the logging flow itself re-queried on every visit and flashed empty chips each time.
    val categoriesOrNull by categoryRepository.observeAll().collectAsState(initial = null)
    val categories = categoriesOrNull.orEmpty()
    // Both expense and income categories show together — direction is decided by which
    // category the user picks, not by a separate toggle (US-LOG income).
    val defaultCategoryChips =
        remember(categories) {
            categories.filter { !it.isCustom }.sortedBy { it.sortOrder }.map { it.id.value to it.name }
        }
    val customCategoryChips =
        remember(categories) {
            categories.filter { it.isCustom }.sortedBy { it.sortOrder }.map { it.id.value to it.name }
        }
    val categoryTypeById =
        remember(categories) {
            categories.associate { it.id.value to it.type }
        }
    val itemCategories =
        remember(defaultCategoryChips, customCategoryChips, categoryTypeById, defaultCategoryId) {
            fun List<Pair<String, String>>.expenseOnly() = filter { categoryTypeById[it.first] == RecordType.EXPENSE }
            ItemCategories(defaultCategoryChips.expenseOnly(), customCategoryChips.expenseOnly(), defaultCategoryId)
        }
    val itemLinkedRecordIds = features.plans.itemLinkedRecordIds()
    val eventsOrNull by planRepository.observeAll().collectAsState(initial = null)
    val eventsLoading = eventsOrNull == null
    val events = eventsOrNull.orEmpty()
    val debts by debtRepository.observeAll().collectAsState(emptyList())
    // Includes archived splits so their Journal/Home rows keep their title and deep link (REQ-SHC-2 R12).
    val sharedCosts by sharedCostRepository.observeAllIncludingArchived().collectAsState(emptyList())
    val eventNames = remember(events) { events.associate { it.id.value to it.name } }

    fun planCurrencyOf(planId: String): String {
        val plan = events.firstOrNull { it.id.value == planId }
        return plan?.currency?.code ?: homeCurrencyCode
    }
    val debtNames = remember(debts) { debts.associate { it.id.value to it.personName } }
    val sharedCostNames = remember(sharedCosts) { sharedCosts.associate { it.id.value to it.title } }
    val categoryNames = remember(categories) { categories.associate { it.id.value to it.name } }
    // Hoisted here (not inside EventsTab) so it survives Budget <-> other tab switches — it
    // previously lived in a remember scoped to EventsTab itself, which was torn down and
    // recreated (resetting to an empty map) every time the user navigated away and back.
    // Summed from the already-observed records Flow (not a one-shot EventRepository.getSpent
    // call) so the Budget tab and Event Detail summary react immediately to any add/edit/delete
    // of a linked expense, not just to the event itself changing.
    val planRates by remember { planRepository.observeAllRates() }.collectAsState(initial = emptyList())
    val planSummaries = remember(events, allRecords, planRates) { summarize(events, allRecords, planRates) }

    val homeSymbol = currencySymbol(homeCurrencyCode)

    // PC12: Home's header shows the Active plan with a limit whose ratio is highest (ties: soonest end date).
    val activeEvent =
        remember(planSummaries) {
            filterAndSort(planSummaries, PlanHubFilter.ACTIVE)
                .filter { it.progress != null }
                .maxByOrNull { it.progress!!.ratio }
        }
    val activeEventState =
        activeEvent?.let { summary ->
            val progress = summary.progress!!
            val plan = summary.plan
            HomeActiveEventState(
                eventId = plan.id.value,
                title = plan.name,
                dateRange = eventDatesLabel(plan.startDate, plan.endDate),
                spentLabel = AmountInput.formatMoney(progress.spentCents, currencySymbol(plan.currency.code)),
                budgetLabel = "of " + AmountInput.formatMoney(progress.limitCents, currencySymbol(plan.currency.code)),
                progress = progress.ratio.toFloat().coerceIn(0f, 1f),
                isOverBudget = progress.exceeded,
            )
        }

    val todaySection = stringResource(R.string.home_today_section)

    val dateLabel = remember { buildDateLabel() }
    val monthLabel = remember { buildMonthLabel() }

    LaunchedEffect(Unit) {
        val status = getOnboardingStatus()
        onboardingComplete = status.isComplete
        if (userName.isBlank()) userName = status.displayName
    }

    LaunchedEffect(onboardingComplete) {
        if (onboardingComplete == true) {
            ExpenseDraftPrefs.load(context)?.let { draft ->
                pendingDraftState = draft
                shellStack.open(ShellRoute.QuickLog)
            }
        }
    }

    LaunchedEffect(onboardingComplete, userCurrency) {
        when (val result = currencyRepository.getSettings()) {
            is Result.Success -> homeCurrencyCode = result.data.homeCurrency.code
            is Result.Error -> Unit
        }
    }

    LaunchedEffect(onboardingComplete) {
        when (val result = budgetRepository.getMonthlyBudget()) {
            is Result.Success -> monthlyBudget = result.data
            is Result.Error -> Unit
        }
        monthlyBudgetLoaded = true
        when (val result = defaultCategoryRepository.getDefaultCategoryId()) {
            is Result.Success -> result.data?.let { defaultCategoryId = it }
            is Result.Error -> Unit
        }
    }

    // Visible unconditionally (Debt & totals decision), but never counted toward spend/income
    // totals below — only a toggle-on debt (already a real, linked FinanceRecord in `records`)
    // does that.
    val visibleDebts = remember(debts) { debts.filter { !it.recordAsTransaction } }

    val homeWeekOffset = HomeWeekNavigation.weekOffsetOf(homeSelectedDayMillis, Calendar.getInstance())
    val oldestRecordMillis = remember(records) { records.minOfOrNull { it.recordedAtEpochMillis } }
    val homeWeekControl =
        HomeWeekControl(
            selectedIndex = HomeWeekNavigation.dayIndexOf(homeSelectedDayMillis, Calendar.getInstance()),
            onSelectDay = { index ->
                homeSelectedDayMillis = HomeWeekNavigation.dayAt(homeWeekOffset, index, Calendar.getInstance())
            },
            actions =
                HomeWeekActions(
                    onStepDay = { direction ->
                        homeSelectedDayMillis =
                            HomeWeekNavigation.stepDay(
                                homeSelectedDayMillis,
                                direction,
                                Calendar.getInstance(),
                                oldestRecordMillis,
                            )
                    },
                    onShiftWeek = { delta ->
                        homeSelectedDayMillis =
                            HomeWeekNavigation.shiftWeek(
                                homeSelectedDayMillis,
                                delta,
                                Calendar.getInstance(),
                                oldestRecordMillis,
                            )
                    },
                    onBackToThisWeek = { homeSelectedDayMillis = null },
                    onAddForDay = { index ->
                        val now = Calendar.getInstance()
                        val day = HomeWeekNavigation.dayAt(homeWeekOffset, index, now)
                        quickLogRecordedAtMillis = HomeWeekNavigation.dateAtCurrentTime(day, now)
                        shellStack.open(ShellRoute.QuickLog)
                    },
                    onOpenDay = { index ->
                        val now = Calendar.getInstance()
                        val day = HomeWeekNavigation.dayAt(homeWeekOffset, index, now) ?: now.timeInMillis
                        val (year, month, dayOfMonth) = HomeWeekNavigation.calendarDate(day, now)
                        journalTabState.showDay(year, month, dayOfMonth)
                        journalDayFromHome = true
                        homeSelectedRecordId = null
                        selectedTab = HomeNavTab.Journal
                    },
                ),
        )
    // REQ-HIS-2 R7: Journal's filter and search end with the visit, and so does a day Home set there (Q11).
    LaunchedEffect(selectedTab) {
        if (selectedTab != HomeNavTab.Journal) {
            journalTabState.leave()
            if (journalDayFromHome) journalTabState.showThisWeek()
            journalDayFromHome = false
        }
    }

    val homeState =
        if (records.isEmpty() && visibleDebts.isEmpty()) {
            previewHomeEmpty.copy(
                greetingName = userName,
                dateLabel = dateLabel,
                monthLabel = monthLabel,
                activeEvent = activeEventState,
                isLoading = recordsLoading,
                budgetLoaded = monthlyBudgetLoaded,
            )
        } else {
            val monthStart =
                (Calendar.getInstance() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
            val monthEnd = (monthStart.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
            val recordsThisMonth =
                records.filter {
                    it.recordedAtEpochMillis >= monthStart.timeInMillis &&
                        it.recordedAtEpochMillis < monthEnd.timeInMillis
                }
            // "Spend this month" (US-HOME-1), not all-time — the header label promises a monthly
            // figure, and only expenses count as spend (income must not offset it).
            val totalCents =
                recordsThisMonth
                    .filter { it.type == RecordType.EXPENSE }
                    .sumOf { it.homeCurrencyMoney.amount.valueInCents }
            val totalLabel = AmountInput.formatMoney(totalCents, homeSymbol)
            val budgetSummary = computeBudgetSummary(records, monthlyBudget, homeSymbol)
            // Recent shows the last 5-10 entries (US-HOME-2), not the entire history — toggle-off
            // debts are merged in before truncating (see buildHomeDayGroups).
            val dayGroups =
                buildHomeDayGroups(
                    records = records,
                    visibleDebts = visibleDebts,
                    linkNames = HomeLinkNames(eventNames, debtNames, sharedCostNames, categoryNames),
                    homeCurrencySymbol = homeSymbol,
                    limit = RECENT_HOME_LIMIT,
                )
            // The week chart walks every record; rebuild it only when its inputs change, not per recomposition.
            val (pace, week) =
                remember(
                    records,
                    monthlyBudget,
                    homeSymbol,
                    eventNames,
                    debtNames,
                    sharedCostNames,
                    categoryNames,
                    homeWeekOffset,
                ) {
                    val now = Calendar.getInstance()
                    val pace =
                        buildHomePace(
                            spentCents = monthExpenseCents(records, now),
                            budgetCents = monthlyBudget?.amount?.valueInCents,
                            daysRemainingAfterToday = daysRemainingAfterToday(now),
                            symbol = homeSymbol,
                        )
                    val week =
                        buildHomeWeek(
                            records = records,
                            symbol = homeSymbol,
                            safePerDayCents = pace?.safePerDayCents,
                            now = now,
                            toItem = { record ->
                                record.toHomeTransactionItem(eventNames, debtNames, sharedCostNames, categoryNames)
                            },
                            weekOffset = homeWeekOffset,
                        )
                    pace to week
                }
            previewHomeEmpty.copy(
                greetingName = userName,
                dateLabel = dateLabel,
                monthLabel = monthLabel,
                monthSpend = totalLabel,
                showEmptyHint = false,
                dayGroups = dayGroups,
                sparklinePoints = buildSparklinePoints(records),
                budgetSummary = budgetSummary,
                activeEvent = activeEventState,
                pace = pace,
                week = week,
                budgetLoaded = monthlyBudgetLoaded,
            )
        }

    val expenseSavedMessage = stringResource(R.string.toast_expense_saved_home)
    val pinSetupSuccessMessage = stringResource(com.arduia.expense.feature.auth.R.string.pin_setup_success)
    var actionToastMessage by remember { mutableStateOf<String?>(null) }

    val onExpenseSaved: (LoggedExpenseHandoff) -> Unit = { _ ->
        shellStack.close(ShellRoute.QuickLog)
        quickLogLinkedEventId = null
        quickLogCurrencyCode = null
        quickLogRecordedAtMillis = null
        pendingDraftState = null
        quickLogPrefill = null
        homeCapture.finishDueLog(saved = true)
        // Shown here (post-dismiss) rather than inside QuickLogFlow itself — that composable
        // unmounts as soon as the save completes, before its own toast could ever render.
        actionToastMessage = expenseSavedMessage
    }

    val nowMillis = System.currentTimeMillis()
    val homeDueItems = homeDueRaw?.map { it.toHomeDueItem(categoryNames, nowMillis) }
    val homePeople =
        peopleData?.let { data ->
            PeopleModel
                .rows(data.ledger, PeopleTab.OPEN, nowMillis)
                .take(HOME_PEOPLE_CARD_ROWS)
                .map { it.toHomePersonItem(context) }
        }
    val splitEventOptions =
        remember(events) {
            events
                .filter { it.status == PlanStatus.ACTIVE && !it.archived && it.type == PlanType.GROUP }
                .sortedByDescending { it.createdAtEpochMillis }
                .map { EventOptionUi(it.id.value, it.name, eventDatesLabel(it.startDate, it.endDate)) }
        }
    val homePeopleNudge =
        peopleData?.let { data -> LoanNudge.of(data.ledger, nowMillis, endOfLocalDay(nowMillis))?.toHomeNudge(context) }
    val eventBalanceLines =
        remember(peopleData, events) {
            peopleData?.let { data ->
                events.associate { event ->
                    event.id.value to
                        data.ledger.eventBalances(EventId(event.id.value)).map { b ->
                            val symbol = currencySymbol(b.currency.code)
                            val amount = AmountInput.formatMoney(b.net.amount.valueInCents, symbol)
                            val line =
                                context.getString(
                                    if (b.isOwedToYou) {
                                        com.arduia.expense.feature.debt.R.string.people_event_line_owes_me
                                    } else {
                                        com.arduia.expense.feature.debt.R.string.people_event_line_i_owe
                                    },
                                    b.displayName,
                                    amount,
                                )
                            line to b.isOwedToYou
                        }
                }
            }
        }
    val eventBalances =
        eventBalanceLines
            ?.mapValues { (_, lines) -> lines.map { (line, owed) -> EventBalanceUi("", line, owed) } }
            .orEmpty()
    val homeBudgetAlert =
        homeBudgetAlertState(
            spentCents = monthExpenseCents(records, Calendar.getInstance()),
            budgetCents = monthlyBudget?.amount?.valueInCents,
            symbol = homeSymbol,
        )
    val homeCaptureActions =
        HomeCaptureActions(
            onLogDue = { ruleId ->
                homeCapture.startDueLog(ruleId)?.let { item ->
                    quickLogPrefill =
                        item.rule.toDueEntryState(
                            recordedAtEpochMillis =
                                dueDateTimeMillisInSystemZone(item.dueEpochDay, System.currentTimeMillis()),
                            homeCurrencyCode = homeCurrencyCode,
                        )
                    shellStack.open(ShellRoute.QuickLog)
                }
            },
            onSkipDue = { ruleId ->
                val title = homeDueItems?.firstOrNull { it.ruleId == ruleId }?.title.orEmpty()
                actionToastMessage = null
                homeCapture.skip(ruleId, title)
            },
            onLogAgain = { recordId ->
                records.firstOrNull { it.id.value == recordId }?.let { record ->
                    quickLogPrefill = record.toCopyEntryState(System.currentTimeMillis())
                    shellStack.open(ShellRoute.QuickLog)
                }
            },
            onEditRecord = { recordId -> shellStack.open(ShellRoute.EditRecord(recordId)) },
            onDeleteRecord = { recordId ->
                records.firstOrNull { it.id.value == recordId }?.let { record ->
                    val title =
                        record.note?.trim()?.takeIf { it.isNotEmpty() }
                            ?: resolveCategoryLabel(record.categoryId.value, categoryNames)
                    actionToastMessage = null
                    homeCapture.requestDelete(recordId, title)
                }
            },
            onViewBudget = { shellStack.open(ShellRoute.HomeBudget) },
            onVoice = { captureMode = CaptureMode.Voice },
            onScan = { captureMode = CaptureMode.Scan },
            onTurnOnCapture = { shellStack.open(ShellRoute.OnDeviceAi) },
            onPersonClick = { key, _ ->
                peopleInitialKey = key
                peopleStartShare = false
                shellStack.open(ShellRoute.People)
            },
            onSeeAllPeople = {
                peopleInitialKey = null
                peopleStartShare = false
                shellStack.open(ShellRoute.People)
            },
            onRemindPerson = { key, _ ->
                peopleInitialKey = key
                peopleStartShare = true
                shellStack.open(ShellRoute.People)
            },
        )
    // The same actions as on Home, for any entry the Journal lists.
    val journalEntryActions =
        JournalEntryActions(
            onEdit = homeCaptureActions.onEditRecord,
            onLogAgain = { recordId ->
                allRecords.firstOrNull { it.id.value == recordId }?.let { record ->
                    quickLogPrefill = record.toCopyEntryState(System.currentTimeMillis())
                    shellStack.open(ShellRoute.QuickLog)
                }
            },
            onDelete = { recordId, title ->
                actionToastMessage = null
                homeCapture.requestDelete(recordId, title)
            },
        )
    val homeCaptureRow = HomeCaptureRowState(captureAvailability(aiModelStatus), aiModelStatus?.modelSizeBytes() ?: 0)
    val entryDeletedMessage = stringResource(R.string.home_entry_deleted)
    val deleteFailedMessage = stringResource(R.string.home_delete_failed)
    val undoFailedMessage = stringResource(R.string.home_undo_failed)
    val skipFailedMessage = stringResource(R.string.home_skip_failed)
    LaunchedEffect(homeOutcome) {
        when (homeOutcome) {
            HomeOutcome.DELETED -> actionToastMessage = entryDeletedMessage
            HomeOutcome.DELETE_FAILED -> actionToastMessage = deleteFailedMessage
            HomeOutcome.UNDO_FAILED -> actionToastMessage = undoFailedMessage
            HomeOutcome.SKIP_FAILED -> actionToastMessage = skipFailedMessage
            null -> Unit
        }
        if (homeOutcome != null) homeCapture.clearOutcome()
    }

    val onTabSelected: (HomeNavTab) -> Unit = { tab ->
        if (tab == HomeNavTab.Home ||
            tab == HomeNavTab.Budget ||
            tab == HomeNavTab.Journal ||
            tab == HomeNavTab.More
        ) {
            // When the user manually navigates to Journal, clear the home-originated row
            // selection so the journal doesn't pre-jump to a record from a previous session.
            // Do NOT clear it when we programmatically switch to Journal from onRowClick — that
            // selection is what drives initialSelectedRowId in JournalFlow and is needed for the
            // back-to-home navigation in JournalDetailScreen.onBack.
            if (tab == HomeNavTab.Journal && selectedTab != HomeNavTab.Journal) {
                homeSelectedRecordId = null
            }
            selectedTab = tab
        }
    }

    // A tapped push (REQ-NOTIF-2 R10) — applied beneath the PIN gate, so locking still comes first.
    LaunchedEffect(pendingDestination) {
        val destination = pendingDestination ?: return@LaunchedEffect
        applyNotificationRoute(
            destination,
            object : NotificationRouteHost {
                override fun closeOverlays() {
                    shellStack.close(ShellRoute.Reports)
                    shellStack.close(ShellRoute.Debt)
                    shellStack.close(ShellRoute.People)
                    shellStack.close(ShellRoute.SharedCosts)
                    shellStack.close(ShellRoute.Categories)
                }

                override fun selectTab(tab: HomeNavTab) = onTabSelected(tab)

                override fun setNotificationsVisible(visible: Boolean) {
                    if (visible) {
                        shellStack.open(ShellRoute.Notifications)
                    } else {
                        shellStack.close(ShellRoute.Notifications)
                    }
                }
            },
        )
        onDestinationHandled()
    }

    LaunchedEffect(Unit) {
        delay(SPLASH_DURATION_MILLIS)
        showSplash = false
    }

    LaunchedEffect(onboardingComplete) {
        if (onboardingComplete == true) {
            when (val result = pinAuthRepository.isPinConfigured()) {
                is Result.Success -> pinConfigured = result.data
                is Result.Error -> pinConfigured = false
            }
            when (val result = pinAuthRepository.isStayUnlockedInBackgroundEnabled()) {
                is Result.Success -> stayUnlockedInBackground = result.data
                is Result.Error -> Unit
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP && shouldRelockOnBackground(stayUnlockedInBackground)) {
                    unlocked = false
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val gate =
        shellGate(
            showSplash = showSplash,
            onboardingComplete = onboardingComplete,
            hasPendingDraft = pendingDraftState != null,
            pinConfigured = pinConfigured,
            unlocked = unlocked,
        )
    val motion = ProExpenseTheme.motion

    // REQ-PRD-1 R10/R24: a widget tap starts its capture only once the shell is unlocked and the model
    // status is known; a removed model opens On-device AI instead.
    LaunchedEffect(pendingCapture, gate, aiModelStatus) {
        val requested = pendingCapture
        val status = aiModelStatus
        if (requested != null && status != null && gate.allowsHomeOverlays()) {
            onTabSelected(HomeNavTab.Home)
            when (widgetLaunchTarget(status)) {
                WidgetLaunchTarget.Capture -> captureMode = requested
                WidgetLaunchTarget.OnDeviceAi -> shellStack.open(ShellRoute.OnDeviceAi)
            }
            onCaptureHandled()
        }
    }
    LaunchedEffect(aiModelStatus) { CaptureWidget.offerIfReady(context, aiModelStatus) }

    val pinSetupOpen = ShellRoute.PinSetup in shellStack
    LaunchedEffect(pinSetupOpen) {
        if (!pinSetupOpen && onboardingComplete == true) {
            when (val result = pinAuthRepository.isPinConfigured()) {
                is Result.Success -> pinConfigured = result.data
                is Result.Error -> Unit
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        when (gate) {
            ShellGate.Splash -> SplashScreen()
            ShellGate.Onboarding ->
                features.onboarding.FirstLaunchFlow(
                    language = introLanguage,
                    themeMode = introThemeMode,
                    onThemeModeChange = { mode ->
                        introThemeMode = mode
                        onThemeModeChanged(mode)
                        coroutineScope.launch { saveIntroTheme(themeRepository, mode) }
                    },
                    onLanguageChange = { language ->
                        introLanguage = language
                        // Persist before recreate: attachBaseContext re-reads the saved tag.
                        coroutineScope.launch { saveIntroLanguage(localeRepository, language, onLanguageChanged) }
                    },
                    onComplete = { handoff ->
                        userName = handoff.profileName
                        userCurrency = handoff.currencyCode
                        coroutineScope.launch {
                            withContext(NonCancellable) {
                                completeOnboarding(handoff.profileName, handoff.currencyCode)
                                // Resolve pinConfigured before flipping onboardingComplete so both
                                // land in the same recomposition — otherwise the Home branch below
                                // briefly falls through to its Splash fallback while pinConfigured
                                // is still null, flashing the splash screen a second time.
                                pinConfigured =
                                    when (val result = pinAuthRepository.isPinConfigured()) {
                                        is Result.Success -> result.data
                                        is Result.Error -> false
                                    }
                            }
                            onboardingComplete = true
                        }
                    },
                )
            ShellGate.DraftRestore -> {
                // A restorable draft is never gated behind PIN (US-LOG-7) — resolve it first.
                features.logging.QuickLogFlow(
                    onDismiss = {
                        draftCategoriesOpen = false
                        pendingDraftState = null
                    },
                    onSaved = onExpenseSaved,
                    currencyCode = homeCurrencyCode,
                    defaultCategoryId = defaultCategoryId,
                    initialDraftState = pendingDraftState,
                    homeCurrencySymbol = homeSymbol,
                    defaultCategories = defaultCategoryChips,
                    customCategories = customCategoryChips,
                    categoryTypes = categoryTypeById,
                    onAddCategory = { draftCategoriesOpen = true },
                )
                // Kept off the back stack: the shell isn't composed until the draft is resolved,
                // and the lock still covers Categories (US-AUTH-4 S7).
                if (draftCategoriesOpen && !(pinConfigured == true && !unlocked)) {
                    features.categories.CategoryListFlow(onBack = { draftCategoriesOpen = false })
                }
            }
            ShellGate.PinLock ->
                features.auth.PinLockFlow(
                    onUnlocked = { unlocked = true },
                    modifier = Modifier,
                )
            ShellGate.Shell -> {
                // The Plans tab (no id) and one plan's own screen are the same feature entry.
                val plansScreen: @Composable (String?) -> Unit = { planId ->
                    features.plans.PlansTab(
                        plans = events,
                        onTabSelected = onTabSelected,
                        onAddClick = {
                            shellStack.open(ShellRoute.QuickLog)
                        },
                        records = allRecords,
                        homeCurrency =
                            com.arduia.expense.domain
                                .CurrencyCode(homeCurrencyCode),
                        categoryNames = categoryNames,
                        initialSelectedPlanId = planId,
                        onOpenPlan = { shellStack.open(ShellRoute.Plan(it)) },
                        onLeavePlan = planId?.let { { shellStack.close(ShellRoute.Plan(it)) } },
                        onOpenFriend = { shellStack.openOrReturn(ShellRoute.Person(it)) },
                        onAddTaggedExpense = { eventId ->
                            quickLogLinkedEventId = eventId
                            quickLogCurrencyCode = planCurrencyOf(eventId)
                            shellStack.open(ShellRoute.QuickLog)
                        },
                        itemCategories = itemCategories,
                        onRecordItem = { request, title, costRaw, itemCategoryId ->
                            pendingItemRecord = request
                            quickLogLinkedEventId = request.planId
                            quickLogCurrencyCode = planCurrencyOf(request.planId)
                            quickLogPrefill =
                                planEntryState(
                                    costRaw = costRaw,
                                    title = title,
                                    currencyCode = planCurrencyOf(request.planId),
                                    homeCurrencyCode = homeCurrencyCode,
                                    categoryId = itemCategoryId ?: defaultCategoryId,
                                    recordedAtEpochMillis = System.currentTimeMillis(),
                                )
                            shellStack.open(ShellRoute.QuickLog)
                        },
                        pendingItemRecord = pendingItemRecord,
                        onItemRecordLinked = { pendingItemRecord = null },
                        onExpenseClick = { shellStack.openOrReturn(ShellRoute.Record(it)) },
                        homeCurrencySymbol = homeSymbol,
                        isLoading = eventsLoading,
                        planBalances = eventBalances,
                        onShareBalances = { eventId ->
                            val title =
                                events.firstOrNull { it.id.value == eventId }?.name.orEmpty()
                            val lines = eventBalanceLines.orEmpty()[eventId].orEmpty()
                            val heading =
                                context.getString(
                                    com.arduia.expense.feature.debt.R.string.people_event_title,
                                    title,
                                )
                            val send =
                                Intent(Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(
                                        Intent.EXTRA_TEXT,
                                        eventShareText(heading, lines.map { it.first }),
                                    )
                            context.startActivity(
                                Intent
                                    .createChooser(send, null)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        },
                    )
                }
                val friendPlanRows: @Composable (String) -> List<PersonPlanUi>? = { personKey ->
                    features.plans.friendPlans(personKey)?.map {
                        PersonPlanUi(it.planId, it.name, it.kind.glyph, it.caption, it.archived)
                    }
                }
                ShellNavDisplay(backStack = shellStack) { route ->
                    when (route) {
                        ShellRoute.Tabs -> {
                            HomeTabBackHandler(selectedTab = selectedTab, onHome = { selectedTab = HomeNavTab.Home })
                            // REQ-UI-2 R5: tabs are peers — a cross-fade in place, never a slide.
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = { motion.tabTransition() },
                                label = "shellTabs",
                            ) { tab ->
                                // R9 backstop: the held outgoing tab is opaque even if a tab root is not.
                                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
                                    when (tab) {
                                        HomeNavTab.Budget ->
                                            plansScreen(null)
                                        HomeNavTab.Journal ->
                                            features.history.JournalTab(
                                                state = journalTabState,
                                                selectedTab = tab,
                                                onTabSelected = onTabSelected,
                                                onAddClick = { shellStack.open(ShellRoute.QuickLog) },
                                                initialSelectedRowId = homeSelectedRecordId,
                                                entryActions = journalEntryActions,
                                                categories = categories,
                                                events = events,
                                                debts = debts,
                                                sharedCosts = sharedCosts,
                                                homeCurrencySymbol = homeSymbol,
                                                onOpenLinkedEvent = { shellStack.openOrReturn(ShellRoute.Plan(it)) },
                                                partOfSlot = { recordId ->
                                                    allRecords.firstOrNull { it.id.value == recordId }?.let { record ->
                                                        features.plans.PartOfPlan(
                                                            record = record,
                                                            onOpenPlan = {
                                                                shellStack.openOrReturn(
                                                                    ShellRoute.Plan(it),
                                                                )
                                                            },
                                                        )
                                                    }
                                                },
                                                onOpenSplit = { splitId ->
                                                    sharedCostInitialViewingId = splitId
                                                    sharedCostDeepLinkOrigin = HomeNavTab.Journal
                                                    shellStack.open(ShellRoute.SharedCosts)
                                                },
                                                onOpenDebt = { debtId ->
                                                    debtInitialSelectedRecordId = debtId
                                                    debtDeepLinkOrigin = HomeNavTab.Journal
                                                    shellStack.open(ShellRoute.Debt)
                                                },
                                                repeatControl = journalRepeatBridge,
                                                onAddForDay = { year, month, dayOfMonth ->
                                                    val now = Calendar.getInstance()
                                                    val dayStart =
                                                        (now.clone() as Calendar)
                                                            .apply {
                                                                set(year, month - 1, dayOfMonth, 0, 0, 0)
                                                                set(Calendar.MILLISECOND, 0)
                                                            }.timeInMillis
                                                    quickLogRecordedAtMillis =
                                                        HomeWeekNavigation.dateAtCurrentTime(dayStart, now)
                                                    shellStack.open(ShellRoute.QuickLog)
                                                },
                                            )
                                        HomeNavTab.More ->
                                            MoreFlow(
                                                features = features,
                                                selectedTab = tab,
                                                onTabSelected = onTabSelected,
                                                onAddClick = { shellStack.open(ShellRoute.QuickLog) },
                                                onDebtClick = { shellStack.open(ShellRoute.Debt) },
                                                onSharedClick = { shellStack.open(ShellRoute.SharedCosts) },
                                                onPeopleClick = {
                                                    peopleInitialKey = null
                                                    shellStack.open(ShellRoute.People)
                                                },
                                                onPinClick = { shellStack.open(ShellRoute.PinSetup) },
                                                pinConfigured = pinConfigured,
                                                initialDisplayName = userName.ifBlank { null },
                                                onCurrencyChanged = { homeCurrencyCode = it.code },
                                                onBudgetChanged = { monthlyBudget = it },
                                                onDefaultCategoryChanged = { defaultCategoryId = it },
                                                onThemeModeChanged = onThemeModeChanged,
                                                onLanguageChanged = onLanguageChanged,
                                                onLockNowClick = { unlocked = false },
                                                onStayUnlockedInBackgroundChanged = { stayUnlockedInBackground = it },
                                                aiModelStatus = aiModelStatus,
                                            )
                                        else ->
                                            HomeShell(
                                                state =
                                                    homeState.copy(
                                                        budgetInviteDismissed = budgetInviteDismissed,
                                                        dueItems = homeDueItems,
                                                        budgetAlert = homeBudgetAlert,
                                                        people = homePeople,
                                                        peopleNudge = homePeopleNudge,
                                                    ),
                                                captureActions = homeCaptureActions,
                                                swipeGroup = homeSwipeGroup,
                                                capture = homeCaptureRow,
                                                selectedTab = tab,
                                                onTabSelected = onTabSelected,
                                                onAddClick = { shellStack.open(ShellRoute.QuickLog) },
                                                onReportsClick = { shellStack.open(ShellRoute.Reports) },
                                                onDebtClick = { shellStack.open(ShellRoute.Debt) },
                                                onSplitClick = {
                                                    sharedCostStartAtNewSplit = true
                                                    shellStack.open(ShellRoute.SharedCosts)
                                                },
                                                onEventsClick = { onTabSelected(HomeNavTab.Budget) },
                                                onLogFirstExpense = { shellStack.open(ShellRoute.QuickLog) },
                                                onSetBudget = { shellStack.open(ShellRoute.HomeBudget) },
                                                onDismissBudgetInvite = {
                                                    budgetInviteDismissed = true
                                                    HomePrefs.saveBudgetInviteDismissed(context, true)
                                                },
                                                onCustomizeQuickAccess = { showQuickAccessPicker = true },
                                                onNotificationsClick = { shellStack.open(ShellRoute.Notifications) },
                                                visibleTiles = quickAccessVisible,
                                                weekControl = homeWeekControl,
                                                onRowClick = { row ->
                                                    when (row.rowKind) {
                                                        ProRowKind.SPLIT ->
                                                            row.linkedId?.let {
                                                                sharedCostInitialViewingId = it
                                                                sharedCostDeepLinkOrigin = HomeNavTab.Home
                                                                shellStack.open(ShellRoute.SharedCosts)
                                                            }
                                                        ProRowKind.DEBT_LENT, ProRowKind.DEBT_OWED ->
                                                            row.linkedId?.let {
                                                                debtInitialSelectedRecordId = it
                                                                debtDeepLinkOrigin = HomeNavTab.Home
                                                                shellStack.open(ShellRoute.Debt)
                                                            }
                                                        ProRowKind.EXPENSE, ProRowKind.INCOME -> {
                                                            homeSelectedRecordId = row.id
                                                            allRecords
                                                                .firstOrNull { it.id.value == row.id }
                                                                ?.let(journalTabState::showEntry)
                                                            selectedTab = HomeNavTab.Journal
                                                        }
                                                    }
                                                },
                                                onActiveEventClick = { shellStack.open(ShellRoute.Plan(it)) },
                                            )
                                    }
                                }
                            }
                        }
                        ShellRoute.QuickLog ->
                            features.logging.QuickLogFlow(
                                onDismiss = {
                                    shellStack.close(ShellRoute.QuickLog)
                                    quickLogLinkedEventId = null
                                    quickLogCurrencyCode = null
                                    quickLogRecordedAtMillis = null
                                    quickLogPrefill = null
                                    pendingItemRecord = null
                                    homeCapture.finishDueLog(saved = false)
                                },
                                onSaved = onExpenseSaved,
                                currencyCode = quickLogCurrencyCode ?: homeCurrencyCode,
                                homeCurrencyCode = homeCurrencyCode,
                                defaultCategoryId = defaultCategoryId,
                                initialLinkedEventId = quickLogLinkedEventId,
                                initialRecordedAtEpochMillis = quickLogRecordedAtMillis,
                                initialPrefillState = quickLogPrefill,
                                homeCurrencySymbol = homeSymbol,
                                defaultCategories = defaultCategoryChips,
                                customCategories = customCategoryChips,
                                categoryTypes = categoryTypeById,
                                onAddCategory = { shellStack.open(ShellRoute.Categories) },
                            )
                        is ShellRoute.EditRecord ->
                            features.logging.EditExpenseFlow(
                                recordId = route.recordId,
                                amountAndNoteLocked = route.recordId in itemLinkedRecordIds,
                                onDismiss = { shellStack.close(route) },
                                onSaved = { shellStack.close(route) },
                                homeCurrencySymbol = homeSymbol,
                                defaultCategories = defaultCategoryChips,
                                customCategories = customCategoryChips,
                                categoryTypes = categoryTypeById,
                                onAddCategory = { shellStack.open(ShellRoute.Categories) },
                            )
                        ShellRoute.Categories ->
                            features.categories.CategoryListFlow(onBack = { shellStack.close(ShellRoute.Categories) })
                        ShellRoute.SharedCosts ->
                            features.sharedCost.SharedCostsOverlay(
                                onDismiss = {
                                    shellStack.close(ShellRoute.SharedCosts)
                                    sharedCostInitialViewingId = null
                                    sharedCostDeepLinkOrigin = null
                                    sharedCostStartAtNewSplit = false
                                    sharedCostSplitPrefill = null
                                },
                                homeCurrencySymbol = homeSymbol,
                                homeCurrencyCode = homeCurrencyCode,
                                initialViewingId = sharedCostInitialViewingId,
                                deepLinkBackLabel =
                                    when (sharedCostDeepLinkOrigin) {
                                        HomeNavTab.Journal ->
                                            stringResource(SharedCostR.string.shared_back_journal)
                                        HomeNavTab.Home ->
                                            stringResource(SharedCostR.string.shared_back_home)
                                        else -> null
                                    },
                                onDeepLinkBack =
                                    sharedCostDeepLinkOrigin?.let {
                                        {
                                            shellStack.close(ShellRoute.SharedCosts)
                                            sharedCostInitialViewingId = null
                                            sharedCostDeepLinkOrigin = null
                                        }
                                    },
                                startAtNewSplit = sharedCostStartAtNewSplit,
                                preloadedSharedCosts = sharedCosts,
                                newSplitPrefill = sharedCostSplitPrefill,
                                eventOptions = splitEventOptions,
                            )
                        ShellRoute.Debt ->
                            features.debt.DebtOverlay(
                                onDismiss = {
                                    shellStack.close(ShellRoute.Debt)
                                    debtInitialSelectedRecordId = null
                                    debtDeepLinkOrigin = null
                                },
                                homeCurrencySymbol = homeSymbol,
                                initialSelectedRecordId = debtInitialSelectedRecordId,
                                deepLinkBackLabel =
                                    when (debtDeepLinkOrigin) {
                                        HomeNavTab.Journal ->
                                            stringResource(com.arduia.expense.feature.debt.R.string.debt_back_journal)
                                        HomeNavTab.Home ->
                                            stringResource(com.arduia.expense.feature.debt.R.string.debt_back_home)
                                        else -> null
                                    },
                                onDeepLinkBack =
                                    debtDeepLinkOrigin?.let {
                                        {
                                            shellStack.close(ShellRoute.Debt)
                                            debtInitialSelectedRecordId = null
                                            debtDeepLinkOrigin = null
                                        }
                                    },
                            )
                        ShellRoute.People ->
                            features.people.PeopleOverlay(
                                onDismiss = {
                                    shellStack.close(ShellRoute.People)
                                    peopleInitialKey = null
                                },
                                onSplitBill = {
                                    shellStack.close(ShellRoute.People)
                                    peopleInitialKey = null
                                    sharedCostStartAtNewSplit = true
                                    shellStack.open(ShellRoute.SharedCosts)
                                },
                                onRecordLoan = {
                                    shellStack.close(ShellRoute.People)
                                    peopleInitialKey = null
                                    shellStack.open(ShellRoute.Debt)
                                },
                                homeCurrencySymbol = homeSymbol,
                                homeCurrencyCode = homeCurrencyCode,
                                initialPersonKey = peopleInitialKey,
                                startWithShare = peopleStartShare,
                                eventNames = eventNames,
                                plansOf = friendPlanRows,
                                onOpenPlan = { shellStack.openOrReturn(ShellRoute.Plan(it)) },
                            )
                        ShellRoute.PinSetup ->
                            features.auth.PinSetupFlow(
                                onDismiss = {
                                    shellStack.close(ShellRoute.PinSetup)
                                    unlocked = true
                                },
                                onSaved = { actionToastMessage = pinSetupSuccessMessage },
                                modifier = Modifier,
                            )
                        ShellRoute.Reports ->
                            features.reports.ReportsFlow(
                                onBack = { shellStack.close(ShellRoute.Reports) },
                                empty = records.isEmpty(),
                                onLogFirstExpense = {
                                    shellStack.close(ShellRoute.Reports)
                                    shellStack.open(ShellRoute.QuickLog)
                                },
                                homeCurrencySymbol = homeSymbol,
                                onOpenDay = { year, month, dayOfMonth ->
                                    journalTabState.showDay(year, month, dayOfMonth)
                                    journalDayFromHome = true
                                    homeSelectedRecordId = null
                                    shellStack.close(ShellRoute.Reports)
                                    selectedTab = HomeNavTab.Journal
                                },
                            )
                        ShellRoute.HomeBudget ->
                            MoreBudgetScreen(
                                currentAmount = monthlyBudget?.let { AmountInput.formatMoney(it.amount.valueInCents) },
                                homeCurrency = CurrencyCode(homeCurrencyCode),
                                onSave = { money ->
                                    coroutineScope.launch {
                                        budgetRepository.setMonthlyBudget(money)
                                        monthlyBudget = money
                                        if (money != null) shellStack.close(ShellRoute.HomeBudget)
                                    }
                                },
                                onBack = { shellStack.close(ShellRoute.HomeBudget) },
                            )
                        ShellRoute.Notifications ->
                            NotificationsScreen(
                                items = emptyList(),
                                onBack = { shellStack.close(ShellRoute.Notifications) },
                            )
                        ShellRoute.OnDeviceAi ->
                            OnDeviceAiRoute(onBack = { shellStack.close(ShellRoute.OnDeviceAi) })
                        is ShellRoute.Plan -> plansScreen(route.planId)
                        is ShellRoute.Record -> {
                            val record = allRecords.firstOrNull { it.id.value == route.recordId }
                            val view = recordRouteView(record != null, recordsLoading)
                            // Deleted while open (here or elsewhere): back to what was below.
                            LaunchedEffect(view) {
                                if (view == RecordRouteView.Gone) shellStack.close(route)
                            }
                            if (view == RecordRouteView.Loading) {
                                features.history.RecordLoading(
                                    onBack = { shellStack.close(route) },
                                    modifier = Modifier,
                                )
                            }
                            if (record != null) {
                                features.history.RecordDetail(
                                    record = record,
                                    categories = categories,
                                    events = events,
                                    onBack = { shellStack.close(route) },
                                    onEdit = { shellStack.open(ShellRoute.EditRecord(route.recordId)) },
                                    homeCurrencySymbol = homeSymbol,
                                    repeatControl = journalRepeatBridge,
                                    partOfSlot =
                                        (record.link as? RecordLink.ToPlan)?.let {
                                            {
                                                features.plans.PartOfPlan(
                                                    record = record,
                                                    onOpenPlan = { shellStack.openOrReturn(ShellRoute.Plan(it)) },
                                                )
                                            }
                                        },
                                )
                            }
                        }
                        is ShellRoute.Person ->
                            features.people.PeopleOverlay(
                                onDismiss = { shellStack.close(route) },
                                onSplitBill = { shellStack.open(ShellRoute.SharedCosts) },
                                onRecordLoan = { shellStack.open(ShellRoute.Debt) },
                                homeCurrencySymbol = homeSymbol,
                                homeCurrencyCode = homeCurrencyCode,
                                initialPersonKey = route.personKey,
                                eventNames = eventNames,
                                plansOf = friendPlanRows,
                                onOpenPlan = { shellStack.openOrReturn(ShellRoute.Plan(it)) },
                            )
                    }
                }
            }
        }

        ProBottomSheetHost(
            visible = showQuickAccessPicker,
            title = stringResource(R.string.quick_access_customize_title),
            onClose = { showQuickAccessPicker = false },
        ) {
            QuickAccessPickerSheetContent(
                order = quickAccessVisible,
                onToggle = { tile ->
                    val updated = QuickAccessOrder.toggle(quickAccessVisible, tile)
                    quickAccessVisible = updated
                    QuickAccessPrefs.save(context, updated)
                },
                onReorder = { from, to ->
                    quickAccessVisible = QuickAccessOrder.move(quickAccessVisible, from, to)
                },
                onReorderFinished = { committed ->
                    if (committed) {
                        QuickAccessPrefs.save(context, quickAccessVisible)
                    } else {
                        quickAccessVisible = QuickAccessPrefs.load(context)
                    }
                },
            )
        }

        ProToastHost(
            message = actionToastMessage,
            onDismiss = { actionToastMessage = null },
            bottomBarInset = ProExpenseTheme.dimensions.navBarHeight,
        )

        // R24: the delete dialog and the Undo toasts, shared by Home and Journal, exist only inside the unlocked shell.
        if (gate.allowsHomeOverlays()) {
            val skipped = homeLastSkip
            ProToastHost(
                message =
                    skipped?.let {
                        stringResource(
                            R.string.home_due_skipped,
                            it.title,
                            dueDayLabel(it.skippedEpochDay),
                        )
                    },
                onDismiss = { homeCapture.clearLastSkip() },
                bottomBarInset = ProExpenseTheme.dimensions.navBarHeight,
                action = ProToastAction(stringResource(R.string.home_undo)) { homeCapture.undoLastSkip() },
                bar = true,
            )
            HomeDeletedToast(
                deleted = homeLastDelete,
                onUndo = { homeCapture.undoLastDelete() },
                onDismiss = { homeCapture.clearLastDelete(it) },
            )
            HomeDeleteRecordDialog(
                target = homeDeleteTarget,
                onConfirm = { homeCapture.confirmDelete(it) },
                onDismiss = { homeCapture.dismissDelete() },
            )
            CaptureHost(
                mode = captureMode,
                deps =
                    CaptureDeps(
                        manager = koinInject(),
                        homeCurrencyCode = homeCurrencyCode,
                        defaultCategoryId = defaultCategoryId,
                        categoryLabel = { resolveCategoryLabel(it, categoryNames) },
                        save = { input -> logExpense(input.copy(homeCurrencyCode = homeCurrencyCode)) },
                    ),
                callbacks =
                    CaptureCallbacks(
                        onClose = { captureMode = null },
                        onSaved = {
                            captureMode = null
                            actionToastMessage = expenseSavedMessage
                        },
                        onEdit = { entry ->
                            captureMode = null
                            quickLogPrefill = entry
                            shellStack.open(ShellRoute.QuickLog)
                        },
                        onSplit = { prefill ->
                            captureMode = null
                            sharedCostSplitPrefill =
                                SplitPrefill(
                                    rawTotal = CaptureSession.rawAmount(prefill.totalCents),
                                    peopleCount = prefill.people,
                                    note = prefill.title,
                                )
                            shellStack.open(ShellRoute.SharedCosts)
                        },
                        onModelMissing = {
                            captureMode = null
                            shellStack.open(ShellRoute.OnDeviceAi)
                        },
                    ),
            )
        }
    }
}

/**
 * US-MORE-2: "spend vs. budget" always recalculates from the current calendar month, so the
 * reset on the 1st is a byproduct of the month filter rather than a separate reset mechanism —
 * a new month naturally has zero matching records. [now] defaults to real wall-clock time in
 * production; tests pass a fixed [Calendar] to control which "current month" is in effect.
 */
internal fun computeBudgetSummary(
    records: List<FinanceRecord>,
    monthlyBudget: Money?,
    homeSymbol: String,
    now: Calendar = Calendar.getInstance(),
): HomeBudgetSummaryState? {
    val budget = monthlyBudget ?: return null
    val monthStart =
        (now.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    val monthEnd = (monthStart.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
    val totalCents =
        records
            .filter {
                it.recordedAtEpochMillis >= monthStart.timeInMillis &&
                    it.recordedAtEpochMillis < monthEnd.timeInMillis &&
                    it.type == RecordType.EXPENSE
            }.sumOf { it.homeCurrencyMoney.amount.valueInCents }
    val budgetCents = budget.amount.valueInCents
    return HomeBudgetSummaryState(
        spentLabel = AmountInput.formatMoney(totalCents, homeSymbol),
        budgetLabel = "of " + AmountInput.formatMoney(budgetCents, homeSymbol),
        progress = if (budgetCents > 0) totalCents.toFloat() / budgetCents else 0f,
        statusLabel = if (totalCents > budgetCents) "Over budget" else "On track",
        isOverBudget = totalCents > budgetCents,
    )
}

private const val SPARKLINE_DAYS = 7

private fun buildSparklinePoints(records: List<FinanceRecord>): List<Float> {
    val today = Calendar.getInstance()
    return (SPARKLINE_DAYS - 1 downTo 0).map { offset ->
        val day = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
        val key = PlatformDateFormatter.dayKey(day.timeInMillis)
        records
            .filter { PlatformDateFormatter.dayKey(it.recordedAtEpochMillis) == key && it.type == RecordType.EXPENSE }
            // homeCurrencyMoney, not the record's own currency (US-CUR-4) — otherwise a foreign
            // currency amount is added into the sparkline as if it were home-currency cents.
            .sumOf { it.homeCurrencyMoney.amount.valueInCents }
            .toFloat()
    }
}

/** Shared timestamp so [FinanceRecord] and toggle-off [Debt] rows can be merged and truncated together. */
private data class HomeMergedEntry(
    val recordedAtEpochMillis: Long,
    val item: HomeTransactionItem,
)

private fun FinanceRecord.toHomeTransactionItem(
    eventNames: Map<String, String>,
    debtNames: Map<String, String>,
    sharedCostNames: Map<String, String>,
    categoryNames: Map<String, String>,
): HomeTransactionItem {
    val rowKind =
        when (kind()) {
            RecordKind.EXPENSE -> ProRowKind.EXPENSE
            RecordKind.INCOME -> ProRowKind.INCOME
            RecordKind.SPLIT -> ProRowKind.SPLIT
            RecordKind.DEBT_LENT -> ProRowKind.DEBT_LENT
            RecordKind.DEBT_OWED -> ProRowKind.DEBT_OWED
        }
    // The row's own badge/note already convey "this is a split/debt" — an "@ tag" chip repeating
    // the same title underneath would be redundant.
    val suppressTag = rowKind == ProRowKind.SPLIT || rowKind == ProRowKind.DEBT_LENT || rowKind == ProRowKind.DEBT_OWED
    val linkedId = linkedRowId()
    val timeLabel = PlatformDateFormatter.timeLabel(recordedAtEpochMillis)
    val (rowNote, rowMeta) =
        when (rowKind) {
            ProRowKind.SPLIT ->
                splitRowTitle(linkedId?.let { sharedCostNames[it] }) to "$SPLIT_ROW_SUBTITLE_TYPE · $timeLabel"
            ProRowKind.DEBT_LENT, ProRowKind.DEBT_OWED -> {
                val isLent = rowKind == ProRowKind.DEBT_LENT
                val personName = linkedId?.let { debtNames[it] }.orEmpty()
                debtRowTitle(personName, isLent) to "${debtRowSubtitleType(isLent)} · $timeLabel"
            }
            ProRowKind.EXPENSE, ProRowKind.INCOME -> noteAndCategoryMeta(categoryNames, timeLabel)
        }
    return HomeTransactionItem(
        id = id.value,
        categoryId = categoryId.value,
        note = rowNote,
        meta = rowMeta,
        amount = AmountInput.formatMoney(money.amount.valueInCents, currencySymbol(money.currency.code)),
        isIncome = type == RecordType.INCOME,
        tag = if (suppressTag) null else link.tagLabel(eventNames, debtNames, sharedCostNames),
        rowKind = rowKind,
        linkedId = linkedId,
    )
}

// With a note the title is the note, so the category moves into the meta line.
private fun FinanceRecord.noteAndCategoryMeta(
    categoryNames: Map<String, String>,
    timeLabel: String,
): Pair<String, String> {
    val category = resolveCategoryLabel(categoryId.value, categoryNames)
    val trimmed = note?.trim().orEmpty()
    return if (trimmed.isEmpty()) category to timeLabel else trimmed to "$category · $timeLabel"
}

private fun Debt.toDebtHomeTransactionItem(): HomeTransactionItem {
    val isLent = direction == DebtDirection.OWED_TO_ME
    val rowKind = if (isLent) ProRowKind.DEBT_LENT else ProRowKind.DEBT_OWED
    return HomeTransactionItem(
        id = id.value,
        categoryId = "",
        note = debtRowTitle(personName, isLent),
        meta = "${debtRowSubtitleType(isLent)} · ${PlatformDateFormatter.timeLabel(recordedAtEpochMillis)}",
        amount = AmountInput.formatMoney(money.amount.valueInCents, currencySymbol(money.currency.code)),
        rowKind = rowKind,
        linkedId = id.value,
    )
}

/** Bundles the tag-label lookup maps so they cost one parameter, not four, in call sites below. */
private data class HomeLinkNames(
    val eventNames: Map<String, String>,
    val debtNames: Map<String, String>,
    val sharedCostNames: Map<String, String>,
    val categoryNames: Map<String, String>,
)

/**
 * Merges real records with toggle-off debts (visible everywhere, never counted toward totals —
 * see [Debt.recordAsTransaction]) before truncating to [limit], so a recent debt doesn't get
 * evicted by real expenses/income that are actually older than it, then groups by day. Day totals
 * are computed from the [records] subset only.
 */
private fun buildHomeDayGroups(
    records: List<FinanceRecord>,
    visibleDebts: List<Debt>,
    linkNames: HomeLinkNames,
    homeCurrencySymbol: String,
    limit: Int,
): List<HomeDayGroup> {
    val recordEntries =
        records
            .filter { it.kind().isVisibleInHomeRecents() }
            .map { record ->
                val item =
                    record.toHomeTransactionItem(
                        linkNames.eventNames,
                        linkNames.debtNames,
                        linkNames.sharedCostNames,
                        linkNames.categoryNames,
                    )
                HomeMergedEntry(record.recordedAtEpochMillis, item)
            }
    // Unlike the recordEntries filter above, toggle-off debts are never a real FinanceRecord — a
    // debt-kind entry there always means toggle-on (counted), so it keeps its own gate here.
    val debtEntries =
        if (SHOW_SPLIT_AND_DEBT_ROWS) {
            visibleDebts.map { debt -> HomeMergedEntry(debt.recordedAtEpochMillis, debt.toDebtHomeTransactionItem()) }
        } else {
            emptyList()
        }
    val recent = (recordEntries + debtEntries).sortedByDescending { it.recordedAtEpochMillis }.take(limit)

    return recent
        .groupBy { PlatformDateFormatter.dayKey(it.recordedAtEpochMillis) }
        .toSortedMap(compareByDescending { it })
        .map { (key, dayEntries) ->
            val dayTotalCents =
                records
                    .filter {
                        PlatformDateFormatter.dayKey(it.recordedAtEpochMillis) == key && it.type == RecordType.EXPENSE
                    }.sumOf { it.homeCurrencyMoney.amount.valueInCents }
            HomeDayGroup(
                dayTitle = PlatformDateFormatter.dayLabel(dayEntries.first().recordedAtEpochMillis),
                dayTotal = AmountInput.formatMoney(dayTotalCents, homeCurrencySymbol),
                transactions = dayEntries.map { it.item },
            )
        }
}

private fun buildDateLabel(): String {
    val calendar = Calendar.getInstance()
    return SimpleDateFormat("EEE · MMM d", Locale.US).format(calendar.time).uppercase()
}

private fun buildMonthLabel(): String {
    val calendar = Calendar.getInstance()
    return SimpleDateFormat("MMM", Locale.US).format(calendar.time).uppercase()
}

private const val HOME_PEOPLE_CARD_ROWS = 3

/** What sharing an event's balances sends: its title, then one line per person who owes or is owed (REQ-PRD-1 R20). */
internal fun eventShareText(
    heading: String,
    lines: List<String>,
): String = heading + "\n" + lines.joinToString("\n")

private fun eventDatesLabel(
    startIso: String?,
    endIso: String?,
): String {
    if (startIso == null || endIso == null) return ""
    val zone = kotlinx.datetime.TimeZone.currentSystemDefault()
    val start =
        kotlinx.datetime.LocalDate
            .parse(startIso)
            .atStartOfDayIn(zone)
            .toEpochMilliseconds()
    val end =
        kotlinx.datetime.LocalDate
            .parse(endIso)
            .atStartOfDayIn(zone)
            .toEpochMilliseconds()
    val format = SimpleDateFormat("MMM d", Locale.getDefault())
    val from = format.format(start)
    val to = format.format(end)
    return if (from == to) from else "$from – $to"
}

private fun endOfLocalDay(nowMillis: Long): Long =
    Calendar
        .getInstance()
        .apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis

/** REQ-PRD-2 R3: the banner words for the oldest late loan; "due today" or "overdue" when it has a due date. */
private fun LoanNudgeResult.toHomeNudge(context: android.content.Context): HomeLoanNudge {
    val loan = first
    val amount = AmountInput.formatMoney(loan.amount.amount.valueInCents, currencySymbol(loan.currency.code))
    val now = System.currentTimeMillis()
    val dueAt = loan.dueAtEpochMillis
    val message =
        when {
            dueAt == null -> {
                val days = ((now - loan.atEpochMillis) / LoanNudge.DAY_MILLIS).toInt()
                context.resources.getQuantityString(
                    R.plurals.home_people_nudge_days,
                    days,
                    loan.personName,
                    amount,
                    days,
                )
            }
            dueAt >= now - LoanNudge.DAY_MILLIS && dueAt < endOfLocalDay(now) && sameDay(dueAt, now) ->
                context.getString(R.string.home_people_nudge_due_today, loan.personName, amount)
            else -> context.getString(R.string.home_people_nudge_overdue, loan.personName, amount)
        }
    return HomeLoanNudge(
        key = loan.personKey,
        currencyCode = loan.currency.code,
        message = message,
        remindLabel = context.getString(R.string.home_people_nudge_remind),
        remindDescription = context.getString(R.string.home_people_nudge_remind_description, loan.personName, amount),
        moreLine =
            others.takeIf { it > 0 }?.let {
                context.resources.getQuantityString(R.plurals.home_people_nudge_more, it, it)
            },
    )
}

private fun sameDay(
    a: Long,
    b: Long,
): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = a }
    val cb = Calendar.getInstance().apply { timeInMillis = b }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
        ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}

/** REQ-PRD-1 R13: a person as Home's People card shows them. */
private fun PeopleRow.toHomePersonItem(context: android.content.Context): HomePersonItem {
    val amount = AmountInput.formatMoney(balance.net.amount.valueInCents, currencySymbol(balance.currency.code))
    return HomePersonItem(
        key = balance.personKey,
        currencyCode = balance.currency.code,
        name = balance.displayName,
        amountText =
            context.getString(
                if (balance.isOwedToYou) {
                    com.arduia.expense.feature.debt.R.string.people_owes_you
                } else {
                    com.arduia.expense.feature.debt.R.string.people_you_owe_amount
                },
                amount,
            ),
        owedToYou = balance.isOwedToYou,
        friendId = friend?.id,
        avatarIndex = (friend?.picture as? FriendPicture.Avatar)?.index,
        hasPhoto = friend?.hasPhoto == true,
        photoVersion = friend?.updatedAtEpochMillis ?: 0L,
    )
}
