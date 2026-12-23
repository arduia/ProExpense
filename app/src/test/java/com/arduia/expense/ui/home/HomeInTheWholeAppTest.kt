package com.arduia.expense.ui.home

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.arduia.expense.data.Result
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.feature.auth.di.authModule
import com.arduia.expense.feature.categories.di.categoriesModule
import com.arduia.expense.feature.currency.di.currencyModule
import com.arduia.expense.feature.debt.di.debtModule
import com.arduia.expense.feature.history.di.historyModule
import com.arduia.expense.feature.importexport.di.importExportModule
import com.arduia.expense.feature.logging.di.loggingModule
import com.arduia.expense.feature.logging.di.loggingPlatformModule
import com.arduia.expense.feature.notifications.ReminderScheduler
import com.arduia.expense.feature.notifications.di.notificationsModule
import com.arduia.expense.feature.notifications.di.notificationsPlatformModule
import com.arduia.expense.feature.onboarding.di.onboardingModule
import com.arduia.expense.feature.plan.di.planModule
import com.arduia.expense.feature.reports.di.reportsModule
import com.arduia.expense.feature.sharedcost.di.sharedCostModule
import com.arduia.expense.feature.sync.di.syncModule
import com.arduia.expense.feature.sync.di.syncPlatformModule
import com.arduia.expense.storage.AndroidPlatformKeyValueStore
import com.arduia.expense.storage.DatabaseDriverFactory
import com.arduia.expense.storage.ProExpenseStorage
import com.arduia.expense.storage.db.ProExpenseDatabase
import com.arduia.expense.storage.di.storageBindings
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.ExpenseApp
import com.arduia.expense.ui.design.shortcutPillTag
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

private const val WAIT_MILLIS = 20_000L

/** REQ-HOME-4 on the whole app with its real modules; only the encrypted database is swapped for a plain one. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(
    sdk = [33],
    qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp",
)
@Category(ComposeUiTests::class)
class HomeInTheWholeAppTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val storage =
        ProExpenseStorage.create(
            driverFactory =
                mockk<DatabaseDriverFactory> {
                    every { createDriver(any()) } answers {
                        AndroidSqliteDriver(ProExpenseDatabase.Schema, context, name = null)
                    }
                },
            keyManager = mockk { every { getOrCreateDatabaseKey() } returns ByteArray(1) },
            keyValueStore = AndroidPlatformKeyValueStore(context.getSharedPreferences("app", Context.MODE_PRIVATE)),
        )

    private val testModule =
        module {
            single { storage }
            single<ReminderScheduler> { mockk(relaxed = true) }
        }

    private fun open(seed: suspend ProExpenseStorage.() -> Unit) {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        runBlocking {
            storage.seedDefaultCategories()
            storage.profileRepository.setOnboardingComplete()
            storage.currencySettingsRepository.setHomeCurrency(CurrencyCode("USD"))
            storage.seed()
        }
        rule.setContent {
            KoinApplication(application = {
                androidContext(context)
                modules(features + storageBindings + testModule)
            }) {
                ProExpenseTheme { ExpenseApp() }
            }
        }
        rule.waitUntilExactlyOneExists(hasTestTag("home_list"), WAIT_MILLIS)
    }

    private fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), WAIT_MILLIS)

    private fun shown(text: String): SemanticsNodeInteraction {
        rule.onNodeWithTag("home_list").performScrollToNode(hasText(text))
        return rule.onNodeWithText(text)
    }

    private fun savedAmounts(): List<Long> {
        val saved = runBlocking { storage.financeRecordRepository.getAll() } as Result.Success
        return saved.data.map { it.homeCurrencyMoney.amount.valueInCents }
    }

    private fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun home_readsRealEntriesBillsAndBudget_andLoggingABillMovesIt() {
        val now = Calendar.getInstance()
        open {
            budgetRepository.setMonthlyBudget(money(500_000))
            financeRecordRepository.upsert(testRecord("groceries", 1_420, now).copy(note = "Groceries"))
            repeatRuleRepository.upsert(
                testRule("rent", now.toLocalDate().toEpochDays().toLong(), money(65_000), anchorDay = 1)
                    .copy(note = "Rent"),
            )
        }
        waitFor("Rent")
        shown("Groceries").assertIsDisplayed()

        shown("Rent")
        rule.onAllNodesWithText("Log")[0].performClick()
        waitFor("Save")
        rule.onNodeWithText("Save").performClick()

        rule.waitUntil(WAIT_MILLIS) { 65_000L in savedAmounts() }
        assertEquals(2, savedAmounts().size)
        rule.waitUntilExactlyOneExists(hasTestTag("home_list"), WAIT_MILLIS)
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithText("Due today").fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun debt_opensTheSheet_thenTheFriend_andBackIsHomeWithoutANameOnIt() {
        val lent = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -40) }
        open {
            financeRecordRepository.upsert(testRecord("groceries", 1_420, Calendar.getInstance()))
            debtRepository.upsert(testDebt("loan", "Dewi", time = lent))
        }
        rule.waitUntilExactlyOneExists(hasTestTag(shortcutPillTag(HomeShortcut.Debt.name)), WAIT_MILLIS)
        rule.onAllNodesWithText("Dewi").fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }

        rule.onNodeWithTag(shortcutPillTag(HomeShortcut.Debt.name)).performClick()
        waitFor("Dewi")
        rule.onNodeWithText("Dewi").performClick()
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithText("Record a loan").fetchSemanticsNodes().isEmpty() }
        waitFor("Dewi")

        back()
        rule.waitUntilExactlyOneExists(hasTestTag("home_list"), WAIT_MILLIS)
        rule.waitUntil(WAIT_MILLIS) { rule.onAllNodesWithText("Dewi").fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun customizeLink_opensCustomizeHome_andBackReturns() {
        open { financeRecordRepository.upsert(testRecord("groceries", 1_420, Calendar.getInstance())) }
        rule.waitUntil(WAIT_MILLIS) {
            runCatching { shown("Customize Home").assertIsDisplayed() }.isSuccess
        }
        shown("Customize Home").performClick()
        waitFor("Reset to the standard Home")
        back()
        rule.waitUntilExactlyOneExists(hasScrollToNodeAction(), WAIT_MILLIS)
        rule.onNodeWithTag("home_list").assertIsDisplayed()
    }

    private companion object {
        val features =
            listOf(
                loggingModule,
                loggingPlatformModule,
                historyModule,
                currencyModule,
                authModule,
                planModule,
                reportsModule,
                debtModule,
                sharedCostModule,
                categoriesModule,
                importExportModule,
                syncModule,
                syncPlatformModule,
                onboardingModule,
                notificationsModule,
                notificationsPlatformModule,
            )
    }
}
