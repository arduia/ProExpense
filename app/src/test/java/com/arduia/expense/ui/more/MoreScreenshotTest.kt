package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.feature.currency.ui.MoreCurrencyScreen
import com.arduia.expense.feature.currency.ui.preview.previewMoreCurrencies
import com.arduia.expense.feature.importexport.ui.MoreClearScreen
import com.arduia.expense.feature.importexport.ui.MoreExportScreen
import com.arduia.expense.feature.importexport.ui.MoreImportScreen
import com.arduia.expense.feature.importexport.ui.preview.previewMoreClearOptions
import com.arduia.expense.feature.importexport.ui.preview.previewMoreExportFiles
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportEmpty
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportError
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportLocked
import com.arduia.expense.feature.importexport.ui.preview.previewMoreImportPicked
import com.arduia.expense.feature.sync.SyncResultSummary
import com.arduia.expense.feature.sync.SyncUiState
import com.arduia.expense.feature.sync.ui.MoreSyncScreen
import com.arduia.expense.testing.ScreenshotTests
import com.arduia.expense.testing.captureRoboImageWithTolerance
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.preview.MoreSettingKind
import com.arduia.expense.ui.preview.MoreSettingRowUi
import com.arduia.expense.ui.preview.previewMoreHub
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ScreenshotTests::class)
class MoreScreenshotTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun capture(
        darkTheme: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        composeTestRule.setContent {
            ProExpenseTheme(darkTheme = darkTheme) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(ProExpenseTheme.colors.paper),
                ) {
                    content()
                }
            }
        }
        composeTestRule.onRoot().captureRoboImageWithTolerance()
    }

    @Test
    fun more_hub() =
        capture {
            MoreHubScreen(
                state = previewMoreHub,
                onFeatureClick = {},
                onSettingClick = {},
                onSettingToggle = { _, _ -> },
                selectedTab = HomeNavTab.More,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun more_hub_dark() =
        capture(darkTheme = true) {
            MoreHubScreen(
                state = previewMoreHub,
                onFeatureClick = {},
                onSettingClick = {},
                onSettingToggle = { _, _ -> },
                selectedTab = HomeNavTab.More,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun edge_more_hub_pin_on() =
        capture {
            MoreHubScreen(
                state =
                    previewMoreHub.copy(
                        settings =
                            previewMoreHub.settings.flatMap { setting ->
                                when (setting.id) {
                                    "pin" ->
                                        listOf(
                                            setting.copy(value = "On"),
                                            MoreSettingRowUi(
                                                id = "biometric",
                                                icon = ProIconGlyph.Fingerprint,
                                                label = "Biometric unlock",
                                                kind = MoreSettingKind.Toggle,
                                                toggleOn = true,
                                                enabled = true,
                                            ),
                                            MoreSettingRowUi(
                                                id = "stayUnlocked",
                                                icon = ProIconGlyph.Clock,
                                                label = "Stay unlocked while switching apps",
                                                kind = MoreSettingKind.Toggle,
                                                toggleOn = false,
                                            ),
                                            MoreSettingRowUi(
                                                id = "lockNow",
                                                icon = ProIconGlyph.Lock,
                                                label = "Lock now",
                                                kind = MoreSettingKind.Nav,
                                            ),
                                        )
                                    else -> listOf(setting)
                                }
                            },
                    ),
                onFeatureClick = {},
                onSettingClick = {},
                onSettingToggle = { _, _ -> },
                selectedTab = HomeNavTab.More,
                onTabSelected = {},
                onAddClick = {},
            )
        }

    @Test
    fun more_default_category() =
        capture {
            MoreDefaultCategoryScreen(
                selectedCategoryId = "food",
                onSelect = {},
                onBack = {},
            )
        }

    @Test
    fun more_default_category_dark() =
        capture(darkTheme = true) {
            MoreDefaultCategoryScreen(
                selectedCategoryId = "food",
                onSelect = {},
                onBack = {},
            )
        }

    @Test
    fun more_currency() =
        capture {
            MoreCurrencyScreen(
                items = previewMoreCurrencies,
                selectedCode = "USD",
                onSave = {},
                onBack = {},
            )
        }

    @Test
    fun more_currency_dark() =
        capture(darkTheme = true) {
            MoreCurrencyScreen(
                items = previewMoreCurrencies,
                selectedCode = "USD",
                onSave = {},
                onBack = {},
            )
        }

    @Test
    fun more_language() =
        capture {
            MoreLanguageScreen(
                selectedLanguage = com.arduia.expense.ui.design.AppLanguage.ENGLISH,
                onSelect = {},
                onBack = {},
            )
        }

    @Test
    fun more_language_dark() =
        capture(darkTheme = true) {
            MoreLanguageScreen(
                selectedLanguage = com.arduia.expense.ui.design.AppLanguage.ENGLISH,
                onSelect = {},
                onBack = {},
            )
        }

    @Test
    fun more_theme() =
        capture {
            MoreThemeScreen(
                selectedMode = com.arduia.expense.data.ThemeMode.SYSTEM,
                onSelect = {},
                onBack = {},
            )
        }

    @Test
    fun more_theme_dark() =
        capture(darkTheme = true) {
            MoreThemeScreen(
                selectedMode = com.arduia.expense.data.ThemeMode.SYSTEM,
                onSelect = {},
                onBack = {},
            )
        }

    @Test
    fun more_export() =
        capture {
            MoreExportScreen(
                files = previewMoreExportFiles,
                onExport = {},
                onBack = {},
            )
        }

    @Test
    fun more_export_dark() =
        capture(darkTheme = true) {
            MoreExportScreen(
                files = previewMoreExportFiles,
                onExport = {},
                onBack = {},
            )
        }

    @Test
    fun more_export_password_set() =
        capture {
            MoreExportScreen(
                files = previewMoreExportFiles,
                onExport = {},
                onBack = {},
                password = "s3cret",
            )
        }

    @Test
    fun more_export_json_format() =
        capture {
            MoreExportScreen(
                files = previewMoreExportFiles,
                onExport = {},
                onBack = {},
                formatIndex = 1,
            )
        }

    @Test
    fun more_import_empty() =
        capture {
            MoreImportScreen(
                state = previewMoreImportEmpty,
                onChooseFile = {},
                onImport = {},
                onBack = {},
            )
        }

    @Test
    fun more_import_empty_dark() =
        capture(darkTheme = true) {
            MoreImportScreen(
                state = previewMoreImportEmpty,
                onChooseFile = {},
                onImport = {},
                onBack = {},
            )
        }

    @Test
    fun more_import_picked() =
        capture {
            MoreImportScreen(
                state = previewMoreImportPicked,
                onChooseFile = {},
                onImport = {},
                onBack = {},
            )
        }

    @Test
    fun more_import_error() =
        capture {
            MoreImportScreen(
                state = previewMoreImportError,
                onChooseFile = {},
                onImport = {},
                onBack = {},
            )
        }

    @Test
    fun more_import_locked() =
        capture {
            MoreImportScreen(
                state = previewMoreImportLocked,
                onChooseFile = {},
                onImport = {},
                onBack = {},
            )
        }

    @Test
    fun more_clear() =
        capture {
            MoreClearScreen(
                options = previewMoreClearOptions,
                checkedIds = setOf("expenses"),
                onToggle = {},
                onClear = {},
                onBack = {},
            )
        }

    @Test
    fun more_clear_dark() =
        capture(darkTheme = true) {
            MoreClearScreen(
                options = previewMoreClearOptions,
                checkedIds = setOf("expenses"),
                onToggle = {},
                onClear = {},
                onBack = {},
            )
        }

    @Test
    fun more_sync_not_connected() =
        capture {
            MoreSyncScreen(
                state = SyncUiState.NotConnected,
                lastSyncedLabel = null,
                onConnect = {},
                onSyncNow = {},
                onDisconnect = {},
                onAutoChange = {},
                onWifiOnlyChange = {},
                onBack = {},
            )
        }

    @Test
    fun more_hub_data_security_local() =
        capture {
            hubWith(DataSecurityUiState(false, DriveDestinationUi.NotConnected))
        }

    @Test
    fun more_hub_data_security_drive() =
        capture {
            hubWith(DataSecurityUiState(false, DriveDestinationUi.Connected("siti@example.com")))
        }

    @Test
    fun more_hub_data_security_offline_dark() =
        capture(darkTheme = true) {
            hubWith(DataSecurityUiState(true, DriveDestinationUi.NotConnected))
        }

    @Test
    fun more_hub_data_security_loading() =
        capture {
            hubWith(DataSecurityUiState(false, DriveDestinationUi.Loading))
        }

    @Test
    fun more_data_security_loading() =
        capture {
            MoreDataSecurityScreen(DataSecurityUiState(false, DriveDestinationUi.Loading), {}, {})
        }

    @Composable
    private fun hubWith(dataSecurity: DataSecurityUiState) {
        MoreHubScreen(
            state = previewMoreHub,
            onFeatureClick = {},
            onSettingClick = {},
            onSettingToggle = { _, _ -> },
            selectedTab = HomeNavTab.More,
            onTabSelected = {},
            onAddClick = {},
            dataSecurity = dataSecurity,
        )
    }

    @Test
    fun more_data_security_local() =
        capture {
            MoreDataSecurityScreen(DataSecurityUiState(false, DriveDestinationUi.NotConnected), {}, {})
        }

    @Test
    fun more_data_security_drive_cloud() =
        capture {
            MoreDataSecurityScreen(DataSecurityUiState(false, DriveDestinationUi.Connected("siti@example.com")), {}, {})
        }

    @Test
    fun more_data_security_offline() =
        capture {
            MoreDataSecurityScreen(DataSecurityUiState(true, DriveDestinationUi.Connected("siti@example.com")), {}, {})
        }

    @Test
    fun more_data_security_offline_dark() =
        capture(darkTheme = true) {
            MoreDataSecurityScreen(DataSecurityUiState(true, DriveDestinationUi.NotConnected), {}, {})
        }

    @Test
    fun more_sync_idle() =
        capture {
            MoreSyncScreen(
                state =
                    SyncUiState.Connected(
                        "siti@example.com",
                        false,
                        true,
                        false,
                        SyncResultSummary(1_700_000_000_000, 3, 2, false, null),
                    ),
                lastSyncedLabel = "Last synced today 9:41 AM",
                onConnect = {},
                onSyncNow = {},
                onDisconnect = {},
                onAutoChange = {},
                onWifiOnlyChange = {},
                onBack = {},
            )
        }

    @Test
    fun more_sync_offline_paused() =
        capture {
            MoreSyncScreen(
                state =
                    SyncUiState.Connected(
                        "siti@example.com",
                        false,
                        true,
                        false,
                        SyncResultSummary(1_700_000_000_000, 3, 2, false, null),
                        offline = true,
                    ),
                lastSyncedLabel = "Last synced today 9:41 AM",
                onConnect = {},
                onSyncNow = {},
                onDisconnect = {},
                onAutoChange = {},
                onWifiOnlyChange = {},
                onBack = {},
            )
        }

    @Test
    fun more_sync_syncing() =
        capture {
            MoreSyncScreen(
                state =
                    SyncUiState.Connected(
                        "siti@example.com",
                        true,
                        true,
                        true,
                        SyncResultSummary(1_700_000_000_000, 3, 2, false, null),
                    ),
                lastSyncedLabel = "Last synced today 9:41 AM",
                onConnect = {},
                onSyncNow = {},
                onDisconnect = {},
                onAutoChange = {},
                onWifiOnlyChange = {},
                onBack = {},
            )
        }

    @Test
    fun more_sync_auto_on() =
        capture {
            MoreSyncScreen(
                state =
                    SyncUiState.Connected(
                        "siti@example.com",
                        true,
                        true,
                        false,
                        SyncResultSummary(1_700_000_000_000, 3, 2, false, null),
                    ),
                lastSyncedLabel = "Synced automatically · 2 min ago",
                onConnect = {},
                onSyncNow = {},
                onDisconnect = {},
                onAutoChange = {},
                onWifiOnlyChange = {},
                onBack = {},
            )
        }

    @Test
    fun more_sync_first_merge() =
        capture {
            MoreSyncScreen(
                state =
                    SyncUiState.Connected(
                        "siti@example.com",
                        false,
                        true,
                        false,
                        SyncResultSummary(1_700_000_000_000, 3, 2, true, null),
                    ),
                lastSyncedLabel = "Last synced today 9:41 AM",
                onConnect = {},
                onSyncNow = {},
                onDisconnect = {},
                onAutoChange = {},
                onWifiOnlyChange = {},
                onBack = {},
            )
        }

    @Test
    fun more_sync_paused_offline() =
        capture {
            MoreSyncScreen(
                state =
                    SyncUiState.Connected(
                        "siti@example.com",
                        true,
                        true,
                        false,
                        SyncResultSummary(1_700_000_000_000, 3, 2, false, SyncFailureKind.OFFLINE),
                    ),
                lastSyncedLabel = "Last successful sync today 9:41 AM",
                onConnect = {},
                onSyncNow = {},
                onDisconnect = {},
                onAutoChange = {},
                onWifiOnlyChange = {},
                onBack = {},
            )
        }

    @Test
    fun more_sync_reconnect() =
        capture {
            MoreSyncScreen(
                state =
                    SyncUiState.Connected(
                        "siti@example.com",
                        false,
                        true,
                        false,
                        SyncResultSummary(1_700_000_000_000, 3, 2, false, SyncFailureKind.SIGN_IN_EXPIRED),
                    ),
                lastSyncedLabel = "Last successful sync today 9:41 AM",
                onConnect = {},
                onSyncNow = {},
                onDisconnect = {},
                onAutoChange = {},
                onWifiOnlyChange = {},
                onBack = {},
            )
        }

    @Test
    fun more_sync_newer_version() =
        capture {
            MoreSyncScreen(
                state =
                    SyncUiState.Connected(
                        "siti@example.com",
                        false,
                        true,
                        false,
                        SyncResultSummary(1_700_000_000_000, 3, 2, false, SyncFailureKind.NEWER_VERSION),
                    ),
                lastSyncedLabel = "Last successful sync today 9:41 AM",
                onConnect = {},
                onSyncNow = {},
                onDisconnect = {},
                onAutoChange = {},
                onWifiOnlyChange = {},
                onBack = {},
            )
        }

    @Test
    fun more_sync_unreadable() =
        capture {
            MoreSyncScreen(
                state =
                    SyncUiState.Connected(
                        "siti@example.com",
                        false,
                        true,
                        false,
                        SyncResultSummary(1_700_000_000_000, 3, 2, false, SyncFailureKind.UNREADABLE),
                    ),
                lastSyncedLabel = "Last successful sync today 9:41 AM",
                onConnect = {},
                onSyncNow = {},
                onDisconnect = {},
                onAutoChange = {},
                onWifiOnlyChange = {},
                onBack = {},
            )
        }

    @Test
    fun more_budget_empty() =
        capture {
            MoreBudgetScreen(
                currentAmount = null,
                homeCurrency = CurrencyCode("USD"),
                onSave = {},
                onBack = {},
            )
        }

    @Test
    fun more_budget_empty_dark() =
        capture(darkTheme = true) {
            MoreBudgetScreen(
                currentAmount = null,
                homeCurrency = CurrencyCode("USD"),
                onSave = {},
                onBack = {},
            )
        }

    @Test
    fun more_budget_set() =
        capture {
            MoreBudgetScreen(
                currentAmount = "$2,500.00",
                homeCurrency = CurrencyCode("USD"),
                onSave = {},
                onBack = {},
            )
        }
}
