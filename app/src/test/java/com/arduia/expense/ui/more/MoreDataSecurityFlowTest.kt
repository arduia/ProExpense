package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.CalendarStartRepository
import com.arduia.expense.data.DefaultCategoryRepository
import com.arduia.expense.data.LocaleRepository
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.TaxSettingsRepository
import com.arduia.expense.data.ThemeRepository
import com.arduia.expense.feature.auth.DisablePinUseCase
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.feature.currency.CurrencyRepository
import com.arduia.expense.feature.currency.SaveHomeCurrencyUseCase
import com.arduia.expense.feature.notifications.NotificationSettingsStore
import com.arduia.expense.feature.notifications.NotificationsController
import com.arduia.expense.feature.notifications.PushRegistration
import com.arduia.expense.feature.notifications.ReminderScheduler
import com.arduia.expense.feature.notifications.ReminderStore
import com.arduia.expense.feature.notifications.RemindersController
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeCalendarStartRepository
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.mockk
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-MORE-2: the Data security banner and row, its master Online / Offline switch, and back to the hub. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class MoreDataSecurityFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun testModule() =
        module {
            single<ProfileRepository> { FakeProfileRepository() }
            single<CurrencyRepository> { FakeCurrencyRepository() }
            single { SaveHomeCurrencyUseCase(get()) }
            single<ThemeRepository> { FakeThemeRepository() }
            single<CalendarStartRepository> { FakeCalendarStartRepository() }
            single<LocaleRepository> { FakeLocaleRepository() }
            single<PinAuthRepository> { FakeGatingPinAuthRepository(pinConfigured = false) }
            single { DisablePinUseCase(get()) }
            single<BudgetRepository> { FakeBudgetRepository() }
            single<TaxSettingsRepository> { FakeTaxSettingsRepository() }
            single<DefaultCategoryRepository> { FakeDefaultCategoryRepository() }
            single {
                com.arduia.expense.testing
                    .fakeGoogleDrive()
            }
            single<com.arduia.expense.data.GoogleProfile> {
                com.arduia.expense.testing
                    .FakeGoogleProfile()
            }
            single<com.arduia.expense.data.ConnectivityModeRepository> { fakeConnectivity }
            single {
                NotificationsController(
                    store =
                        object : NotificationSettingsStore {
                            override fun isEnabled() = false

                            override fun setEnabled(enabled: Boolean) = Unit
                        },
                    registration =
                        object : PushRegistration {
                            override suspend fun setActive(active: Boolean) = Unit
                        },
                )
            }
            single {
                RemindersController(
                    store =
                        object : ReminderStore {
                            override fun isEnabled() = false

                            override fun setEnabled(enabled: Boolean) = Unit

                            override fun sentMarkers(): Set<String> = emptySet()

                            override fun markSent(markers: Set<String>) = Unit

                            override fun clearSent() = Unit
                        },
                    scheduler =
                        object : ReminderScheduler {
                            override fun setScheduled(scheduled: Boolean) = Unit
                        },
                    months = mockk(relaxed = true),
                )
            }
        }

    private fun setUpFlow() {
        fakeConnectivity.setOffline(false)
        rule.setContent {
            KoinApplication(application = { modules(testModule()) }) {
                ProExpenseTheme {
                    MoreFlow(
                        features = FeatureUiRegistry(),
                        selectedTab = HomeNavTab.More,
                        onTabSelected = {},
                        onAddClick = {},
                        onLoanClick = {},
                        onSharedClick = {},
                        pinConfigured = false,
                    )
                }
            }
        }
    }

    private fun systemBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    private fun openFromBanner() {
        rule.onNodeWithTag(DATA_SECURITY_BANNER_TAG).performClick()
        rule.waitForIdle()
    }

    // REQ-MORE-2 C1, C9: with nothing connected the banner and the row read Local; the banner opens the screen.
    @Test
    fun c1_c9_hubReadsLocal_andBannerOpensTheScreen() {
        setUpFlow()
        rule.onNodeWithTag(DATA_SECURITY_BANNER_TAG).assertIsDisplayed()
        rule.onAllNodesWithText("Local").assertCountEquals(2)

        openFromBanner()

        rule.onNodeWithText("Online mode").assertIsDisplayed()
    }

    // REQ-MORE-2 C3: the switch flips the stored master flag, the status says Offline at once, and the hub follows.
    @Test
    fun c3_switchingOffline_updatesStoredFlagStatusAndHubRow() {
        setUpFlow()
        openFromBanner()

        rule.onNodeWithText("Online mode").performClick()
        rule.waitForIdle()

        assert(fakeConnectivity.offline.value) { "switch must store offline" }
        rule.onNodeWithText("Offline").assertIsDisplayed()

        systemBack()
        rule.waitForIdle()
        rule.onNodeWithText("Offline · Local").performScrollTo().assertExists()
    }

    // REQ-MORE-2 R5: switching back is one tap and restores Online.
    @Test
    fun r5_switchingBackOnline_restoresOnline() {
        setUpFlow()
        openFromBanner()
        rule.onNodeWithText("Online mode").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Online mode").performClick()
        rule.waitForIdle()

        assert(!fakeConnectivity.offline.value)
        rule.onNodeWithText("Online").assertIsDisplayed()
    }

    // REQ-MORE-2 C8: system back from the screen returns to the More hub, not Home.
    @Test
    fun c8_systemBack_returnsToHub() {
        setUpFlow()
        openFromBanner()

        systemBack()
        rule.waitForIdle()

        rule.onNodeWithText("Online mode").assertDoesNotExist()
        rule.onNodeWithTag(DATA_SECURITY_BANNER_TAG).assertIsDisplayed()
    }
}
