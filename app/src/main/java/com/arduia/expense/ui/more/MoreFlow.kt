package com.arduia.expense.ui.more

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.arduia.expense.R
import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.DefaultCategoryRepository
import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.data.LocaleRepository
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.data.TaxSettingsRepository
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.data.ThemeRepository
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.feature.auth.BiometricAuthenticator
import com.arduia.expense.feature.auth.DisablePinUseCase
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.feature.currency.CurrencyRepository
import com.arduia.expense.feature.currency.SaveHomeCurrencyUseCase
import com.arduia.expense.feature.importexport.ui.DataFlowHost
import com.arduia.expense.feature.notifications.NotificationPermission
import com.arduia.expense.feature.notifications.NotificationToggle
import com.arduia.expense.feature.notifications.NotificationToggleAction
import com.arduia.expense.feature.notifications.NotificationsController
import com.arduia.expense.feature.notifications.RemindersController
import com.arduia.expense.feature.onboarding.ui.rememberGoogleProfileUi
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.ui.cloudSyncRow
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.account.AccountActions
import com.arduia.expense.ui.account.AccountPages
import com.arduia.expense.ui.account.ProfileActions
import com.arduia.expense.ui.account.YourAccountScreen
import com.arduia.expense.ui.account.rememberAccountPageActions
import com.arduia.expense.ui.account.rememberAccountPages
import com.arduia.expense.ui.account.rememberAccountUi
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProDuoGlyph
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.expenseCategoryLabel
import com.arduia.expense.ui.preview.CLOUD_SYNC_ROW_ID
import com.arduia.expense.ui.preview.MONTH_START_ROW_ID
import com.arduia.expense.ui.preview.MoreSettingGroup
import com.arduia.expense.ui.preview.MoreSettingKind
import com.arduia.expense.ui.preview.MoreSettingRowUi
import com.arduia.expense.ui.preview.WEEK_START_ROW_ID
import com.arduia.expense.ui.preview.previewMoreHub
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import com.arduia.expense.feature.auth.R as AuthR
import com.arduia.expense.shared.R as SharedR

private const val REMINDERS_BLOCKED_ROW_ID = "remindersBlocked"

/** The account's pages, and signing out, which the shell holds. */
@Immutable
data class AccountInMore(
    val pages: AccountPages,
    val onSignOut: () -> Unit = {},
    val isSignOutOpen: Boolean = false,
    val onCode: () -> Unit = {},
)

internal enum class MoreStep {
    Hub,
    Account,
    Currency,
    Backup,
    Clear,
    Sync,
    DriveCopy,
    Categories,
    Budget,
    Tax,
    DefaultCategory,
    Theme,
    Language,
}

/** By name, so a step saved by a version that had other screens opens the hub. */
internal val MoreStepSaver =
    Saver<MoreStep, String>(
        save = { it.name },
        restore = { name -> MoreStep.entries.firstOrNull { it.name == name } ?: MoreStep.Hub },
    )

