package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.DefaultCategoryRepository
import com.arduia.expense.data.LocaleRepository
import com.arduia.expense.data.ProfileRepository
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
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** REQ-NAV-1 C2 (R3, R4): back from a More sub-screen returns to the More hub, not Home. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class MoreFlowBackTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun testModule() =
        module {
            single<ProfileRepository> { FakeProfileRepository() }
            single<CurrencyRepository> { FakeCurrencyRepository() }
            single { SaveHomeCurrencyUseCase(get()) }
            single<ThemeRepository> { FakeThemeRepository() }
            single<LocaleRepository> { FakeLocaleRepository() }
            single<PinAuthRepository> { FakeGatingPinAuthRepository(pinConfigured = false) }
            single { DisablePinUseCase(get()) }
            single<BudgetRepository> { FakeBudgetRepository() }
            single<DefaultCategoryRepository> { FakeDefaultCategoryRepository() }
            single { fakeSyncController() }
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
                )
            }
        }

    private fun systemBack() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun c2_languageStep_systemBack_returnsToHub() {
        var tabChanges = 0
        rule.setContent {
            KoinApplication(application = { modules(testModule()) }) {
                ProExpenseTheme {
                    MoreFlow(
                        features = FeatureUiRegistry(),
                        selectedTab = HomeNavTab.More,
                        onTabSelected = { tabChanges++ },
                        onAddClick = {},
                        onDebtClick = {},
                        onSharedClick = {},
                        pinConfigured = false,
                    )
                }
            }
        }
        rule.onNodeWithText("Language").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
        rule.onNodeWithText("ไทย").assertIsDisplayed()

        systemBack()
        rule.waitForIdle()

        rule.onNodeWithText("ไทย").assertDoesNotExist()
        rule.onNodeWithText("Language").assertIsDisplayed()
        assert(tabChanges == 0) { "back from a sub-step must not switch tabs" }
    }
}
