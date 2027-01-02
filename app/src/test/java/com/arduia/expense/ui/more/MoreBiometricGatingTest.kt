package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.arduia.expense.data.AccountCloud
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.CalendarStartRepository
import com.arduia.expense.data.DefaultCategoryRepository
import com.arduia.expense.data.LocaleRepository
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.TaxSettingsRepository
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.data.ThemeRepository
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.Money
import com.arduia.expense.feature.auth.DisablePinUseCase
import com.arduia.expense.feature.auth.PinAuthRepository
import com.arduia.expense.feature.currency.CurrencyRepository
import com.arduia.expense.feature.currency.CurrencySettings
import com.arduia.expense.feature.currency.SaveHomeCurrencyUseCase
import com.arduia.expense.feature.notifications.NotificationSettingsStore
import com.arduia.expense.feature.notifications.NotificationsController
import com.arduia.expense.feature.notifications.PushRegistration
import com.arduia.expense.feature.notifications.ReminderScheduler
import com.arduia.expense.feature.notifications.ReminderStore
import com.arduia.expense.feature.notifications.RemindersController
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.testing.FakeAccountCloud
import com.arduia.expense.testing.FakeAccounts
import com.arduia.expense.testing.FakeCalendarStartRepository
import com.arduia.expense.testing.FakeDrivePin
import com.arduia.expense.testing.fakeGoogleDrive
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * US-AUTH-6 Scenario 1 — "Enabling requires PIN first": this build's actual implementation
 * doesn't show a disabled biometric toggle or an error message on tap (the story's literal AC
 * text); instead the row is omitted entirely from More's settings list until PIN is on (see
 * MoreFlow.kt's `flatMap` — "insert it right after the PIN row only once PIN is on, instead of
 * showing it always-but-disabled"). This test covers the actual behavior: biometric unlock is
 * unreachable without PIN, just via row-omission rather than a blocked tap.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class MoreBiometricGatingTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun testModule(pinConfigured: Boolean) =
        module {
            single<ProfileRepository> { FakeProfileRepository() }
            single<CurrencyRepository> { FakeCurrencyRepository() }
            single { SaveHomeCurrencyUseCase(get()) }
            single<ThemeRepository> { FakeThemeRepository() }
            single<CalendarStartRepository> { FakeCalendarStartRepository() }
            single<LocaleRepository> { FakeLocaleRepository() }
            single<PinAuthRepository> { FakeGatingPinAuthRepository(pinConfigured = pinConfigured) }
            single { DisablePinUseCase(get()) }
            single<BudgetRepository> { FakeBudgetRepository() }
            single<TaxSettingsRepository> { FakeTaxSettingsRepository() }
            single<DefaultCategoryRepository> { FakeDefaultCategoryRepository() }
            single { fakeGoogleDrive() }
            single<AccountRepository> { FakeAccounts() }
            single<AccountCloud> { FakeAccountCloud() }
            single { FakeDrivePin().controller }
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

    private fun renderMoreFlow(pinConfigured: Boolean) {
        rule.setContent {
            KoinApplication(application = { modules(testModule(pinConfigured)) }) {
                ProExpenseTheme {
                    MoreFlow(
                        features = FeatureUiRegistry(),
                        selectedTab = HomeNavTab.More,
                        onTabSelected = {},
                        onAddClick = {},
                        onLoanClick = {},
                        onSharedClick = {},
                        pinConfigured = pinConfigured,
                    )
                }
            }
        }
    }

    @Test
    fun biometricRow_hidden_whenPinNotConfigured() {
        renderMoreFlow(pinConfigured = false)

        rule.onNodeWithText("Biometric unlock").assertDoesNotExist()
    }

    @Test
    fun biometricRow_shown_whenPinConfigured() {
        renderMoreFlow(pinConfigured = true)

        rule.onNodeWithText("Biometric unlock").performScrollTo().assertIsDisplayed()
    }
}