@Composable
fun MoreFlow(
    features: FeatureUiRegistry,
    selectedTab: HomeNavTab,
    onTabSelected: (HomeNavTab) -> Unit,
    onAddClick: () -> Unit,
    onLoanClick: () -> Unit,
    onSharedClick: () -> Unit,
    modifier: Modifier = Modifier,
    onPeopleClick: () -> Unit = {},
    onReportsClick: () -> Unit = {},
    onPinClick: () -> Unit = {},
    pinConfigured: Boolean? = null,
    initialDisplayName: String? = null,
    onCurrencyChanged: (CurrencyCode) -> Unit = {},
    onBudgetChanged: (Money?) -> Unit = {},
    onDefaultCategoryChanged: (String) -> Unit = {},
    onThemeModeChanged: (ThemeMode) -> Unit = {},
    onLanguageChanged: () -> Unit = {},
    onLockNowClick: () -> Unit = {},
    onStayUnlockedInBackgroundChanged: (Boolean) -> Unit = {},
    onDisplayNameChanged: (String) -> Unit = {},
    profileEditor: ProfileEditor = rememberProfileEditor(),
    googleDriveOpen: MutableState<Boolean> = rememberSaveable { mutableStateOf(false) },
    calendarStart: CalendarStartEditor = rememberCalendarStartEditor(),
    // Empty until the categories are read.
    taxCategories: TaxCategories = TaxCategories(),
    onEnterDrivePin: () -> Unit = {},
    dataFlows: DataFlowsInMore = DataFlowsInMore(),
    account: AccountInMore = AccountInMore(rememberAccountPages()),
) {
    val colors = ProExpenseTheme.colors
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    val profileRepository: ProfileRepository = koinInject()
    val currencyRepository: CurrencyRepository = koinInject()
    val saveHomeCurrency: SaveHomeCurrencyUseCase = koinInject()
    val themeRepository: ThemeRepository = koinInject()
    val localeRepository: LocaleRepository = koinInject()
    val pinAuthRepository: PinAuthRepository = koinInject()
    val disablePin: DisablePinUseCase = koinInject()
    val budgetRepository: BudgetRepository = koinInject()
    val defaultCategoryRepository: DefaultCategoryRepository = koinInject()
    val taxRepository: TaxSettingsRepository = koinInject()
    val driveController: GoogleDriveController = koinInject()
    val drive by driveController.state.collectAsState()
    val cloudStatus by driveController.cloudStatus.collectAsState()
    val googleProfile: GoogleProfile = koinInject()
    val google = rememberGoogleProfileUi(googleProfile, onEnterDrivePin)
    val notificationsController: NotificationsController = koinInject()
    val remindersController: RemindersController = koinInject()
    val themeLightLabel = stringResource(R.string.theme_light)
    val themeDarkLabel = stringResource(R.string.theme_dark)
    val themeSystemLabel = stringResource(R.string.theme_system)

    // Saveable: the More tab leaves composition while a pushed screen covers it (TD-UI-2 D2).
    var step by rememberSaveable(stateSaver = MoreStepSaver) { mutableStateOf(MoreStep.Hub) }
    val profile by profileEditor.state.collectAsState()
    // Google Drive lies over where it was opened from, so back finds the unsaved edits (REQ-SYNC-2 R9).
    var isDriveOpen by googleDriveOpen
    val shownStep =
        when {
            dataFlows.isCopyOpen -> MoreStep.DriveCopy
            isDriveOpen -> MoreStep.Sync
            dataFlows.isOpen -> MoreStep.Clear
            dataFlows.isBackupOpen -> MoreStep.Backup
            account.pages.isOpen -> MoreStep.Account
            else -> step
        }
    BackHandler(enabled = shownStep != MoreStep.Hub) { step = MoreStep.Hub }
    // R6: back from Your account finds More where it was left.
    val hubScroll = rememberScrollState()
    var selectedCurrency by remember { mutableStateOf("USD") }
    var displayName by remember { mutableStateOf(initialDisplayName.orEmpty()) }
    // Seeded from pinConfigured (never null on a real composition — ExpenseApp only renders
    // MoreFlow once it has resolved) so the PIN-gated rows below (biometric, "Stay unlocked",
    // "Lock now") are correct on the very first frame instead of popping in a frame later once
    // the LaunchedEffect below catches up.
    var pinEnabled by remember { mutableStateOf(pinConfigured ?: false) }
    var showPinManageSheet by remember { mutableStateOf(false) }
    var showDisablePinConfirm by remember { mutableStateOf(false) }
    var showDisablePinVerify by remember { mutableStateOf(false) }
    // What the app PIN was asked for, outside the PIN settings.
    var afterAppPin by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showPinChangeFlow by remember { mutableStateOf(false) }
    var budget by remember { mutableStateOf<BudgetOnScreen>(BudgetOnScreen.Reading) }
    var appVersion by remember { mutableStateOf("1.0.0") }
    var homeCurrencyCode by remember { mutableStateOf(CurrencyCode("USD")) }
    val monthlyBudgetLabel =
        (budget as? BudgetOnScreen.Known)?.money?.let {
            AmountInput.formatMoney(it.amount.valueInCents, currencySymbol(it.currency.code))
        } ?: "Off"
    var taxSettings by remember { mutableStateOf<TaxSettings?>(null) }
    LaunchedEffect(taxRepository) { taxRepository.observe().collect { taxSettings = it } }
    val taxRowLabel = stringResource(R.string.more_tax)
    val backupRowLabel = stringResource(R.string.more_backup)
    val taxRowValue = taxRowValue(taxSettings, taxCategories)
    var biometricEnrolled by remember { mutableStateOf(false) }
    var stayUnlockedInBackground by remember { mutableStateOf(false) }
    val biometricCapable = activity != null && BiometricAuthenticator.isAvailable(activity)
    var defaultCategoryId by remember { mutableStateOf("food") }
    var themeMode by remember { mutableStateOf(ThemeMode.SYSTEM) }
    var languageTag by remember { mutableStateOf(AppLanguage.DEFAULT.tag) }
    var toast by remember { mutableStateOf<ProToastData?>(null) }

    fun showNote(textRes: Int) {
        toast = ProToastData(ProToastKind.Note, context.getString(textRes))
    }
    val cloudRow = cloudSyncRow(drive, cloudStatus)
    // Read here, so that the page opens with what is known already.
    val accountUi = rememberAccountUi(displayName, profile.savedPicture, drive)
    // Mirrors the stored choice synchronously: setEnabled persists in a coroutine that can land after ON_RESUME.
    var notificationsStored by remember { mutableStateOf(notificationsController.isEnabled()) }

    fun shownNotifications() = NotificationToggle.shown(notificationsStored, NotificationPermission.isGranted(context))
    var notificationsOn by remember { mutableStateOf(shownNotifications()) }
    var notificationsPendingEnable by rememberSaveable { mutableStateOf(false) }

    fun applyNotifications(on: Boolean) {
        notificationsStored = on
        notificationsOn = on
        scope.launch { notificationsController.setEnabled(on) }
    }
    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                applyNotifications(true)
            } else {
                showNote(R.string.notifications_permission_denied)
            }
        }

    // Shown when Reminders was turned on but notifications are blocked in system settings (REQ-PRD-2 R4).
    var remindersBlocked by rememberSaveable { mutableStateOf(false) }

    // Permission can change in system settings while More is in the background (REQ-NOTIF-1 R11, R12).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val permitted = NotificationPermission.isGranted(context)
        if (NotificationToggle.enableOnReturn(notificationsPendingEnable, permitted)) {
            applyNotifications(true)
        } else {
            notificationsOn = shownNotifications()
            if (notificationsPendingEnable) showNote(R.string.notifications_permission_denied)
        }
        notificationsPendingEnable = false
        if (remindersBlocked && permitted) remindersBlocked = false
    }

    // Reminders are local and separate from push (R22): the switch returns to off when permission is missing.
    var remindersOn by remember {
        mutableStateOf(remindersController.isEnabled() && NotificationPermission.isGranted(context))
    }

    fun applyReminders(on: Boolean) {
        remindersOn = on
        remindersController.setEnabled(on)
    }
    val reminderPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                applyReminders(true)
            } else {
                remindersOn = false
                remindersBlocked = true
                showNote(R.string.reminders_permission_denied)
            }
        }

    LaunchedEffect(pinConfigured) {
        if (pinConfigured != null) pinEnabled = pinConfigured
    }

    // displayName is seeded from initialDisplayName above so the profile card never flashes the
    // "Your profile" fallback on entry; this only catches the rare case where the app-level name
    // resolves after MoreFlow has already composed.
    LaunchedEffect(initialDisplayName) {
        if (!initialDisplayName.isNullOrBlank()) displayName = initialDisplayName
    }

    // Restoring a backup may bring another name (REQ-IE-2 R16).
    LaunchedEffect(dataFlows.isBackupOpen) {
        val name = (profileRepository.getDisplayName() as? Result.Success)?.data ?: return@LaunchedEffect
        if (name == displayName) return@LaunchedEffect
        displayName = name
        onDisplayNameChanged(name)
    }

    // Until it is known, opening the budget reads it again: a failed read is not "no budget".
    LaunchedEffect(step) {
        if (budget != BudgetOnScreen.Reading) return@LaunchedEffect
        when (val result = budgetRepository.getMonthlyBudget()) {
            is Result.Success -> budget = BudgetOnScreen.Known(result.data)
            is Result.Error -> Unit
        }
    }
    // They can also change on another phone (REQ-SYNC-3 R41).
    LaunchedEffect(Unit) { budgetRepository.observeMonthlyBudget().collect { budget = BudgetOnScreen.Known(it) } }
    LaunchedEffect(Unit) {
        currencyRepository.observeHomeCurrency().collect {
            selectedCurrency = it.code
            homeCurrencyCode = it
        }
    }
    LaunchedEffect(Unit) {
        defaultCategoryRepository.observeDefaultCategoryId().collect { id -> id?.let { defaultCategoryId = it } }
    }
    LaunchedEffect(Unit) {
        // Load home currency
        when (val result = currencyRepository.getSettings()) {
            is Result.Success -> {
                selectedCurrency = result.data.homeCurrency.code
                homeCurrencyCode = result.data.homeCurrency
            }
            is Result.Error -> Unit
        }
        // Load PIN status
        when (val result = pinAuthRepository.isPinConfigured()) {
            is Result.Success -> pinEnabled = result.data
            is Result.Error -> Unit
        }
        // Load biometric enrollment
        when (val result = pinAuthRepository.isBiometricEnrolled()) {
            is Result.Success -> biometricEnrolled = result.data
            is Result.Error -> Unit
        }
        // Load per-session unlock setting
        when (val result = pinAuthRepository.isStayUnlockedInBackgroundEnabled()) {
            is Result.Success -> stayUnlockedInBackground = result.data
            is Result.Error -> Unit
        }
        // Load theme
        when (val result = themeRepository.getThemeMode()) {
            is Result.Success -> themeMode = result.data
            is Result.Error -> Unit
        }
        // Load language
        when (val result = localeRepository.getLanguageTag()) {
            is Result.Success -> if (result.data.isNotBlank()) languageTag = result.data
            is Result.Error -> Unit
        }
        // Load app version
        try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            appVersion = packageInfo.versionName ?: "1.0.0"
        } catch (e: Exception) {
            appVersion = "1.0.0"
        }
    }

    val weekStartLabel = stringResource(R.string.week_starts_on)
    val weekStartValue = calendarStart.current?.let { weekdayName(it.firstDayOfWeek) }
    val monthStartLabel = stringResource(R.string.month_starts_on)
    val monthStartValue = calendarStart.current?.let { stringResource(SharedR.string.day_of_month, it.monthDay) }
    val remindersBlockedLabel = stringResource(R.string.reminders_blocked_label)
    val remindersBlockedAction = stringResource(R.string.reminders_blocked_action)
    val hubState =
        remember(
            selectedCurrency,
            displayName,
            pinEnabled,
            monthlyBudgetLabel,
            weekStartLabel,
            weekStartValue,
            monthStartLabel,
            monthStartValue,
            taxRowLabel,
            backupRowLabel,
            taxRowValue,
            appVersion,
            biometricEnrolled,
            biometricCapable,
            stayUnlockedInBackground,
            defaultCategoryId,
            themeMode,
            languageTag,
            cloudRow,
            notificationsOn,
            remindersOn,
            themeLightLabel,
            themeDarkLabel,
            themeSystemLabel,
        ) {
            previewMoreHub.copy(
                // No fictional-persona fallback (US-ONB-3: no name set -> a person icon, not "Maya").
                profile = previewMoreHub.profile.copy(initial = profileInitial(displayName), name = displayName),
                settings =
                    previewMoreHub.settings
                        .map { setting ->
                            when (setting.id) {
                                "currency" -> setting.copy(value = selectedCurrency)
                                "pin" -> setting.copy(value = if (pinEnabled) "On" else "Off")
                                "budget" -> setting.copy(value = monthlyBudgetLabel)
                                WEEK_START_ROW_ID -> setting.copy(label = weekStartLabel, value = weekStartValue)
                                MONTH_START_ROW_ID -> setting.copy(label = monthStartLabel, value = monthStartValue)
                                "backup" -> setting.copy(label = backupRowLabel)
                                "tax" -> setting.copy(label = taxRowLabel, value = taxRowValue)
                                "category" -> setting.copy(value = expenseCategoryLabel(defaultCategoryId))
                                "theme" ->
                                    setting.copy(
                                        value =
                                            themeModeLabel(
                                                themeMode,
                                                themeLightLabel,
                                                themeDarkLabel,
                                                themeSystemLabel,
                                            ),
                                    )
                                "language" -> setting.copy(value = AppLanguage.fromTag(languageTag).displayName)
                                CLOUD_SYNC_ROW_ID ->
                                    setting.copy(
                                        label = cloudRow?.label ?: setting.label,
                                        value = cloudRow?.value,
                                        cloud = cloudRow,
                                    )
                                "notifications" -> setting.copy(toggleOn = notificationsOn)
                                "reminders" -> setting.copy(toggleOn = remindersOn)
                                "version" -> setting.copy(value = appVersion)
                                else -> setting
                            }
                        }
                        // Biometric unlock is meaningless without PIN auth — insert it right after
                        // the PIN row only once PIN is on, instead of showing it always-but-disabled.
                        .flatMap { setting ->
                            if (setting.id == "reminders" && remindersBlocked) {
                                listOf(
                                    setting,
                                    MoreSettingRowUi(
                                        id = REMINDERS_BLOCKED_ROW_ID,
                                        icon = ProDuoGlyph.Bell,
                                        label = remindersBlockedLabel,
                                        group = MoreSettingGroup.Alerts,
                                        value = remindersBlockedAction,
                                        kind = MoreSettingKind.Nav,
                                    ),
                                )
                            } else if (setting.id == CLOUD_SYNC_ROW_ID) {
                                listOfNotNull(setting.takeIf { cloudRow != null })
                            } else if (setting.id == "pin" && pinEnabled) {
                                listOf(
                                    setting,
                                    MoreSettingRowUi(
                                        id = "biometric",
                                        icon = ProDuoGlyph.Fingerprint,
                                        label = "Biometric unlock",
                                        group = MoreSettingGroup.Security,
                                        kind = MoreSettingKind.Toggle,
                                        toggleOn = biometricEnrolled,
                                        enabled = biometricCapable,
                                    ),
                                    // Opt-in (default off, US-AUTH-4's "always re-lock" stays the
                                    // default) — on, an app-switch (background/foreground) no
                                    // longer re-prompts; only a real process restart or the
                                    // explicit "Lock now" below does.
                                    MoreSettingRowUi(
                                        id = "stayUnlocked",
                                        icon = ProDuoGlyph.Clock,
                                        label = "Stay unlocked while switching apps",
                                        group = MoreSettingGroup.Security,
                                        kind = MoreSettingKind.Toggle,
                                        toggleOn = stayUnlockedInBackground,
                                    ),
                                    MoreSettingRowUi(
                                        id = "lockNow",
                                        icon = ProDuoGlyph.Lock,
                                        label = "Lock now",
                                        group = MoreSettingGroup.Security,
                                        kind = MoreSettingKind.Nav,
                                    ),
                                )
                            } else {
                                listOf(setting)
                            }
                        },
            )
        }

    val profileActions =
        ProfileActions(
            onEditName = profileEditor::startNaming,
            onName = profileEditor::setName,
            onCancelName = profileEditor::stopNaming,
            onPicture = profileEditor::openPicker,
            onPickPhoto = { profileEditor.launchPhotoPicker() },
            onPickAvatar = profileEditor::pickAvatar,
            onRemovePicture = profileEditor::removePicture,
            onClosePicker = profileEditor::closePicker,
            onSaveName = {
                profileEditor.saveName { name ->
                    displayName = name
                    onDisplayNameChanged(name)
                }
            },
            crop = profileEditor.cropActions(),
        )
    LaunchedEffect(profile.notice) {
        when (val notice = profile.notice) {
            is ProfileNotice.Saved -> {
                googleProfile.profileSaved(notice.changes)
                toast = ProToastData(ProToastKind.Done, context.getString(R.string.more_profile_saved))
            }
            ProfileNotice.PictureNotSaved -> showNote(R.string.more_profile_save_failed)
            null -> return@LaunchedEffect
        }
        profileEditor.noticeShown()
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper),
    ) {
        AnimatedContent(
            targetState = shownStep,
            transitionSpec = {
                motion.stepTransition(
                    fromIndex = initialState.ordinal,
                    toIndex = targetState.ordinal,
                    reduceMotion = reduceMotion,
                    rtl = rtl,
                )
            },
            label = "moreStep",
        ) { target ->
            when (target) {
                MoreStep.Hub ->
                    MoreHubScreen(
                        state = hubState,
                        onEnterDrivePin = onEnterDrivePin,
                        profilePicture = profile.savedPicture,
                        onProfileClick = {
                            profileEditor.open(displayName, isAccount = true)
                            account.pages.open()
                        },
                        scrollState = hubScroll,
                        onFeatureClick = { id ->
                            when (id) {
                                "loan" -> onLoanClick()
                                "shared" -> onSharedClick()
                                "people" -> onPeopleClick()
                                "reports" -> onReportsClick()
                                "categories" -> step = MoreStep.Categories
                            }
                        },
                        onSettingClick = { id ->
                            when (id) {
                                "currency" -> step = MoreStep.Currency
                                "backup" -> dataFlows.onOpenBackup()
                                "clear" -> dataFlows.onOpen()
                                CLOUD_SYNC_ROW_ID -> isDriveOpen = true
                                "pin" -> if (pinEnabled) showPinManageSheet = true else onPinClick()
                                "budget" -> step = MoreStep.Budget
                                WEEK_START_ROW_ID -> calendarStart.openWeek()
                                MONTH_START_ROW_ID -> calendarStart.openMonth()
                                "tax" -> step = MoreStep.Tax
                                "category" -> step = MoreStep.DefaultCategory
                                "theme" -> step = MoreStep.Theme
                                "language" -> step = MoreStep.Language
                                REMINDERS_BLOCKED_ROW_ID -> {
                                    if (!NotificationPermission.openSystemSettings(context)) {
                                        showNote(R.string.notifications_permission_denied)
                                    }
                                }
                                "lockNow" -> onLockNowClick()
                            }
                        },
                        onSettingToggle = { id, on ->
                            if (id == "biometric" && biometricCapable) {
                                scope.launch {
                                    if (on) pinAuthRepository.enrollBiometric() else pinAuthRepository.clearBiometric()
                                    biometricEnrolled = on
                                }
                            } else if (id == CLOUD_SYNC_ROW_ID) {
                                driveController.setOffline(!on)
                            } else if (id == "notifications") {
                                val action =
                                    NotificationToggle.onToggle(
                                        on = on,
                                        needsRuntimeRequest = NotificationPermission.needsRuntimeRequest(context),
                                        needsSystemSettings = NotificationPermission.needsSystemSettings(context),
                                    )
                                when (action) {
                                    NotificationToggleAction.RequestPermission ->
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    NotificationToggleAction.OpenSystemSettings -> {
                                        notificationsPendingEnable = NotificationPermission.openSystemSettings(context)
                                        if (!notificationsPendingEnable) {
                                            showNote(R.string.notifications_permission_denied)
                                        }
                                    }
                                    NotificationToggleAction.Enable -> applyNotifications(true)
                                    NotificationToggleAction.Disable -> applyNotifications(false)
                                }
                            } else if (id == "reminders") {
                                when {
                                    !on -> applyReminders(false)
                                    NotificationPermission.needsRuntimeRequest(context) ->
                                        reminderPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    NotificationPermission.isGranted(context) -> applyReminders(true)
                                    else -> {
                                        remindersOn = false
                                        remindersBlocked = true
                                        showNote(R.string.reminders_permission_denied)
                                    }
                                }
                            } else if (id == "stayUnlocked") {
                                scope.launch {
                                    pinAuthRepository.setStayUnlockedInBackgroundEnabled(on)
                                    stayUnlockedInBackground = on
                                    onStayUnlockedInBackgroundChanged(on)
                                }
                            }
                        },
                        selectedTab = selectedTab,
                        onTabSelected = onTabSelected,
                        onAddClick = onAddClick,
                    )
                MoreStep.Account ->
                    YourAccountScreen(
                        state = accountUi,
                        google = google,
                        profile = profile,
                        page = account.pages.page,
                        actions =
                            AccountActions(
                                onCode = account.onCode,
                                onBack = {
                                    account.pages.close()
                                    profileEditor.close()
                                },
                                onBackup = dataFlows.onOpenBackup,
                                onCloudSync = { isDriveOpen = true },
                                onAllow = driveController::allowAccess,
                                onEnterPin = onEnterDrivePin,
                                onSignOut = account.onSignOut,
                                profile = profileActions,
                                page = rememberAccountPageActions(accountUi.account, account.pages),
                            ),
                    )
                MoreStep.Currency ->
                    features.currency.SettingsFlow(
                        selectedCode = selectedCurrency,
                        onSelect = { newCode ->
                            selectedCurrency = newCode
                            scope.launch {
                                saveHomeCurrency(newCode)
                                val newCurrency = CurrencyCode(newCode)
                                homeCurrencyCode = newCurrency
                                onCurrencyChanged(newCurrency)
                                googleProfile.profileSaved()
                            }
                        },
                        onBack = { step = MoreStep.Hub },
                    )
                MoreStep.Backup -> features.importExport.BackupFlow(onOpenSync = { isDriveOpen = true })
                MoreStep.Clear ->
                    features.importExport.ClearDataFlow(
                        host =
                            DataFlowHost(
                                hasPin = pinEnabled,
                                onOpenSync = { isDriveOpen = true },
                                onEnterCopyPin = onEnterDrivePin,
                                onUpdateApp = { StorePage.open(context) },
                            ) { onVerified, onCancel ->
                                AppPin(features, AuthR.string.pin_clear_verify_helper, onVerified, onCancel)
                            },
                    )
                MoreStep.DriveCopy -> DriveCopyPage(features, isPinOn = pinEnabled)
                MoreStep.Sync ->
                    features.sync.GoogleDrive(
                        onBack = { isDriveOpen = false },
                        confirm = { then -> if (pinEnabled) afterAppPin = then else then() },
                        onDeleteCopy = dataFlows.onOpenCopy,
                        onSignOut = account.onSignOut,
                        isSignOutOpen = account.isSignOutOpen,
                    )
                MoreStep.Categories ->
                    features.categories.CategoryListFlow(
                        onBack = { step = MoreStep.Hub },
                    )
                MoreStep.DefaultCategory ->
                    MoreDefaultCategoryScreen(
                        selectedCategoryId = defaultCategoryId,
                        onSelect = { categoryId ->
                            defaultCategoryId = categoryId
                            onDefaultCategoryChanged(categoryId)
                            scope.launch {
                                defaultCategoryRepository.setDefaultCategoryId(categoryId)
                            }
                        },
                        onBack = { step = MoreStep.Hub },
                    )
                MoreStep.Theme ->
                    MoreThemeScreen(
                        selectedMode = themeMode,
                        onSelect = { mode ->
                            themeMode = mode
                            onThemeModeChanged(mode)
                            scope.launch { themeRepository.setThemeMode(mode) }
                        },
                        onBack = { step = MoreStep.Hub },
                    )
                MoreStep.Language ->
                    MoreLanguageScreen(
                        selectedLanguage = AppLanguage.fromTag(languageTag),
                        onSelect = { language ->
                            languageTag = language.tag
                            // Persist first (synchronous SharedPrefs write inside), then recreate —
                            // attachBaseContext() re-reads the fresh value on the new Activity instance.
                            scope.launch {
                                localeRepository.setLanguageTag(language.tag)
                                onLanguageChanged()
                            }
                        },
                        onBack = { step = MoreStep.Hub },
                    )
                MoreStep.Budget ->
                    MoreBudgetScreen(
                        budget = budget,
                        homeCurrency = homeCurrencyCode,
                        onSave = { money ->
                            // On this flow's scope: leaving the screen must not stop a save half-way.
                            scope
                                .async {
                                    val isSaved = budgetRepository.setMonthlyBudget(money) is Result.Success
                                    if (isSaved) {
                                        budget = BudgetOnScreen.Known(money)
                                        onBudgetChanged(money)
                                    }
                                    isSaved
                                }.await()
                        },
                        month = BudgetMonth(rememberToday(), calendarStart::openMonth),
                        onBack = { step = MoreStep.Hub },
                    )
                MoreStep.Tax ->
                    MoreTaxScreen(
                        settings = taxSettings,
                        categories = taxCategories,
                        homeCurrency = homeCurrencyCode,
                        onSave = { settings ->
                            // On this flow's scope, as for the budget.
                            scope
                                .async {
                                    val isSaved = taxRepository.save(settings) is Result.Success
                                    if (isSaved) taxSettings = settings
                                    isSaved
                                }.await()
                        },
                        onBack = { step = MoreStep.Hub },
                    )
            }
        }

        ProBottomSheetHost(
            visible = showPinManageSheet,
            title = null,
            onClose = { showPinManageSheet = false },
        ) {
            PinManageSheetContent(
                onChange = {
                    showPinManageSheet = false
                    showPinChangeFlow = true
                },
                onDisable = {
                    showPinManageSheet = false
                    showDisablePinConfirm = true
                },
                onCancel = { showPinManageSheet = false },
            )
        }

        ProAlertDialog(
            visible = showDisablePinConfirm,
            icon = ProIconGlyph.Close,
            iconTint = colors.danger,
            iconBackground = colors.dangerTint,
            title = stringResource(AuthR.string.pin_disable_confirm_title),
            body = buildAnnotatedString { append(stringResource(AuthR.string.pin_disable_confirm_body)) },
            confirmLabel = stringResource(AuthR.string.pin_disable_confirm_action),
            onConfirm = {
                // Intent alone isn't authorization — the current PIN must be re-verified before
                // anything is actually turned off (US-AUTH-7).
                showDisablePinConfirm = false
                showDisablePinVerify = true
            },
            dismissLabel = stringResource(AuthR.string.pin_disable_confirm_cancel),
            onDismiss = { showDisablePinConfirm = false },
            confirmVariant = ProButtonVariant.Danger,
        )

        if (showDisablePinVerify) {
            features.auth.PinVerifyFlow(
                headingRes = AuthR.string.pin_disable_verify_heading,
                helperRes = AuthR.string.pin_disable_verify_helper,
                onVerified = {
                    scope.launch {
                        disablePin()
                        pinEnabled = false
                        showDisablePinVerify = false
                    }
                },
                onCancel = { showDisablePinVerify = false },
                modifier = Modifier,
            )
        }

        AppPinQuestion(features, afterAppPin, onClose = { afterAppPin = null })

        if (showPinChangeFlow) {
            features.auth.PinChangeFlow(
                onDone = {
                    showPinChangeFlow = false
                    toast = ProToastData(ProToastKind.Done, context.getString(AuthR.string.pin_change_success))
                },
                onCancel = { showPinChangeFlow = false },
                modifier = Modifier,
            )
        }

        ProToastHost(toast = toast, onDismiss = { toast = null })
    }
}

