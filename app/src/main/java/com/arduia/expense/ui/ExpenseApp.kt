package com.arduia.expense.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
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
import com.arduia.expense.data.DefaultCategoryRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.data.LoanRepository
import com.arduia.expense.data.LocaleRepository
import com.arduia.expense.data.PlanRepository
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SharedCostRepository
import com.arduia.expense.data.SignOutState
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.data.ThemeRepository
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.EventId
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.domain.Loan
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.PlanStatus
import com.arduia.expense.domain.PlanType
import com.arduia.expense.domain.RecordKind
import com.arduia.expense.domain.RecordLink
import com.arduia.expense.domain.RecordType
import com.arduia.expense.domain.kind
import com.arduia.expense.domain.linkedRowId
import com.arduia.expense.domain.personalSpending
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.feature.auth.shouldRelockOnBackground
import com.arduia.expense.feature.currency.CurrencyRepository
import com.arduia.expense.feature.history.entry.JournalEntryActions
import com.arduia.expense.feature.importexport.ui.DataFlowHost
import com.arduia.expense.feature.loan.ObservePeopleUseCase
import com.arduia.expense.feature.loan.ui.people.PersonPlanUi
import com.arduia.expense.feature.logging.LoggedExpenseHandoff
import com.arduia.expense.feature.logging.dueDateTimeMillisInSystemZone
import com.arduia.expense.feature.logging.entry.planEntryState
import com.arduia.expense.feature.logging.entry.toCopyEntryState
import com.arduia.expense.feature.logging.entry.toDueEntryState
import com.arduia.expense.feature.logging.ui.ExpenseDraftPrefs
import com.arduia.expense.feature.logging.ui.preview.ExpenseEntryState
import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.feature.onboarding.CompleteOnboardingUseCase
import com.arduia.expense.feature.onboarding.GetOnboardingStatusUseCase
import com.arduia.expense.feature.onboarding.ui.rememberGoogleProfileUi
import com.arduia.expense.feature.plan.ui.events.ItemCategories
import com.arduia.expense.feature.plan.ui.preview.EventBalanceUi
import com.arduia.expense.feature.reports.entry.ReportsLinks
import com.arduia.expense.feature.sharedcost.ui.preview.EventOptionUi
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.asksForPin
import com.arduia.expense.feature.sync.ui.cloudTapFailedToast
import com.arduia.expense.ui.account.SignInQuestionHost
import com.arduia.expense.ui.account.SigningOutPage
import com.arduia.expense.ui.account.rememberAccountPages
import com.arduia.expense.ui.account.rememberAccountUi
import com.arduia.expense.ui.account.rememberSignInQuestionHolder
import com.arduia.expense.ui.account.rememberSignOutHolder
import com.arduia.expense.ui.connect.AlmostPage
import com.arduia.expense.ui.connect.ConnectNavigation
import com.arduia.expense.ui.connect.ConnectPage
import com.arduia.expense.ui.connect.ConnectSheets
import com.arduia.expense.ui.connect.YourCodePage
import com.arduia.expense.ui.connect.leaveConnect
import com.arduia.expense.ui.connect.openContactFile
import com.arduia.expense.ui.connect.peopleConnect
import com.arduia.expense.ui.connect.rememberConnectSession
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.LocalCalendarStart
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.design.rememberProSwipeGroupState
import com.arduia.expense.ui.design.resolveCategoryLabel
import com.arduia.expense.ui.home.CustomizeHomeScreen
import com.arduia.expense.ui.home.DrivePinCardReturns
import com.arduia.expense.ui.home.FirstExpenseDialog
import com.arduia.expense.ui.home.HomeActions
import com.arduia.expense.ui.home.HomeBudget
import com.arduia.expense.ui.home.HomeCardActions
import com.arduia.expense.ui.home.HomeDeleteRecordDialog
import com.arduia.expense.ui.home.HomeDeletedToast
import com.arduia.expense.ui.home.HomeInputs
import com.arduia.expense.ui.home.HomeModelBuilder
import com.arduia.expense.ui.home.HomePageActions
import com.arduia.expense.ui.home.HomeRowActions
import com.arduia.expense.ui.home.HomeShell
import com.arduia.expense.ui.home.HomeSkippedToast
import com.arduia.expense.ui.home.HomeView
import com.arduia.expense.ui.home.HomeWeekActions
import com.arduia.expense.ui.home.HomeWeekControl
import com.arduia.expense.ui.home.InvitePlace
import com.arduia.expense.ui.home.NotebookCount
import com.arduia.expense.ui.home.QuickAccessScreen
import com.arduia.expense.ui.home.ReadState
import com.arduia.expense.ui.home.TouchWatch
import com.arduia.expense.ui.home.WeekMenuClosesOnLock
import com.arduia.expense.ui.home.enteringDrivePin
import com.arduia.expense.ui.home.homeCalendar
import com.arduia.expense.ui.home.isRetrying
import com.arduia.expense.ui.home.isShown
import com.arduia.expense.ui.home.lateLoanIds
import com.arduia.expense.ui.home.rememberFirstExpenseInvite
import com.arduia.expense.ui.home.rememberFirstSave
import com.arduia.expense.ui.home.rememberHomeCaptureController
import com.arduia.expense.ui.home.rememberHomeHost
import com.arduia.expense.ui.home.rememberHomeNow
import com.arduia.expense.ui.home.rememberJournalRepeatBridge
import com.arduia.expense.ui.home.rememberRead
import com.arduia.expense.ui.home.savedToast
import com.arduia.expense.ui.home.toToast
import com.arduia.expense.ui.home.watchTouches
import com.arduia.expense.ui.more.AccountInMore
import com.arduia.expense.ui.more.BudgetMonth
import com.arduia.expense.ui.more.BudgetOnScreen
import com.arduia.expense.ui.more.CalendarStartSheets
import com.arduia.expense.ui.more.CloudSyncPage
import com.arduia.expense.ui.more.DataFlowsInMore
import com.arduia.expense.ui.more.MoreBudgetScreen
import com.arduia.expense.ui.more.MoreFlow
import com.arduia.expense.ui.more.TaxCategories
import com.arduia.expense.ui.more.copyMissedToast
import com.arduia.expense.ui.more.rememberCalendarStartEditor
import com.arduia.expense.ui.more.rememberProfileEditor
import com.arduia.expense.ui.more.rememberToday
import com.arduia.expense.ui.more.toSetupDraft
import com.arduia.expense.ui.notifications.NotificationRouteHost
import com.arduia.expense.ui.notifications.NotificationsScreen
import com.arduia.expense.ui.notifications.applyNotificationRoute
import com.arduia.expense.ui.onboarding.saveIntroLanguage
import com.arduia.expense.ui.onboarding.saveIntroTheme
import com.arduia.expense.ui.people.SplitNewFriendForm
import com.arduia.expense.ui.people.rememberFriendPages
import com.arduia.expense.ui.preview.HomeTransactionItem
import com.arduia.expense.ui.preview.HomeUiState
import com.arduia.expense.ui.reports.ReportHandoverToast
import com.arduia.expense.ui.reports.rememberMonthReadySwitch
import com.arduia.expense.ui.reports.rememberReportHandover
import com.arduia.expense.ui.shell.RecordRouteView
import com.arduia.expense.ui.shell.ShellGate
import com.arduia.expense.ui.shell.ShellNavDisplay
import com.arduia.expense.ui.shell.ShellRoute
import com.arduia.expense.ui.shell.allowsHomeOverlays
import com.arduia.expense.ui.shell.recordRouteView
import com.arduia.expense.ui.shell.rememberRouteArrived
import com.arduia.expense.ui.shell.rememberShellBackStack
import com.arduia.expense.ui.shell.shellGate
import com.arduia.expense.ui.splash.LaunchSplash
import com.arduia.expense.ui.splash.LaunchStep
import com.arduia.expense.ui.splash.SplashOverlay
import com.arduia.expense.ui.splash.SplashScreen
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.tabTransition
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.atStartOfDayIn
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import com.arduia.expense.feature.sharedcost.R as SharedCostR

