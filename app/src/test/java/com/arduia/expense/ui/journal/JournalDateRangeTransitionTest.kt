package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.RecordChangeSignal
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.history.DeleteRecordUseCase
import com.arduia.expense.feature.history.HistoryRepository
import com.arduia.expense.feature.history.LoadJournalPageUseCase
import com.arduia.expense.feature.history.RecordHistoryFilter
import com.arduia.expense.feature.history.RecordSummary
import com.arduia.expense.feature.history.SummaryPeriod
import com.arduia.expense.feature.history.UpdateRecordNoteUseCase
import com.arduia.expense.feature.history.entry.HistoryFeatureUi
import com.arduia.expense.testing.ComposeUiTests
import com.arduia.expense.ui.design.DATE_RANGE_USE_TAG
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.categories.Category
import org.junit.runner.RunWith
import org.koin.compose.KoinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// REQ-UI-4 C6, C10 and the state matrix of TD-UI-4: applying, changing and clearing a date range
// never shows an empty state before the new range has answered.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "w${ProArtboard.PIXEL_9_PRO_WIDTH_DP}dp-h${ProArtboard.PIXEL_9_PRO_HEIGHT_DP}dp")
@Category(ComposeUiTests::class)
class JournalDateRangeTransitionTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val history = SlowHistoryRepository()

    private val emptyStates = listOf("No expenses yet", "No expenses match this filter", "No matches")

    private fun openJournal() {
        val testModule =
            module {
                single<HistoryRepository> { history }
                single<FinanceRecordRepository> { UnusedFinanceRecordRepository() }
                factory { LoadJournalPageUseCase(get()) }
                factory { DeleteRecordUseCase(get()) }
                factory { UpdateRecordNoteUseCase(get()) }
            }
        rule.setContent {
            KoinApplication(application = { modules(testModule) }) {
                ProExpenseTheme {
                    HistoryFeatureUi.JournalTab(
                        state = HistoryFeatureUi.rememberJournalTabState(),
                        selectedTab = HomeNavTab.Journal,
                        onTabSelected = {},
                        onAddClick = {},
                        initialSelectedRowId = null,
                        onEditRecord = {},
                        categories = emptyList(),
                        events = emptyList(),
                        debts = emptyList(),
                        sharedCosts = emptyList(),
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun answer(vararg records: FinanceRecord) {
        history.pending.complete(records.toList())
        rule.waitForIdle()
    }

    /**
     * Steps one frame at a time from the tap until well past the sheet's exit, answer still pending.
     * [leaving] is the settled state the tap happened on: it is still drawn until the first redraw.
     */
    private fun assertNoEmptyStateWhileLoading(leaving: String? = null) {
        repeat(FRAMES) { frame ->
            rule.mainClock.advanceTimeByFrame()
            val forbidden = if (frame == 0) emptyStates - setOfNotNull(leaving) else emptyStates
            val seen = forbidden.filter { rule.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty() }
            assertTrue("Frame $frame shows $seen before the records arrived", seen.isEmpty())
        }
    }

    private fun applyLastMonth() {
        rule.onNodeWithContentDescription("Filter by date range").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Last month").performClick()
        rule.waitForIdle()
        history.pending = CompletableDeferred()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag(DATE_RANGE_USE_TAG).performClick()
    }

    @Test
    fun applyingARangeKeepsTheOldRowsUntilTheNewOnesArrive() {
        openJournal()
        answer(record("r1", "Sushi dinner"))
        applyLastMonth()
        assertNoEmptyStateWhileLoading()
        rule.onNodeWithText("Sushi dinner").assertExists()

        rule.mainClock.autoAdvance = true
        answer(record("r2", "Train ticket"))
        rule.onNodeWithText("Train ticket").assertExists()
        rule.onNodeWithText("Sushi dinner").assertDoesNotExist()
        assertTrue(history.lastFilter?.fromEpochMillis != null)
    }

    @Test
    fun aRangeThatIsReallyEmptySaysSoOnlyOnceAnswered() {
        openJournal()
        answer(record("r1", "Sushi dinner"))
        applyLastMonth()
        assertNoEmptyStateWhileLoading()

        rule.mainClock.autoAdvance = true
        answer()
        rule.onNodeWithText("No expenses match this filter").assertExists()
    }

    @Test
    fun c10_clearingFromAnEmptyRangeNeverFlashesNoExpensesYet() {
        openJournal()
        answer(record("r1", "Sushi dinner"))
        applyLastMonth()
        rule.mainClock.autoAdvance = true
        answer()

        rule.onNodeWithContentDescription("Filter by date range").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Last month").assertExists()
        history.pending = CompletableDeferred()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Clear").performClick()
        assertNoEmptyStateWhileLoading(leaving = "No expenses match this filter")

        rule.mainClock.autoAdvance = true
        answer(record("r1", "Sushi dinner"))
        rule.onNodeWithText("Sushi dinner").assertExists()
        assertNull(history.lastFilter?.fromEpochMillis)
        assertEquals(null, history.lastFilter?.toEpochMillis)
    }

    private fun record(
        id: String,
        note: String,
    ) = FinanceRecord(
        id = RecordId(id),
        money = Money(Amount(1240), CurrencyCode("USD")),
        homeCurrencyMoney = Money(Amount(1240), CurrencyCode("USD")),
        categoryId = CategoryId("food"),
        type = RecordType.EXPENSE,
        note = note,
        recordedAtEpochMillis = 1_750_000_000_000,
    )

    private class SlowHistoryRepository : HistoryRepository {
        var pending = CompletableDeferred<List<FinanceRecord>>()
        var lastFilter: RecordHistoryFilter? = null
            private set
        private val signal = MutableStateFlow(RecordChangeSignal(1L, 1L))

        override suspend fun getRecords(filter: RecordHistoryFilter): Result<List<FinanceRecord>> = error("unused")

        override suspend fun getSummary(
            period: SummaryPeriod,
            anchorEpochMillis: Long,
        ): Result<RecordSummary> = error("unused in this test")

        override suspend fun getRecordsPage(
            filter: RecordHistoryFilter,
            cursor: RecordPageCursor?,
            limit: Int,
        ): Result<List<FinanceRecord>> {
            lastFilter = filter
            return Result.Success(pending.await())
        }

        override suspend fun hasAnyRecordIn(categoryId: CategoryId): Result<Boolean> = Result.Success(false)

        override fun observeChangeSignal(): Flow<RecordChangeSignal> = signal
    }

    private class UnusedFinanceRecordRepository : FinanceRecordRepository {
        override suspend fun getAll(): Result<List<FinanceRecord>> = error("unused in this test")

        override suspend fun getById(id: RecordId): Result<FinanceRecord?> = error("unused in this test")

        override suspend fun upsert(record: FinanceRecord): Result<Unit> = error("unused in this test")

        override suspend fun delete(id: RecordId): Result<Unit> = error("unused in this test")

        override fun observeAll(): Flow<List<FinanceRecord>> = error("unused in this test")

        override suspend fun verifyIntegrity(id: RecordId): Result<Boolean> = error("unused in this test")

        override suspend fun getRecordsPage(
            filter: com.arduia.expense.data.RecordPageFilter,
            cursor: RecordPageCursor?,
            limit: Int,
        ): Result<List<FinanceRecord>> = error("unused in this test")

        override suspend fun existsByCategory(categoryId: CategoryId): Result<Boolean> = error("unused in this test")

        override fun observeChangeSignal(): Flow<RecordChangeSignal> = error("unused in this test")
    }

    private companion object {
        const val FRAMES = 60
    }
}