/** Backup, Clear data and Delete the Drive copy outlive the PIN lock and this screen, so they are opened outside it. */
class DataFlowsInMore(
    val isOpen: Boolean = false,
    val isCopyOpen: Boolean = false,
    val isBackupOpen: Boolean = false,
    val onOpenBackup: () -> Unit = {},
    val onOpen: () -> Unit = {},
    val onOpenCopy: (isUnfinished: Boolean) -> Unit = {},
)

/** Empty until it is known, so the row never reads "Off" while tax is on (REQ-LOG-2 R2). */
@Composable
private fun taxRowValue(
    settings: TaxSettings?,
    categories: TaxCategories,
): String? {
    val percent = settings?.usualPercent
    return when {
        settings == null -> null
        !settings.enabled || percent == null -> stringResource(R.string.more_tax_off)
        categories.ids.isEmpty() -> null
        settings.categoryIds.none { it in categories.ids } -> stringResource(R.string.more_tax_choose_category)
        else -> "$percent%"
    }
}

/** Change vs. disable choice for an already-enabled PIN (US-AUTH-7). */
@Composable
private fun PinManageSheetContent(
    onChange: () -> Unit,
    onDisable: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    androidx.compose.foundation.layout.Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement =
            androidx.compose.foundation.layout.Arrangement
                .spacedBy(dimens.space12),
    ) {
        ProButton(
            text = stringResource(AuthR.string.pin_manage_sheet_change),
            onClick = onChange,
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
        )
        ProButton(
            text = stringResource(AuthR.string.pin_manage_sheet_disable),
            onClick = onDisable,
            variant = ProButtonVariant.Danger,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
        )
        ProButton(
            text = stringResource(AuthR.string.pin_manage_sheet_cancel),
            onClick = onCancel,
            variant = ProButtonVariant.Secondary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
        )
    }
}

private fun themeModeLabel(
    mode: ThemeMode,
    lightLabel: String,
    darkLabel: String,
    systemLabel: String,
): String =
    when (mode) {
        ThemeMode.LIGHT -> lightLabel
        ThemeMode.DARK -> darkLabel
        ThemeMode.SYSTEM -> systemLabel
    }

@Preview(
    name = "More flow — hub",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun MoreFlowPreview() {
    ProExpenseTheme {
        MoreFlow(
            features = FeatureUiRegistry(),
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
            onLoanClick = {},
            onSharedClick = {},
        )
    }
}