private const val DEFAULT_HOME_CURRENCY = "USD"
private const val SPLIT_STATE = "split"

@Composable
fun ExpenseApp(
    features: FeatureUiRegistry = FeatureUiRegistry(),
    modifier: Modifier = Modifier,
    getOnboardingStatus: GetOnboardingStatusUseCase = koinInject(),
    completeOnboarding: CompleteOnboardingUseCase = koinInject(),
    financeRecordRepository: FinanceRecordRepository = koinInject(),
    categoryRepository: CategoryRepository = koinInject(),
    planRepository: PlanRepository = koinInject(),
    loanRepository: LoanRepository = koinInject(),
    sharedCostRepository: SharedCostRepository = koinInject(),
    observePeople: ObservePeopleUseCase = koinInject(),
    pinAuthRepository: PinAuthRepository = koinInject(),
    themeRepository: ThemeRepository = koinInject(),
    localeRepository: LocaleRepository = koinInject(),
    currencyRepository: CurrencyRepository = koinInject(),
    budgetRepository: BudgetRepository = koinInject(),
    repeatRules: RepeatRuleRepository = koinInject(),
    defaultCategoryRepository: DefaultCategoryRepository = koinInject(),
    googleProfile: GoogleProfile = koinInject(),
    onThemeModeChanged: (com.arduia.expense.data.ThemeMode) -> Unit = {},
    onLanguageChanged: () -> Unit = {},
    pendingDestination: NotificationDestination? = null,
    onDestinationHandled: () -> Unit = {},
    /** A friend's file another app opened; it waits for the PIN (REQ-PRD-5 R31). */
    pendingContact: Uri? = null,
    onContactTaken: () -> Unit = {},
    /** Everything was removed: the app begins again, with nothing of before in memory. */
    onStartedOver: () -> Unit = {},
    launch: LaunchSplash = remember { LaunchSplash.launched(isWarm = false) },
) {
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
    // Set when a Split/Loan-kind Recents/Journal row is tapped, so the overlay opens straight to
    // that record's own detail screen instead of its default list/history step.
    var sharedCostInitialViewingId by rememberSaveable { mutableStateOf<String?>(null) }
    var loanInitialSelectedRecordId by rememberSaveable { mutableStateOf<String?>(null) }
    // Which tab a deep-linked Loan/Split open came from (Journal vs Home Recents) — drives the
    // one-tap back-to-origin label/action on Loan Detail / Split Summary. Null for non-deep-link
    // opens (More tab, quick access), which keep their existing list/history back behavior.
    var loanDeepLinkOrigin by rememberSaveable { mutableStateOf<HomeNavTab?>(null) }
    var sharedCostDeepLinkOrigin by rememberSaveable { mutableStateOf<HomeNavTab?>(null) }
    // Set by Home's Record a loan so the Loan screen opens on its form.
    var loanStartWithAdd by rememberSaveable { mutableStateOf(false) }
    // Set by Home's Split shortcut so the Split flow opens straight on the New Split
    // amount input instead of its History list.
    var sharedCostStartAtNewSplit by rememberSaveable { mutableStateOf(false) }
    // A bill opened from Friends goes back to Friends.
    var sharedCostFromFriends by rememberSaveable { mutableStateOf(false) }
    var peopleInitialKey by rememberSaveable { mutableStateOf<String?>(null) }
    var peopleOnFromSplits by rememberSaveable { mutableStateOf(false) }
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
    var homeSelectedCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var homeWeekEntryId by remember { mutableStateOf<String?>(null) }
    var quickLogRecordedAtMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var journalDayFromHome by rememberSaveable { mutableStateOf(false) }
    var pendingDraftState by remember { mutableStateOf<ExpenseEntryState?>(null) }
    var draftCategoriesOpen by rememberSaveable { mutableStateOf(false) }
    var userName by rememberSaveable { mutableStateOf("") }
    var userCurrency by rememberSaveable { mutableStateOf("") }
    var homeCurrencyCode by rememberSaveable { mutableStateOf(DEFAULT_HOME_CURRENCY) }
    var monthlyBudget by remember { mutableStateOf<Money?>(null) }
    var budgetRead by remember { mutableStateOf(ReadState<Unit>()) }
    var defaultCategoryId by rememberSaveable { mutableStateOf("food") }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var introThemeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    var introLanguage by remember { mutableStateOf(AppLanguage.DEFAULT) }
    LaunchedEffect(Unit) {
        (themeRepository.getThemeMode() as? Result.Success)?.let { introThemeMode = it.data }
        (localeRepository.getLanguageTag() as? Result.Success)?.let { introLanguage = AppLanguage.fromTag(it.data) }
    }
    // REQ-PRD-1 phase A: bills due, Skip/Undo, today's swipe (Log again, Edit, Delete).
    val homeCapture = rememberHomeCaptureController()
    // Above the lock gate: choosing a photo backgrounds the app, which locks it (REQ-MORE-3 C13).
    val profileEditor = rememberProfileEditor()
    // Above the lock gate too: Google's own windows can background the app (REQ-SYNC-2 R1).
    val googleDriveOpen = rememberSaveable { mutableStateOf(false) }
    // And Android's save window, for the backup before clearing (REQ-MORE-5 R8).
    val (clearSession, clearState) = features.importExport.clearData()
    val (copySession, copyState) = features.importExport.driveCopy()
    val (backupSession, backupState) = features.importExport.backup()
    features.importExport.BackupWindows()
    // And the account: a sign-out or an answer given before the lock goes on as chosen (REQ-PRD-5 R12).
    val accountPages = rememberAccountPages()
    val signInQuestion = rememberSignInQuestionHolder(backupState.value)
    val signOut =
        rememberSignOutHolder {
            shellStack.closeIf { true }
            selectedTab = HomeNavTab.Home
        }
    LaunchedEffect(Unit) { if (clearSession.isUnfinished) clearSession.finishInterrupted() }
    var isStartingAgain by remember { mutableStateOf(false) }
    val startAgain = {
        // The splash until the new start is there; what is left of the old screens names removed data.
        isStartingAgain = true
        clearSession.close()
        onStartedOver()
    }
    // The same holds for a friend added while splitting a bill, and for the split under the form (REQ-SHC-1 P25).
    val splitFriendForm = features.people.rememberFriendFormSession()
    val splitState = rememberSaveableStateHolder()
    val isSplitOpen = ShellRoute.SharedCosts in shellStack
    LaunchedEffect(isSplitOpen) {
        if (!isSplitOpen) {
            splitState.removeState(SPLIT_STATE)
            splitFriendForm.clear()
        }
    }
    // And for Edit info and New friend in Friends, with the page under them (REQ-PRD-3 R25).
    val friendPages = rememberFriendPages(features.people, shellStack)
    // Leaving More drops the edits, as back does — a tapped notification can switch tabs with the page open.
    // Cloud sync also lies over Home, with the way to delete its copy.
    val isCloudOverHome = ShellRoute.CloudSync in shellStack
    LaunchedEffect(selectedTab, onboardingComplete, isCloudOverHome) {
        if (onboardingComplete == true && selectedTab != HomeNavTab.More) {
            profileEditor.close()
            googleDriveOpen.value = false
            clearSession.leave()
            backupSession.close()
            accountPages.close()
            if (!isCloudOverHome) copySession.close()
        }
    }
    val dataFlows =
        DataFlowsInMore(
            isOpen = clearState.value.isOpen,
            isCopyOpen = copyState.value.isOpen,
            isBackupOpen = backupState.value.isOpen,
            onOpenBackup = backupSession::open,
            onOpen = clearSession::open,
            onOpenCopy = copySession::open,
        )
    val homeSettling by homeCapture.settling.collectAsState()
    val homeHost = rememberHomeHost()
    val driveController: GoogleDriveController = koinInject()
    val drive by driveController.state.collectAsState()
    val cloudStatus by driveController.cloudStatus.collectAsState()
    val profileState by profileEditor.state.collectAsState()
    val me = rememberAccountUi(userName, profileState.savedPicture, drive)
    val connectSession = rememberConnectSession(me)
    ConnectNavigation(connectSession, shellStack)
    val peopleConnect = peopleConnect(connectSession, shellStack, me)
    // Null until read, so Home never shows the figures of another week or month first (REQ-MORE-4 C15).
    val calendarStartEditor = rememberCalendarStartEditor()
    val calendarStart = calendarStartEditor.current
    val shownCalendarStart = calendarStart ?: LocalCalendarStart.current
    val firstDayOfWeek = shownCalendarStart.firstDayOfWeek
    val homeNow = rememberHomeNow(firstDayOfWeek)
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
    val journalTabState = features.history.rememberJournalTabState(shownCalendarStart)
    val reportsSession = features.reports.rememberReportsSession()
    val reportHandover = rememberReportHandover(onSaveEnded = reportsSession::closeDownload)
    val isReportsOpen = ShellRoute.Reports in shellStack
    LaunchedEffect(isReportsOpen) { if (!isReportsOpen) reportsSession.leave() }

    // null (not emptyList()) until the first Flow emission arrives, so the empty-state
    // illustration doesn't flash on cold start before real data has had a chance to load.
    val recordsRead = rememberRead(homeHost.attempt) { financeRecordRepository.observeAll() }
    val recordsOrNull = recordsRead.value
    val recordsLoading = recordsOrNull == null
    val allRecords = recordsOrNull.orEmpty()
    // Event-only expenses (REQ-PLN-1 E12) stay out of every personal list and total; Plans still sees them.
    val records = remember(allRecords) { allRecords.personalSpending() }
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
    val plansRead = rememberRead(homeHost.attempt) { planRepository.observeAll() }
    val eventsOrNull = plansRead.value
    val eventsLoading = eventsOrNull == null
    val events = eventsOrNull.orEmpty()
    val loansRead = rememberRead(homeHost.attempt) { loanRepository.observeAll() }
    val loans = loansRead.value.orEmpty()
    val rulesRead = rememberRead(homeHost.attempt) { repeatRules.observeActive() }
    val ratesRead = rememberRead(homeHost.attempt) { planRepository.observeAllRates() }
    // Includes archived splits so their Journal/Home rows keep their title and deep link (REQ-SHC-2 R12).
    val sharedCosts by sharedCostRepository.observeAllIncludingArchived().collectAsState(emptyList())
    val eventNames = remember(events) { events.associate { it.id.value to it.name } }

    fun planCurrencyOf(planId: String): String {
        val plan = events.firstOrNull { it.id.value == planId }
        return plan?.currency?.code ?: homeCurrencyCode
    }
    val categoryNames = remember(categories) { categories.associate { it.id.value to it.name } }
    val homeSymbol = currencySymbol(homeCurrencyCode)

    val dateLabel = remember(homeNow) { buildDateLabel() }

    LaunchedEffect(Unit) {
        val status = getOnboardingStatus()
        onboardingComplete = status.isComplete
        if (userName.isBlank()) userName = status.displayName
    }

    // REQ-ONB-2: during setup Google fills the draft; later only a name that is still empty.
    LaunchedEffect(onboardingComplete) {
        val isSetUp = onboardingComplete ?: return@LaunchedEffect
        if (!isSetUp && !profileEditor.state.value.isOpen) profileEditor.open("")
        googleProfile.found.collect { found ->
            if (!isSetUp) {
                profileEditor.suggest(found)
            } else if (userName.isBlank()) {
                userName = getOnboardingStatus().displayName
                profileEditor.nameFilled(userName)
            }
        }
    }

    LaunchedEffect(onboardingComplete) {
        if (onboardingComplete == true) {
            ExpenseDraftPrefs.load(context)?.let { draft ->
                pendingDraftState = draft
                shellStack.open(ShellRoute.QuickLog)
            }
        }
    }

    LaunchedEffect(onboardingComplete, userCurrency, homeHost.attempt) {
        val settings = currencyRepository.getSettings()
        if (settings is Result.Success) homeCurrencyCode = settings.data.homeCurrency.code
        val budget = budgetRepository.getMonthlyBudget()
        if (budget is Result.Success) monthlyBudget = budget.data
        val isRead = settings is Result.Success && budget is Result.Success
        budgetRead = ReadState(if (isRead) Unit else budgetRead.value, failed = !isRead, attempt = homeHost.attempt)
    }

    // They can also change on another phone (REQ-SYNC-3 R41).
    LaunchedEffect(Unit) { budgetRepository.observeMonthlyBudget().collect { monthlyBudget = it } }
    LaunchedEffect(Unit) { currencyRepository.observeHomeCurrency().collect { homeCurrencyCode = it.code } }
    LaunchedEffect(Unit) {
        defaultCategoryRepository.observeDefaultCategoryId().collect { id -> id?.let { defaultCategoryId = it } }
    }

    val homeWeekOffset = HomeWeekNavigation.weekOffsetOf(homeSelectedDayMillis, homeCalendar(firstDayOfWeek))
    val oldestRecordMillis = remember(records) { records.minOfOrNull { it.recordedAtEpochMillis } }
    val homeWeekControl =
        HomeWeekControl(
            selectedIndex = HomeWeekNavigation.dayIndexOf(homeSelectedDayMillis, homeCalendar(firstDayOfWeek)),
            onSelectDay = { index ->
                homeSelectedDayMillis = HomeWeekNavigation.dayAt(homeWeekOffset, index, homeCalendar(firstDayOfWeek))
            },
            actions =
                HomeWeekActions(
                    onStepDay = { direction ->
                        homeSelectedDayMillis =
                            HomeWeekNavigation.stepDay(
                                homeSelectedDayMillis,
                                direction,
                                homeCalendar(firstDayOfWeek),
                                oldestRecordMillis,
                            )
                    },
                    onShowWeek = { offset ->
                        // REQ-HOME-5 R17: This week selects today; any other week keeps the weekday.
                        homeSelectedDayMillis =
                            if (offset == 0) {
                                null
                            } else {
                                HomeWeekNavigation.shiftWeek(
                                    homeSelectedDayMillis,
                                    offset - homeWeekOffset,
                                    homeCalendar(firstDayOfWeek),
                                    oldestRecordMillis,
                                )
                            }
                    },
                    onOpenEntry = { id -> homeWeekEntryId = id },
                    onOpenDay = { index ->
                        val now = homeCalendar(firstDayOfWeek)
                        val day = HomeWeekNavigation.dayAt(homeWeekOffset, index, now) ?: now.timeInMillis
                        val (year, month, dayOfMonth) = HomeWeekNavigation.calendarDate(day, now)
                        journalTabState.showDay(year, month, dayOfMonth)
                        journalDayFromHome = true
                        homeSelectedRecordId = null
                        selectedTab = HomeNavTab.Journal
                    },
                ),
            selectedCategory = homeSelectedCategoryId,
            onSelectCategory = { homeSelectedCategoryId = it },
            isMenuOpen = homeHost.isWeekMenuOpen,
            onMenuOpenChange = { homeHost.isWeekMenuOpen = it },
        )
    // REQ-HIS-2 R7: Journal's filter and search end with the visit, and so does a day Home set there (Q11).
    LaunchedEffect(selectedTab) {
        if (selectedTab != HomeNavTab.Journal) {
            journalTabState.leave()
            if (journalDayFromHome) journalTabState.showThisWeek()
            journalDayFromHome = false
        }
    }

    val peopleLedger = peopleData?.ledger
    val showLoanDot =
        remember(peopleLedger, homeNow) { lateLoanIds(peopleLedger, homeNow) }?.let(homeHost::showsLoanDot) == true
    val homeReads = listOf(recordsRead, loansRead, rulesRead, plansRead, ratesRead, budgetRead)
    // Every amount on Home needs the home currency, so nothing is built before it has been read.
    val isCurrencyRead = budgetRead.value != null
    val homeInputs =
        HomeInputs(
            records = recordsOrNull?.takeIf { isCurrencyRead },
            loans = loansRead.value?.takeIf { isCurrencyRead },
            rules = rulesRead.value,
            plans = eventsOrNull,
            rates = ratesRead.value,
            budget = budgetRead.value?.let { HomeBudget(monthlyBudget) },
            calendarStart = calendarStart,
            homeCurrency = CurrencyCode(homeCurrencyCode),
            failed = homeReads.any { it.failed },
            retrying = isRetrying(homeHost.attempt, homeReads),
        )
    val homeView =
        HomeView(
            now = homeNow,
            layout = homeHost.layout,
            cardLabel = homeHost.cardLabel,
            weekOffset = homeWeekOffset,
            categoryNames = categoryNames,
            showLoanDot = showLoanDot,
            settling = homeSettling,
        )
    val homeModels = remember { HomeModelBuilder() }
    val homeModel = remember(homeInputs, homeView) { homeModels.build(homeInputs, homeView) }

    val pinSetupSuccessMessage = stringResource(com.arduia.expense.feature.auth.R.string.pin_setup_success)
    var actionToast by remember { mutableStateOf<ProToastData?>(null) }
    LaunchedEffect(Unit) { googleProfile.copyMissed.collect { actionToast = copyMissedToast(context, it) } }
    LaunchedEffect(Unit) { driveController.tapFailed.collect { actionToast = cloudTapFailedToast(context, it) } }
    val monthReady = rememberMonthReadySwitch(shownCalendarStart, onBlocked = { actionToast = it })

    // REQ-HOME-6: the invitation to a first expense, and the green mark when it is saved.
    val notebook = NotebookCount(entries = recordsOrNull?.size, loans = loansRead.value?.size)
    val isWritingEntry = ShellRoute.QuickLog in shellStack || pendingDraftState != null
    val firstSave = rememberFirstSave(isWritingEntry, notebook)
    val firstExpenseInvite = rememberFirstExpenseInvite()
    val touches = remember { TouchWatch() }
    LaunchedEffect(notebook.isEmpty, isWritingEntry, firstExpenseInvite.isArmed) {
        firstExpenseInvite.onChange(notebook.isEmpty, isWritingEntry)
    }

    val onExpenseSaved: (LoggedExpenseHandoff) -> Unit = { saved ->
        shellStack.close(ShellRoute.QuickLog)
        quickLogLinkedEventId = null
        quickLogCurrencyCode = null
        quickLogRecordedAtMillis = null
        pendingDraftState = null
        quickLogPrefill = null
        homeCapture.finishDueLog(saved = true)
        // Shown here (post-dismiss) rather than inside QuickLogFlow itself — that composable
        // unmounts as soon as the save completes, before its own toast could ever render.
        actionToast = savedToast(context, saved, categoryNames, isFirst = firstSave.isFirst(notebook))
    }

    val splitEventOptions =
        remember(events) {
            events
                .filter { it.status == PlanStatus.ACTIVE && !it.archived && it.type == PlanType.GROUP }
                .sortedByDescending { it.createdAtEpochMillis }
                .map { EventOptionUi(it.id.value, it.name, eventDatesLabel(it.startDate, it.endDate)) }
        }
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
                                        com.arduia.expense.feature.loan.R.string.people_event_line_owes_me
                                    } else {
                                        com.arduia.expense.feature.loan.R.string.people_event_line_i_owe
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
    val openFriends: (personKey: String?, onFromSplits: Boolean) -> Unit = { personKey, onFromSplits ->
        peopleInitialKey = personKey
        peopleOnFromSplits = onFromSplits
        shellStack.open(ShellRoute.People)
    }
    val openBillFromFriends: (splitId: String) -> Unit = {
        sharedCostInitialViewingId = it
        sharedCostFromFriends = true
        shellStack.open(ShellRoute.SharedCosts)
    }
    val openEntry: (HomeTransactionItem) -> Unit = { row ->
        when (row.rowKind) {
            ProRowKind.SPLIT ->
                row.linkedId?.let {
                    sharedCostInitialViewingId = it
                    sharedCostDeepLinkOrigin = HomeNavTab.Home
                    shellStack.open(ShellRoute.SharedCosts)
                }
            ProRowKind.LOAN_LENT, ProRowKind.LOAN_OWED ->
                row.linkedId?.let {
                    loanInitialSelectedRecordId = it
                    loanDeepLinkOrigin = HomeNavTab.Home
                    shellStack.open(ShellRoute.Loan)
                }
            ProRowKind.EXPENSE, ProRowKind.INCOME -> {
                homeSelectedRecordId = row.id
                allRecords.firstOrNull { it.id.value == row.id }?.let(journalTabState::showEntry)
                selectedTab = HomeNavTab.Journal
            }
        }
    }
    LaunchedEffect(homeWeekEntryId) {
        allRecords.firstOrNull { it.id.value == homeWeekEntryId }?.let { record ->
            openEntry(
                HomeTransactionItem(
                    id = record.id.value,
                    categoryId = record.categoryId.value,
                    note = "",
                    meta = "",
                    amount = "",
                    rowKind =
                        when (record.kind()) {
                            RecordKind.SPLIT -> ProRowKind.SPLIT
                            RecordKind.LOAN_LENT -> ProRowKind.LOAN_LENT
                            RecordKind.LOAN_OWED -> ProRowKind.LOAN_OWED
                            RecordKind.INCOME -> ProRowKind.INCOME
                            RecordKind.EXPENSE -> ProRowKind.EXPENSE
                        },
                    linkedId = record.linkedRowId(),
                ),
            )
            homeWeekEntryId = null
        }
    }
    val openLoans = {
        homeHost.sawLateLoans(lateLoanIds(peopleLedger, homeNow))
        shellStack.open(ShellRoute.Loan)
    }
    val recordLoan = {
        loanStartWithAdd = true
        shellStack.open(ShellRoute.Loan)
    }
    val homeCardActions =
        object : HomeCardActions {
            override fun onSelectLabel(id: String) {
                homeHost.cardLabel = id
            }

            override fun onOpenBudget() = shellStack.open(ShellRoute.HomeBudget)

            override fun onRetry() {
                homeHost.retry()
                homeCapture.start()
            }

            override fun onOpenPlan(planId: String) = shellStack.open(ShellRoute.Plan(planId))

            override fun onAddToPlan(
                planId: String,
                currency: CurrencyCode,
            ) {
                quickLogLinkedEventId = planId
                quickLogCurrencyCode = currency.code
                shellStack.open(ShellRoute.QuickLog)
            }
        }
    val homeRowActions =
        object : HomeRowActions {
            override fun onLogDue(ruleId: String) {
                homeCapture.startDueLog(ruleId)?.let { item ->
                    quickLogPrefill =
                        item.rule.toDueEntryState(
                            recordedAtEpochMillis =
                                dueDateTimeMillisInSystemZone(item.dueEpochDay, System.currentTimeMillis()),
                            homeCurrencyCode = homeCurrencyCode,
                        )
                    shellStack.open(ShellRoute.QuickLog)
                }
            }

            override fun onSkipDue(ruleId: String) {
                val title =
                    homeModel.bills
                        ?.firstOrNull { it.ruleId == ruleId }
                        ?.title
                        .orEmpty()
                actionToast = null
                homeCapture.skip(ruleId, title)
            }

            override fun onOpenEntry(item: HomeTransactionItem) = openEntry(item)

            override fun onSeeAllToday() {
                val (year, month, dayOfMonth) = HomeWeekNavigation.calendarDate(homeNow.timeInMillis, homeNow)
                journalTabState.showDay(year, month, dayOfMonth)
                journalDayFromHome = true
                homeSelectedRecordId = null
                selectedTab = HomeNavTab.Journal
            }

            override fun onLogAgain(recordId: String) {
                allRecords.firstOrNull { it.id.value == recordId }?.let { record ->
                    quickLogPrefill = record.toCopyEntryState(System.currentTimeMillis())
                    shellStack.open(ShellRoute.QuickLog)
                }
            }

            override fun onEditRecord(recordId: String) = shellStack.open(ShellRoute.EditRecord(recordId))

            override fun onDeleteRecord(recordId: String) {
                records.firstOrNull { it.id.value == recordId }?.let { record ->
                    val title =
                        record.note?.trim()?.takeIf { it.isNotEmpty() }
                            ?: resolveCategoryLabel(record.categoryId.value, categoryNames)
                    actionToast = null
                    homeCapture.requestDelete(recordId, title)
                }
            }
        }
    val homePageActions =
        object : HomePageActions {
            override fun onNotifications() = shellStack.open(ShellRoute.Notifications)

            override fun onSetUpPin() = shellStack.open(ShellRoute.PinSetup)

            override fun onShortcut(shortcut: HomeShortcut) {
                when (shortcut) {
                    HomeShortcut.Reports -> shellStack.open(ShellRoute.Reports)
                    HomeShortcut.Debt -> openLoans()
                    HomeShortcut.Split -> {
                        sharedCostStartAtNewSplit = true
                        shellStack.open(ShellRoute.SharedCosts)
                    }
                    HomeShortcut.Friends -> openFriends(null, false)
                    HomeShortcut.RecordLoan -> recordLoan()
                    HomeShortcut.Categories -> shellStack.open(ShellRoute.Categories)
                    HomeShortcut.SearchJournal -> {
                        homeSelectedRecordId = null
                        journalTabState.openSearch()
                        selectedTab = HomeNavTab.Journal
                    }
                }
            }

            override fun onCustomize() = shellStack.open(ShellRoute.CustomizeHome)

            override fun onLogFirstExpense() = shellStack.open(ShellRoute.QuickLog)

            override fun onCloseDrivePinCard() {
                homeHost.isDrivePinCardClosed = true
            }

            override fun onSyncNow() = driveController.tapSync()

            override fun onOpenCloudSync() = shellStack.open(ShellRoute.CloudSync)
        }
    // The same actions as on Home, for any entry the Journal lists.
    val journalEntryActions =
        JournalEntryActions(
            onEdit = homeRowActions::onEditRecord,
            onLogAgain = homeRowActions::onLogAgain,
            onDelete = { recordId, title ->
                actionToast = null
                homeCapture.requestDelete(recordId, title)
            },
        )
    LaunchedEffect(homeOutcome) {
        homeOutcome?.let {
            actionToast = it.toToast(context)
            homeCapture.clearOutcome()
        }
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
                    shellStack.close(ShellRoute.Loan)
                    shellStack.close(ShellRoute.People)
                    shellStack.close(ShellRoute.SharedCosts)
                    shellStack.close(ShellRoute.Categories)
                    shellStack.close(ShellRoute.CloudSync)
                }

                override fun selectTab(tab: HomeNavTab) = onTabSelected(tab)

                override fun setNotificationsVisible(visible: Boolean) {
                    if (visible) {
                        shellStack.open(ShellRoute.Notifications)
                    } else {
                        shellStack.close(ShellRoute.Notifications)
                    }
                }

                override fun openMonthReport() {
                    reportsSession.openLastMonth()
                    shellStack.open(ShellRoute.Reports)
                }
            },
        )
        onDestinationHandled()
    }

    LaunchedEffect(Unit) {
        launch.run()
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
            showSplash = launch.step != LaunchStep.Done,
            onboardingComplete = onboardingComplete,
            hasPendingDraft = pendingDraftState != null,
            pinConfigured = pinConfigured,
            unlocked = unlocked,
        )
    val motion = ProExpenseTheme.motion
    WeekMenuClosesOnLock(homeHost, gate)
    LaunchedEffect(pendingContact, gate) {
        if (pendingContact != null && gate.allowsHomeOverlays()) {
            openContactFile(pendingContact, connectSession, shellStack)
            onContactTaken()
        }
    }
    DrivePinCardReturns(homeHost)

    val pinSetupOpen = ShellRoute.PinSetup in shellStack
    LaunchedEffect(pinSetupOpen) {
        if (!pinSetupOpen && onboardingComplete == true) {
            when (val result = pinAuthRepository.isPinConfigured()) {
                is Result.Success -> pinConfigured = result.data
                is Result.Error -> Unit
            }
        }
    }

    if (isStartingAgain) return SplashScreen()
    // Over every gate, the PIN lock included: the PIN is gone too, and it names no entries.
    if (clearState.value.isStartingOver) {
        return features.importExport.ClearDataFlow(DataFlowHost(onStartedOver = startAgain), modifier)
    }

    ShellBox(shownCalendarStart, modifier.watchTouches(touches)) {
        when (gate) {
            // SplashOverlay is drawn over whatever the gate shows.
            ShellGate.Splash -> Unit
            ShellGate.Onboarding -> {
                val draft by profileEditor.state.collectAsState()
                val found by googleProfile.found.collectAsState()
                features.sync.WithDrivePin { enterPin ->
                    features.onboarding.FirstLaunchFlow(
                        profile =
                            profileEditor.toSetupDraft(
                                draft,
                                rememberGoogleProfileUi(googleProfile, enterPin),
                                // Records that are already here bring the home currency (REQ-SYNC-3 R42).
                                if (homeCurrencyCode == DEFAULT_HOME_CURRENCY) {
                                    found
                                } else {
                                    found.copy(currencyCode = homeCurrencyCode)
                                },
                            ),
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
                        onComplete = { currencyCode ->
                            val name = draft.name.trim()
                            val picture = profileEditor.draftPicture()
                            userName = name
                            userCurrency = currencyCode
                            coroutineScope.launch {
                                withContext(NonCancellable) {
                                    completeOnboarding(name, picture, currencyCode)
                                    googleProfile.profileSaved(draft.chosen)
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
                                firstExpenseInvite.onSetUp(googleProfile.state.value)
                                onboardingComplete = true
                            }
                        },
                    )
                }
            }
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
                    onReset = startAgain,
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
                                    com.arduia.expense.feature.loan.R.string.people_event_title,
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
                            features.sync.WithDrivePin { enterDrivePin ->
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
                                                    loans = loans,
                                                    sharedCosts = sharedCosts,
                                                    homeCurrencySymbol = homeSymbol,
                                                    onOpenLinkedEvent = {
                                                        shellStack.openOrReturn(ShellRoute.Plan(it))
                                                    },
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
                                                    onOpenLoan = { loanId ->
                                                        loanInitialSelectedRecordId = loanId
                                                        loanDeepLinkOrigin = HomeNavTab.Journal
                                                        shellStack.open(ShellRoute.Loan)
                                                    },
                                                    repeatControl = journalRepeatBridge,
                                                    isNoteLocked = { it in itemLinkedRecordIds },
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
                                                    onLoanClick = openLoans,
                                                    onSharedClick = { shellStack.open(ShellRoute.SharedCosts) },
                                                    onPeopleClick = { openFriends(null, false) },
                                                    onReportsClick = { shellStack.open(ShellRoute.Reports) },
                                                    onPinClick = { shellStack.open(ShellRoute.PinSetup) },
                                                    pinConfigured = pinConfigured,
                                                    initialDisplayName = userName.ifBlank { null },
                                                    onCurrencyChanged = { homeCurrencyCode = it.code },
                                                    onBudgetChanged = { monthlyBudget = it },
                                                    onDefaultCategoryChanged = { defaultCategoryId = it },
                                                    onThemeModeChanged = onThemeModeChanged,
                                                    onLanguageChanged = onLanguageChanged,
                                                    onLockNowClick = { unlocked = false },
                                                    onStayUnlockedInBackgroundChanged = {
                                                        stayUnlockedInBackground = it
                                                    },
                                                    onDisplayNameChanged = { userName = it },
                                                    profileEditor = profileEditor,
                                                    googleDriveOpen = googleDriveOpen,
                                                    calendarStart = calendarStartEditor,
                                                    taxCategories =
                                                        TaxCategories(itemCategories.default, itemCategories.custom),
                                                    onEnterDrivePin = enterDrivePin,
                                                    dataFlows = dataFlows,
                                                    account =
                                                        AccountInMore(
                                                            pages = accountPages,
                                                            onSignOut = signOut::open,
                                                            isSignOutOpen = signOut.isOpen,
                                                            onCode = { peopleConnect.onCode(null) },
                                                        ),
                                                )
                                            else ->
                                                HomeShell(
                                                    state =
                                                        HomeUiState(
                                                            greetingName = userName,
                                                            dateLabel = dateLabel,
                                                            model = homeModel,
                                                            showDrivePinCard =
                                                                drive.asksForPin && !homeHost.isDrivePinCardClosed,
                                                            cloud = cloudStatus,
                                                        ),
                                                    selectedTab = tab,
                                                    onTabSelected = onTabSelected,
                                                    onAddClick = { shellStack.open(ShellRoute.QuickLog) },
                                                    actions =
                                                        HomeActions(
                                                            homeCardActions,
                                                            homeRowActions,
                                                            homePageActions.enteringDrivePin(enterDrivePin),
                                                        ),
                                                    weekControl = homeWeekControl,
                                                    swipeGroup = homeSwipeGroup,
                                                )
                                        }
                                    }
                                }
                            }
                        }
                        ShellRoute.CustomizeHome ->
                            CustomizeHomeScreen(
                                layout = homeHost.layout,
                                onChange = homeHost::changeLayout,
                                onEditShortcuts = { shellStack.open(ShellRoute.QuickAccess) },
                                onBack = { shellStack.close(ShellRoute.CustomizeHome) },
                            )
                        ShellRoute.QuickAccess ->
                            QuickAccessScreen(
                                layout = homeHost.layout,
                                onChange = homeHost::changeLayout,
                                onBack = { shellStack.close(ShellRoute.QuickAccess) },
                            )
                        ShellRoute.CloudSync ->
                            CloudSyncPage(
                                features = features,
                                isPinOn = pinConfigured == true,
                                dataFlows = dataFlows,
                                onBack = { shellStack.close(ShellRoute.CloudSync) },
                                onSignOut = signOut::open,
                                isSignOutOpen = signOut.isOpen,
                            )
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
                            splitState.SaveableStateProvider(SPLIT_STATE) {
                                features.sharedCost.SharedCostsOverlay(
                                    onDismiss = {
                                        shellStack.close(ShellRoute.SharedCosts)
                                        sharedCostInitialViewingId = null
                                        sharedCostDeepLinkOrigin = null
                                        sharedCostFromFriends = false
                                        sharedCostStartAtNewSplit = false
                                    },
                                    homeCurrencySymbol = homeSymbol,
                                    homeCurrencyCode = homeCurrencyCode,
                                    initialViewingId = sharedCostInitialViewingId,
                                    deepLinkBackLabel =
                                        when (sharedCostDeepLinkOrigin.takeIf { !sharedCostFromFriends }) {
                                            HomeNavTab.Journal ->
                                                stringResource(SharedCostR.string.shared_back_journal)
                                            HomeNavTab.Home ->
                                                stringResource(SharedCostR.string.shared_back_home)
                                            else ->
                                                stringResource(com.arduia.expense.feature.loan.R.string.people_title)
                                                    .takeIf { sharedCostFromFriends }
                                        },
                                    onDeepLinkBack =
                                        {
                                            shellStack.close(ShellRoute.SharedCosts)
                                            sharedCostInitialViewingId = null
                                            sharedCostDeepLinkOrigin = null
                                            sharedCostFromFriends = false
                                        }.takeIf { sharedCostFromFriends || sharedCostDeepLinkOrigin != null },
                                    startAtNewSplit = sharedCostStartAtNewSplit,
                                    preloadedSharedCosts = sharedCosts,
                                    eventOptions = splitEventOptions,
                                    newFriendForm = { request ->
                                        SplitNewFriendForm(
                                            people = features.people,
                                            session = splitFriendForm,
                                            request = request,
                                            homeCurrency = CurrencyCode(homeCurrencyCode),
                                            homeSymbol = homeSymbol,
                                        )
                                    },
                                )
                            }
                        ShellRoute.Loan ->
                            features.loan.LoanOverlay(
                                onDismiss = {
                                    shellStack.close(ShellRoute.Loan)
                                    loanInitialSelectedRecordId = null
                                    loanDeepLinkOrigin = null
                                    loanStartWithAdd = false
                                },
                                startWithAdd = loanStartWithAdd,
                                homeCurrencySymbol = homeSymbol,
                                initialSelectedRecordId = loanInitialSelectedRecordId,
                                deepLinkBackLabel =
                                    when (loanDeepLinkOrigin) {
                                        HomeNavTab.Journal ->
                                            stringResource(com.arduia.expense.feature.loan.R.string.loan_back_journal)
                                        HomeNavTab.Home ->
                                            stringResource(com.arduia.expense.feature.loan.R.string.loan_back_home)
                                        else -> null
                                    },
                                onDeepLinkBack =
                                    loanDeepLinkOrigin?.let {
                                        {
                                            shellStack.close(ShellRoute.Loan)
                                            loanInitialSelectedRecordId = null
                                            loanDeepLinkOrigin = null
                                        }
                                    },
                            )
                        ShellRoute.People ->
                            friendPages.Keep(route) {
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
                                        shellStack.open(ShellRoute.Loan)
                                    },
                                    session = friendPages.session,
                                    homeCurrencySymbol = homeSymbol,
                                    homeCurrencyCode = homeCurrencyCode,
                                    initialPersonKey = peopleInitialKey,
                                    startOnFromSplits = peopleOnFromSplits,
                                    eventNames = eventNames,
                                    plansOf = friendPlanRows,
                                    onOpenPlan = { shellStack.openOrReturn(ShellRoute.Plan(it)) },
                                    connect = peopleConnect,
                                    onOpenBill = openBillFromFriends,
                                )
                            }
                        ShellRoute.PinSetup ->
                            features.auth.PinSetupFlow(
                                onDismiss = {
                                    shellStack.close(ShellRoute.PinSetup)
                                    unlocked = true
                                },
                                onSaved = { actionToast = ProToastData(ProToastKind.Done, pinSetupSuccessMessage) },
                                modifier = Modifier,
                            )
                        ShellRoute.Reports ->
                            features.reports.ReportsFlow(
                                session = reportsSession,
                                isArrived = rememberRouteArrived(),
                                links =
                                    ReportsLinks(
                                        onBack = { shellStack.close(ShellRoute.Reports) },
                                        onOpenEntry = { shellStack.open(ShellRoute.Record(it)) },
                                        onOpenPerson = { openFriends(it, false) },
                                        onOpenPeople = { openFriends(null, false) },
                                        onOpenFromSplits = { openFriends(null, true) },
                                        onOpenSharedBills = { shellStack.open(ShellRoute.SharedCosts) },
                                        onOpenPlan = { shellStack.openOrReturn(ShellRoute.Plan(it)) },
                                        onOpenBudget = { shellStack.open(ShellRoute.HomeBudget) },
                                        onLogFirst = {
                                            shellStack.close(ShellRoute.Reports)
                                            shellStack.open(ShellRoute.QuickLog)
                                        },
                                        onReportMade = reportHandover::take,
                                        isMonthReadyOn = monthReady.isOn,
                                        onMonthReady = monthReady::set,
                                    ),
                            )
                        ShellRoute.HomeBudget ->
                            MoreBudgetScreen(
                                budget =
                                    if (budgetRead.value == null) {
                                        BudgetOnScreen.Reading
                                    } else {
                                        BudgetOnScreen.Known(monthlyBudget)
                                    },
                                homeCurrency = CurrencyCode(homeCurrencyCode),
                                onSave = { money ->
                                    // On the shell's scope: leaving the screen must not stop a save half-way.
                                    coroutineScope
                                        .async {
                                            val isSaved = budgetRepository.setMonthlyBudget(money) is Result.Success
                                            if (isSaved) monthlyBudget = money
                                            isSaved
                                        }.await()
                                },
                                onBack = { shellStack.close(ShellRoute.HomeBudget) },
                                month = BudgetMonth(rememberToday(), calendarStartEditor::openMonth),
                            )
                        ShellRoute.Notifications ->
                            NotificationsScreen(
                                items = emptyList(),
                                onBack = { shellStack.close(ShellRoute.Notifications) },
                            )
                        is ShellRoute.Plan -> plansScreen(route.planId)
                        is ShellRoute.Record -> {
                            val found = allRecords.firstOrNull { it.id.value == route.recordId }
                            val view = recordRouteView(found != null, recordsLoading)
                            // The page keeps what it showed while it closes, so deleting never blanks it.
                            val record = rememberLast(found)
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
                                    onLogAgain = { homeRowActions.onLogAgain(route.recordId) },
                                    isNoteLocked = route.recordId in itemLinkedRecordIds,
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
                        ShellRoute.YourCode ->
                            YourCodePage(connectSession, me, onBack = { shellStack.close(ShellRoute.YourCode) })
                        ShellRoute.Connect ->
                            ConnectPage(
                                session = connectSession,
                                people = peopleData,
                                onBack = { shellStack.close(ShellRoute.Connect) },
                                onOpenFriend = { id, key -> shellStack.leaveConnect(id, key, startedFromId = null) },
                            )
                        is ShellRoute.AlmostConnected ->
                            AlmostPage(connectSession, me, peopleData, route.friendId) { shellStack.close(route) }
                        is ShellRoute.Person ->
                            friendPages.Keep(route) {
                                features.people.PeopleOverlay(
                                    onDismiss = { shellStack.close(route) },
                                    onSplitBill = { shellStack.open(ShellRoute.SharedCosts) },
                                    onRecordLoan = { shellStack.open(ShellRoute.Loan) },
                                    session = friendPages.session,
                                    homeCurrencySymbol = homeSymbol,
                                    homeCurrencyCode = homeCurrencyCode,
                                    initialPersonKey = route.personKey,
                                    eventNames = eventNames,
                                    plansOf = friendPlanRows,
                                    onOpenPlan = { shellStack.openOrReturn(ShellRoute.Plan(it)) },
                                    connect = peopleConnect,
                                    onOpenBill = openBillFromFriends,
                                )
                            }
                    }
                }
            }
        }

        // R24, REQ-UI-5 R11: the delete dialog and every toast exist only inside the unlocked shell.
        if (gate.allowsHomeOverlays()) {
            // Backup belongs to More, wherever it was asked for.
            val openBackup = {
                shellStack.closeIf { true }
                selectedTab = HomeNavTab.More
                googleDriveOpen.value = false
                backupSession.open()
            }
            SignInQuestionHost(
                holder = signInQuestion,
                email = (drive as? GoogleDriveUiState.SignedIn)?.email,
                isBackupOpen = backupState.value.isOpen,
                onBackup = openBackup,
            )
            signOut.Sheet(onBackup = openBackup)
            ConnectSheets(connectSession, me, shellStack, onNameSaved = { userName = it })
            CalendarStartSheets(calendarStartEditor, onNotSaved = { actionToast = it })
            ProToastHost(toast = actionToast, onDismiss = { actionToast = null })
            ReportHandoverToast(reportHandover)
            HomeSkippedToast(
                skipped = homeLastSkip,
                onUndo = { homeCapture.undoLastSkip() },
                onDismiss = { homeCapture.clearLastSkip() },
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
            FirstExpenseDialog(
                isShown =
                    firstExpenseInvite.isShown(
                        InvitePlace(
                            gate = gate,
                            tab = selectedTab,
                            isTabOnTop = shellStack.top == ShellRoute.Tabs,
                            isFirstDay = homeModel.isFirstDay,
                            isOtherDialogOpen = homeDeleteTarget != null,
                        ),
                    ),
                touches = touches,
                onTry = {
                    firstExpenseInvite.end()
                    shellStack.open(ShellRoute.QuickLog)
                },
                onDismiss = firstExpenseInvite::end,
            )
        }
        SplashOverlay(launch, isCovering = gate == ShellGate.Splash)
        // Over the lock too: behind it the records are leaving, and the page names none of them.
        if (signOut.state == SignOutState.Removing) SigningOutPage()
    }
}

/** The user's week and month for every screen below, dialogs and sheets included (REQ-MORE-4 R7). */
@Composable
private fun ShellBox(
    calendarStart: CalendarStart,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    CompositionLocalProvider(LocalCalendarStart provides calendarStart) {
        Box(modifier.fillMaxSize(), content = content)
    }
}

private fun buildDateLabel(): String {
    val calendar = Calendar.getInstance()
    return SimpleDateFormat("EEE · MMM d", Locale.US).format(calendar.time).uppercase()
}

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
