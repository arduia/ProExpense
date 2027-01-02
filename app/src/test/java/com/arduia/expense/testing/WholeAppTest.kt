package com.arduia.expense.testing

import android.content.Context
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.arduia.expense.data.AccountBackup
import com.arduia.expense.data.AccountCopies
import com.arduia.expense.data.AccountRepository
import com.arduia.expense.data.AndroidKeyVault
import com.arduia.expense.data.ConnectRepository
import com.arduia.expense.data.GoogleProfile
import com.arduia.expense.data.KeyVault
import com.arduia.expense.data.SealedPlace
import com.arduia.expense.di.connectModule
import com.arduia.expense.di.personalDataModule
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.PhotoProcessor
import com.arduia.expense.feature.auth.di.authModule
import com.arduia.expense.feature.categories.di.categoriesModule
import com.arduia.expense.feature.currency.di.currencyModule
import com.arduia.expense.feature.history.di.historyModule
import com.arduia.expense.feature.importexport.di.importExportModule
import com.arduia.expense.feature.importexport.di.importExportPlatformModule
import com.arduia.expense.feature.loan.di.loanModule
import com.arduia.expense.feature.loan.di.loanPlatformModule
import com.arduia.expense.feature.loan.photo.AndroidPhotoProcessor
import com.arduia.expense.feature.logging.di.loggingModule
import com.arduia.expense.feature.notifications.NotificationDestination
import com.arduia.expense.feature.notifications.ReminderScheduler
import com.arduia.expense.feature.notifications.di.notificationsModule
import com.arduia.expense.feature.notifications.di.notificationsPlatformModule
import com.arduia.expense.feature.onboarding.di.onboardingModule
import com.arduia.expense.feature.plan.di.planModule
import com.arduia.expense.feature.reports.ReportFileProtector
import com.arduia.expense.feature.reports.di.reportsModule
import com.arduia.expense.feature.reports.di.reportsPlatformModule
import com.arduia.expense.feature.sharedcost.di.sharedCostModule
import com.arduia.expense.feature.sync.di.syncModule
import com.arduia.expense.feature.sync.di.syncPlatformModule
import com.arduia.expense.storage.AndroidPlatformKeyValueStore
import com.arduia.expense.storage.DatabaseDriverFactory
import com.arduia.expense.storage.ProExpenseCallback
import com.arduia.expense.storage.ProExpenseStorage
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.di.storageBindings
import com.arduia.expense.storage.repository.SqlDelightAccountRepository
import com.arduia.expense.storage.repository.SqlDelightConnectRepository
import com.arduia.expense.ui.ExpenseApp
import com.arduia.expense.ui.reports.ZipReportProtector
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Rule
import org.koin.android.ext.koin.androidContext
import org.koin.compose.KoinApplication
import org.koin.core.module.Module
import org.koin.dsl.binds
import org.koin.dsl.module

internal const val WAIT_MILLIS = 20_000L

/** One phone, with a plain database in memory. */
internal fun plainStorage(
    context: Context,
    preferences: String,
): ProExpenseStorage =
    ProExpenseStorage.create(
        driverFactory =
            mockk<DatabaseDriverFactory> {
                every { createDriver(any()) } answers {
                    AndroidSqliteDriver(
                        ProExpenseDatabase.Schema,
                        context,
                        name = null,
                        callback = ProExpenseCallback(),
                    )
                }
                every { deleteOldCopies() } returns Unit
            },
        keyManager = mockk { every { getOrCreateDatabaseKey() } returns ByteArray(1) },
        keyValueStore = AndroidPlatformKeyValueStore(context.getSharedPreferences(preferences, Context.MODE_PRIVATE)),
    )

/** The whole app with its real modules; only the encrypted database is swapped for a plain one. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
abstract class WholeAppTest {
    // The default one goes on in a worker thread after background work and races the main thread, unlike the app.
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>(StandardTestDispatcher())

    protected val context: Context = ApplicationProvider.getApplicationContext()
    protected val storage = plainStorage(context, "app")

    private val testModule =
        module {
            single { storage }
            single<KeyVault> { AndroidKeyVault(MemoryPlace()) }
            single { SqlDelightAccountRepository(storage.database, get()) } binds
                arrayOf(AccountRepository::class, AccountBackup::class, AccountCopies::class)
            single<ConnectRepository> { SqlDelightConnectRepository(storage.database, get(), get()) }
            single<ReminderScheduler> { mockk(relaxed = true) }
            single<ReportFileProtector> { ZipReportProtector() }
            single<PhotoProcessor> { AndroidPhotoProcessor() }
            single<GoogleProfile> { google }
        }

    internal val google = FakeGoogleProfile()

    protected var pendingDestination by mutableStateOf<NotificationDestination?>(null)

    protected var pendingContact by mutableStateOf<Uri?>(null)

    protected var restarts = 0

    protected fun open(
        overrides: Module = module { },
        setUp: Boolean = true,
        seed: suspend ProExpenseStorage.() -> Unit = {},
    ) {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        runBlocking {
            storage.seedDefaultCategories()
            if (setUp) storage.profileRepository.setOnboardingComplete()
            storage.currencySettingsRepository.setHomeCurrency(CurrencyCode("USD"))
            storage.seed()
        }
        rule.setContent {
            KoinApplication(application = {
                androidContext(context)
                modules(features + storageBindings + testModule + overrides)
            }) {
                ProExpenseTheme {
                    ExpenseApp(
                        pendingDestination = pendingDestination,
                        onDestinationHandled = { pendingDestination = null },
                        pendingContact = pendingContact,
                        onContactTaken = { pendingContact = null },
                        onStartedOver = { restarts++ },
                    )
                }
            }
        }
    }

    protected fun waitForHome() = rule.waitUntilExactlyOneExists(hasTestTag("home_list"), WAIT_MILLIS)

    protected fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), WAIT_MILLIS)

    protected fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    private companion object {
        val features =
            listOf(
                loggingModule,
                historyModule,
                currencyModule,
                authModule,
                planModule,
                reportsModule,
                reportsPlatformModule,
                loanModule,
                loanPlatformModule,
                sharedCostModule,
                categoriesModule,
                importExportModule,
                importExportPlatformModule,
                syncModule,
                syncPlatformModule,
                onboardingModule,
                notificationsModule,
                notificationsPlatformModule,
                personalDataModule,
                connectModule,
            )
    }
}

/** The Keystore is not there in a unit test. */
internal class MemoryPlace : SealedPlace {
    private var bytes: ByteArray? = null

    override fun read() = bytes

    override fun write(plain: ByteArray): Boolean {
        bytes = plain
        return true
    }

    override fun clear() {
        bytes = null
    }
}
