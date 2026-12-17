package com.arduia.expense.ui.more

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.arduia.expense.data.BudgetRepository
import com.arduia.expense.data.DefaultCategoryRepository
import com.arduia.expense.data.LocaleRepository
import com.arduia.expense.data.MergeReport
import com.arduia.expense.data.ProfileRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncAccountRepository
import com.arduia.expense.data.SyncAccountState
import com.arduia.expense.data.SyncDataRepository
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.data.SyncStatus
import com.arduia.expense.data.SyncStatusRepository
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
import com.arduia.expense.feature.sync.AutoSyncControl
import com.arduia.expense.feature.sync.ConnectDriveAccountUseCase
import com.arduia.expense.feature.sync.DisconnectDriveAccountUseCase
import com.arduia.expense.feature.sync.DriveAccount
import com.arduia.expense.feature.sync.DriveAuthManager
import com.arduia.expense.feature.sync.DriveRemoteDataSource
import com.arduia.expense.feature.sync.RemoteFile
import com.arduia.expense.feature.sync.SyncController
import com.arduia.expense.feature.sync.SyncEngine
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
            single<LocaleRepository> { FakeLocaleRepository() }
            single<PinAuthRepository> { FakeGatingPinAuthRepository(pinConfigured = pinConfigured) }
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

    private fun renderMoreFlow(pinConfigured: Boolean) {
        rule.setContent {
            KoinApplication(application = { modules(testModule(pinConfigured)) }) {
                ProExpenseTheme {
                    MoreFlow(
                        features = FeatureUiRegistry(),
                        selectedTab = HomeNavTab.More,
                        onTabSelected = {},
                        onAddClick = {},
                        onDebtClick = {},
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

        rule.onNodeWithText("Biometric unlock").assertIsDisplayed()
    }
}

internal class FakeProfileRepository : ProfileRepository {
    override suspend fun setDisplayName(name: String): Result<Unit> = Result.Success(Unit)

    override suspend fun getDisplayName(): Result<String> = Result.Success("Maya")

    override suspend fun isOnboardingComplete(): Result<Boolean> = Result.Success(true)

    override suspend fun setOnboardingComplete(): Result<Unit> = Result.Success(Unit)
}

internal class FakeCurrencyRepository : CurrencyRepository {
    override suspend fun getSettings(): Result<CurrencySettings> = Result.Success(CurrencySettings(CurrencyCode("USD")))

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

    override suspend fun setMonthlyBudget(money: Money?): Result<Unit> = Result.Success(Unit)
}

internal class FakeDefaultCategoryRepository : DefaultCategoryRepository {
    override suspend fun getDefaultCategoryId(): Result<String?> = Result.Success("food")

    override suspend fun setDefaultCategoryId(categoryId: String?): Result<Unit> = Result.Success(Unit)
}

internal class FakeSyncAccountRepository : SyncAccountRepository {
    override suspend fun getState(): Result<SyncAccountState> =
        Result.Success(
            SyncAccountState(isConnected = false, connectedAccountEmail = null, lastSyncAtEpochMillis = null),
        )

    override suspend fun setConnected(accountEmail: String): Result<Unit> = Result.Success(Unit)

    override suspend fun setDisconnected(): Result<Unit> = Result.Success(Unit)

    override suspend fun setLastSyncAt(epochMillis: Long): Result<Unit> = Result.Success(Unit)
}

/** Only the methods MoreFlow's initial load actually calls need real behavior. */
internal class FakeGatingPinAuthRepository(
    private val pinConfigured: Boolean,
) : PinAuthRepository {
    override suspend fun isPinConfigured(): Result<Boolean> = Result.Success(pinConfigured)

    override suspend fun setPin(pin: String): Result<Unit> = Result.Success(Unit)

    override suspend fun verifyPin(pin: String): Result<Boolean> = Result.Success(false)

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

internal fun fakeSyncController(): SyncController {
    val account = FakeSyncAccountRepository()
    val flow = kotlinx.coroutines.flow.MutableStateFlow(SyncStatus())
    val status =
        object : SyncStatusRepository {
            override val status = flow

            override fun setAuto(enabled: Boolean) = Unit

            override fun setWifiOnly(wifiOnly: Boolean) = Unit

            override fun recordSuccess(
                sent: Int,
                received: Int,
                atEpochMillis: Long,
            ) = Unit

            override fun recordFailure(
                kind: SyncFailureKind,
                atEpochMillis: Long,
            ) = Unit

            override fun reset() = Unit
        }
    val remote =
        object : DriveRemoteDataSource {
            override suspend fun listFiles(): Result<List<RemoteFile>> = Result.Success(emptyList())

            override suspend fun download(fileId: String): Result<ByteArray> = Result.Success(ByteArray(0))

            override suspend fun upload(
                name: String,
                existingFileId: String?,
                bytes: ByteArray,
            ): Result<RemoteFile> = Result.Success(RemoteFile("id", name))
        }
    val data =
        object : SyncDataRepository {
            override suspend fun exportFiles(): Result<Map<String, String>> = Result.Success(emptyMap())

            override suspend fun mergeRemote(files: Map<String, String>): Result<MergeReport> {
                val report = MergeReport(0, 0)
                return Result.Success(report)
            }

            override fun observeChangeToken() = kotlinx.coroutines.flow.emptyFlow<Long>()
        }
    val auth =
        object : DriveAuthManager {
            override suspend fun signIn(): Result<DriveAccount> = Result.Success(DriveAccount("a@b.c"))

            override suspend fun signOut(): Result<Unit> = Result.Success(Unit)
        }
    val control =
        object : AutoSyncControl {
            override fun apply(
                autoEnabled: Boolean,
                wifiOnly: Boolean,
            ) = Unit

            override fun scheduleSoon(wifiOnly: Boolean) = Unit
        }
    return SyncController(
        scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default),
        account = account,
        status = status,
        engine = SyncEngine(remote, data, status, account, fakeConnectivity) { 0L },
        connectDrive = ConnectDriveAccountUseCase(auth, account),
        disconnectDrive = DisconnectDriveAccountUseCase(auth, account),
        autoControl = control,
        connectivity = fakeConnectivity,
    )
}
