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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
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
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.arduia.expense.R
import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.ConnectivityModeRepository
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
import com.arduia.expense.feature.notifications.NotificationPermission
import com.arduia.expense.feature.notifications.NotificationToggle
import com.arduia.expense.feature.notifications.NotificationToggleAction
import com.arduia.expense.feature.notifications.NotificationsController
import com.arduia.expense.feature.notifications.RemindersController
import com.arduia.expense.feature.onboarding.ui.rememberGoogleProfileUi
import com.arduia.expense.feature.sync.GoogleDriveController
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.ui.googleDriveRowDetail
import com.arduia.expense.feature.sync.ui.googleDriveRowNotice
import com.arduia.expense.feature.sync.ui.googleDriveRowValue
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.AppLanguage
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.expenseCategoryLabel
import com.arduia.expense.ui.preview.MONTH_START_ROW_ID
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

private enum class MoreStep {
    Hub,
    Profile,
    Currency,
    Export,
    Import,
    Clear,
    Sync,
    DataSecurity,
    Categories,
    Budget,
    Tax,
    DefaultCategory,
    Theme,
    Language,
}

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
    val connectivity: ConnectivityModeRepository = koinInject()
    val offline by connectivity.offline.collectAsState()
    val googleProfile: GoogleProfile = koinInject()
    val google = rememberGoogleProfileUi(googleProfile)
    val notificationsController: NotificationsController = koinInject()
    val remindersController: RemindersController = koinInject()
    val themeLightLabel = stringResource(R.string.theme_light)
    val themeDarkLabel = stringResource(R.string.theme_dark)
    val themeSystemLabel = stringResource(R.string.theme_system)

    // Saveable: the More tab leaves composition while a pushed screen covers it (TD-UI-2 D2).
    var step by rememberSaveable { mutableStateOf(MoreStep.Hub) }
    val profile by profileEditor.state.collectAsState()
    // The editor alone says whether Your profile is open: it outlives the PIN lock, this step does not.
    // Google Drive lies over where it was opened from, so back finds the unsaved edits (REQ-SYNC-2 R9).
    var isDriveOpen by googleDriveOpen
    val shownStep =
        when {
            isDriveOpen -> MoreStep.Sync
            profile.isOpen -> MoreStep.Profile
            else -> step
        }
    BackHandler(enabled = shownStep != MoreStep.Hub) { step = MoreStep.Hub }
    // R6: back from Your profile finds More where it was left.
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
            AmountInput.formatMoney(it.amount.valueInCents, currencySymbol(homeCurrencyCode.code))
        } ?: "Off"
    var taxSettings by remember { mutableStateOf<TaxSettings?>(null) }
    LaunchedEffect(taxRepository) { taxRepository.observe().collect { taxSettings = it } }
    val taxRowLabel = stringResource(R.string.more_tax)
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
    val dataSecurity = DataSecurityUiState(offline = offline, drive = drive.asDestination())
    val dataSecurityOfflineFormat = stringResource(R.string.more_data_security_value_offline)
    val dataSecurityRowLabel = stringResource(R.string.more_data_security_row)
    val dataSecurityModeLabel = dataSecurity.mode?.let { dataSecurityModeLabel(it) }
    val dataSecurityRowValue =
        dataSecurityModeLabel?.let { if (offline) dataSecurityOfflineFormat.format(it) else it }
    val syncRowValue = googleDriveRowValue(drive)
    val syncRowDetail = googleDriveRowDetail(drive)
    val syncRowNotice = googleDriveRowNotice(drive)
    val hasGoogleDrive = drive != GoogleDriveUiState.Unavailable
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

    // Until it is known, opening the budget reads it again: a failed read is not "no budget".
    LaunchedEffect(step) {
        if (budget != BudgetOnScreen.Reading) return@LaunchedEffect
        when (val result = budgetRepository.getMonthlyBudget()) {
            is Result.Success -> budget = BudgetOnScreen.Known(result.data)
            is Result.Error -> Unit
        }
    }
    LaunchedEffect(Unit) {
        // Load display name
        when (val result = profileRepository.getDisplayName()) {
            is Result.Success -> displayName = result.data
            is Result.Error -> Unit
        }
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
        // Load default category
        when (val result = defaultCategoryRepository.getDefaultCategoryId()) {
            is Result.Success -> result.data?.let { defaultCategoryId = it }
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
            taxRowValue,
            appVersion,
            biometricEnrolled,
            biometricCapable,
            stayUnlockedInBackground,
            defaultCategoryId,
            themeMode,
            languageTag,
            syncRowValue,
            syncRowNotice,
            hasGoogleDrive,
            dataSecurityRowValue,
            dataSecurityRowLabel,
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
                                "sync" ->
                                    setting.copy(
                                        value = syncRowValue,
                                        detail = syncRowDetail,
                                        notice = syncRowNotice,
                                    )
                                "dataSecurity" ->
                                    setting.copy(label = dataSecurityRowLabel, value = dataSecurityRowValue)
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
                                        icon = ProIconGlyph.Bell,
                                        label = remindersBlockedLabel,
                                        value = remindersBlockedAction,
                                        kind = MoreSettingKind.Nav,
                                    ),
                                )
                            } else if (setting.id == "sync") {
                                listOfNotNull(setting.takeIf { hasGoogleDrive })
                            } else if (setting.id == "pin" && pinEnabled) {
                                listOf(
                                    setting,
                                    MoreSettingRowUi(
                                        id = "biometric",
                                        icon = ProIconGlyph.Fingerprint,
                                        label = "Biometric unlock",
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
                                        icon = ProIconGlyph.Clock,
                                        label = "Stay unlocked while switching apps",
                                        kind = MoreSettingKind.Toggle,
                                        toggleOn = stayUnlockedInBackground,
                                    ),
                                    MoreSettingRowUi(
                                        id = "lockNow",
                                        icon = ProIconGlyph.Lock,
                                        label = "Lock now",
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
            onName = profileEditor::setName,
            onPicture = profileEditor::openPicker,
            onPickPhoto = { profileEditor.launchPhotoPicker() },
            onPickAvatar = profileEditor::pickAvatar,
            onRemovePicture = profileEditor::removePicture,
            onClosePicker = profileEditor::closePicker,
            onSave = {
                val changes = profile.changes
                profileEditor.save { name ->
                    displayName = name
                    onDisplayNameChanged(name)
                    googleProfile.profileSaved(changes)
                }
            },
            onBack = profileEditor::close,
            onEditName = profileEditor::unlockName,
            crop = profileEditor.cropActions(),
        )
    LaunchedEffect(profile.justSaved) {
        if (profile.justSaved) {
            toast = ProToastData(ProToastKind.Done, context.getString(R.string.more_profile_saved))
            profileEditor.savedShown()
        }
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
                        dataSecurity = dataSecurity,
                        onDataSecurityClick = { step = MoreStep.DataSecurity },
                        profilePicture = profile.savedPicture,
                        onProfileClick = { profileEditor.open(displayName) },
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
                                "export" -> step = MoreStep.Export
                                "import" -> step = MoreStep.Import
                                "clear" -> step = MoreStep.Clear
                                "sync" -> isDriveOpen = true
                                "pin" -> if (pinEnabled) showPinManageSheet = true else onPinClick()
                                "budget" -> step = MoreStep.Budget
                                WEEK_START_ROW_ID -> calendarStart.openWeek()
                                MONTH_START_ROW_ID -> calendarStart.openMonth()
                                "tax" -> step = MoreStep.Tax
                                "category" -> step = MoreStep.DefaultCategory
                                "theme" -> step = MoreStep.Theme
                                "dataSecurity" -> step = MoreStep.DataSecurity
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
                MoreStep.Profile ->
                    MoreProfileScreen(
                        state = profile,
                        currencyCode = selectedCurrency,
                        actions = profileActions,
                        google = google,
                        drive = drive,
                        onOpenDrive = { isDriveOpen = true },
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
                MoreStep.Export ->
                    features.importExport.ExportFlow(
                        onBack = { step = MoreStep.Hub },
                    )
                MoreStep.Import ->
                    features.importExport.ImportFlow(
                        onBack = { step = MoreStep.Hub },
                    )
                MoreStep.Clear ->
                    features.importExport.ClearDataFlow(
                        onBack = { step = MoreStep.Hub },
                    )
                MoreStep.Sync ->
                    features.sync.GoogleDrive(
                        onBack = { isDriveOpen = false },
                        confirm = { then -> if (pinEnabled) afterAppPin = then else then() },
                    )
                MoreStep.DataSecurity ->
                    MoreDataSecurityScreen(
                        state = dataSecurity,
                        onOfflineChange = connectivity::setOffline,
                        onBack = { step = MoreStep.Hub },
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

        afterAppPin?.let { then ->
            features.auth.PinVerifyFlow(
                headingRes = AuthR.string.pin_disable_verify_heading,
                helperRes = AuthR.string.pin_drive_verify_helper,
                onVerified = {
                    afterAppPin = null
                    then()
                },
                onCancel = { afterAppPin = null },
                modifier = Modifier,
            )
        }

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

/** "Drive Cloud" means that records are kept there; a profile copy alone is not (REQ-SYNC-2 R13). */
internal fun GoogleDriveUiState.asDestination(): DriveDestinationUi =
    when (this) {
        GoogleDriveUiState.Unavailable -> DriveDestinationUi.Unavailable
        GoogleDriveUiState.Loading -> DriveDestinationUi.Loading
        is GoogleDriveUiState.SignedOut -> DriveDestinationUi.NotConnected
        is GoogleDriveUiState.SignedIn ->
            if (hasRecordSettings) DriveDestinationUi.Connected(email) else DriveDestinationUi.NotConnected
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