internal class FakeCurrencyRepository : CurrencyRepository {
    override suspend fun getSettings(): Result<CurrencySettings> = Result.Success(CurrencySettings(CurrencyCode("USD")))

    override fun observeHomeCurrency(): Flow<CurrencyCode> = emptyFlow()

    override suspend fun setHomeCurrency(currency: CurrencyCode): Result<Unit> = Result.Success(Unit)
}

internal class FakeThemeRepository : ThemeRepository {
    override suspend fun getThemeMode(): Result<ThemeMode> = Result.Success(ThemeMode.SYSTEM)

    override suspend fun setThemeMode(mode: ThemeMode): Result<Unit> = Result.Success(Unit)
}

internal class FakeLocaleRepository : LocaleRepository {
    override suspend fun getLanguageTag(): Result<String> = Result.Success("en")

    override suspend fun setLanguageTag(languageTag: String): Result<Unit> = Result.Success(Unit)
}

internal class FakeBudgetRepository : BudgetRepository {
    override suspend fun getMonthlyBudget(): Result<Money?> = Result.Success(null)

    override fun observeMonthlyBudget(): Flow<Money?> = emptyFlow()

    override suspend fun setMonthlyBudget(money: Money?): Result<Unit> = Result.Success(Unit)
}

internal class FakeDefaultCategoryRepository : DefaultCategoryRepository {
    override suspend fun getDefaultCategoryId(): Result<String?> = Result.Success("food")

    override fun observeDefaultCategoryId(): Flow<String?> = flowOf("food")

    override suspend fun setDefaultCategoryId(categoryId: String?): Result<Unit> = Result.Success(Unit)
}

/** Only the methods MoreFlow's initial load actually calls need real behavior. */
internal class FakeGatingPinAuthRepository(
    private val pinConfigured: Boolean,
    private val pin: String? = null,
) : PinAuthRepository {
    override suspend fun isPinConfigured(): Result<Boolean> = Result.Success(pinConfigured)

    override suspend fun setPin(pin: String): Result<Unit> = Result.Success(Unit)

    override suspend fun verifyPin(pin: String): Result<Boolean> = Result.Success(pin == this.pin)

    override suspend fun clearPin(): Result<Unit> = Result.Success(Unit)

    override suspend fun setSecurityQuestion(
        questionId: String,
        answer: String,
    ): Result<Unit> = Result.Success(Unit)

    override suspend fun getSecurityQuestionId(): Result<String?> = Result.Success(null)

    override suspend fun verifySecurityAnswer(answer: String): Result<Boolean> = Result.Success(false)

    override suspend fun isBiometricEnrolled(): Result<Boolean> = Result.Success(false)

    override suspend fun enrollBiometric(): Result<Unit> = Result.Success(Unit)

    override suspend fun clearBiometric(): Result<Unit> = Result.Success(Unit)

    override suspend fun isStayUnlockedInBackgroundEnabled(): Result<Boolean> = Result.Success(false)

    override suspend fun setStayUnlockedInBackgroundEnabled(enabled: Boolean): Result<Unit> = Result.Success(Unit)

    override suspend fun getFailedAttemptCount(): Result<Long> = Result.Success(0)

    override suspend fun incrementFailedAttempts(): Result<Unit> = Result.Success(Unit)

    override suspend fun resetFailedAttempts(): Result<Unit> = Result.Success(Unit)

    override suspend fun getLockoutUntilMs(): Result<Long?> = Result.Success(null)

    override suspend fun setLockoutUntilMs(lockedUntilMs: Long): Result<Unit> = Result.Success(Unit)
}

internal val fakeConnectivity: com.arduia.expense.data.ConnectivityModeRepository =
    object : com.arduia.expense.data.ConnectivityModeRepository {
        override val offline = kotlinx.coroutines.flow.MutableStateFlow(false)

        override fun setOffline(offline: Boolean) {
            this.offline.value = offline
        }
    }
