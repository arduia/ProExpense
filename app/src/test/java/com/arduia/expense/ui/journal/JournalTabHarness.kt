package com.arduia.expense.ui.journal

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import com.arduia.expense.data.DebtRepository
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.RecentSearchRepository
import com.arduia.expense.data.RecordChangeSignal
import com.arduia.expense.data.RecordPageCursor
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.Category
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordKindFilter
import com.arduia.expense.domain.RecordType
import com.arduia.expense.feature.history.DeleteRecordUseCase
import com.arduia.expense.feature.history.HistoryRepository
import com.arduia.expense.feature.history.JournalLoader
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.feature.history.RecordHistoryFilter
import com.arduia.expense.feature.history.RecordSummary
import com.arduia.expense.feature.history.SummaryPeriod
import com.arduia.expense.feature.history.UpdateRecordNoteUseCase
import com.arduia.expense.feature.history.entry.HistoryFeatureUi
import com.arduia.expense.feature.history.entry.JournalEntryActions
import com.arduia.expense.feature.history.entry.JournalTabState
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.theme.ProExpenseTheme
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.todayIn
import org.junit.Assert.assertTrue
import org.koin.compose.KoinApplication
import org.koin.dsl.module

internal val journalToday: LocalDate get() = Clock.System.todayIn(TimeZone.currentSystemDefault())

/** Midday on a day, so no clock time or zone moves it to a neighbour. */
internal fun journalRecord(
    id: String,
    note: String,
    day: LocalDate = journalToday,
    categoryId: String = "food",
    cents: Long = 1240,
) = FinanceRecord(
    id = RecordId(id),
    money = Money(Amount(cents), CurrencyCode("USD")),
    homeCurrencyMoney = Money(Amount(cents), CurrencyCode("USD")),
    categoryId = CategoryId(categoryId),
    type = RecordType.EXPENSE,
    note = note,
    recordedAtEpochMillis =
        LocalDateTime(day, LocalTime(12, 0)).toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds(),
)

/** The Monday of last week: always a past week, whatever day the tests run on. */
internal val lastWeekMonday: LocalDate
    get() = JournalWeek.weekStart(journalToday).minus(7, DateTimeUnit.DAY)

/** Entries kept in memory; [gate] holds every read open so the state in between can be looked at. */
internal class FakeJournalRecords(
    vararg initial: FinanceRecord,
) : HistoryRepository {
    var stored = initial.toList()
        private set
    var gate: CompletableDeferred<Unit>? = null
    var fails = false
    var reads = 0
        private set
    private val signal = MutableStateFlow(RecordChangeSignal(stored.size.toLong(), 1L))

    fun replaceWith(vararg records: FinanceRecord) {
        stored = records.toList()
        signal.update { RecordChangeSignal(stored.size.toLong(), it.lastUpdatedAtEpochMillis + 1) }
    }

    override suspend fun getRecordsPage(
        filter: RecordHistoryFilter,
        cursor: RecordPageCursor?,
        limit: Int,
    ): Result<List<FinanceRecord>> {
        reads++
        gate?.await()
        if (fails) return Result.Error("locked")
        val matches = stored.filter { filter.matches(it) }.sortedByDescending { it.recordedAtEpochMillis }
        val rest = matches.filter { cursor == null || it.recordedAtEpochMillis < cursor.recordedAtEpochMillis }
        return Result.Success(rest.take(limit))
    }

    private fun RecordHistoryFilter.matches(record: FinanceRecord): Boolean =
        record.recordedAtEpochMillis in (fromEpochMillis ?: Long.MIN_VALUE)..(toEpochMillis ?: Long.MAX_VALUE) &&
            (categoryIds.isEmpty() || record.categoryId in categoryIds) &&
            (kind == null || kind == RecordKindFilter.SPENT) &&
            (query == null || record.note.orEmpty().contains(query.orEmpty(), ignoreCase = true))

    override suspend fun getRecords(filter: RecordHistoryFilter): Result<List<FinanceRecord>> = error("unused")

    override suspend fun getSummary(
        period: SummaryPeriod,
        anchorEpochMillis: Long,
    ): Result<RecordSummary> = error("unused")

    override suspend fun hasAnyRecordIn(categoryId: CategoryId): Result<Boolean> = Result.Success(false)

    override fun observeChangeSignal(): Flow<RecordChangeSignal> = signal
}

private class FakeRecentSearches : RecentSearchRepository {
    val terms = MutableStateFlow<List<String>>(emptyList())

    override fun observe(): Flow<List<String>> = terms

    override suspend fun remember(term: String): Result<Unit> = change { listOf(term) + (it - term) }

    override suspend fun remove(term: String): Result<Unit> = change { it - term }

    override suspend fun clear(): Result<Unit> = change { emptyList() }

    private fun change(by: (List<String>) -> List<String>): Result<Unit> {
        terms.update(by)
        return Result.Success(Unit)
    }
}

/** The real Journal tab over [records], as the app shell hosts it. */
internal class JournalTabHarness(
    private val rule: AndroidComposeTestRule<*, ComponentActivity>,
    val records: FakeJournalRecords,
) {
    lateinit var state: JournalTabState
        private set
    var visible by mutableStateOf(true)
    var tab: HomeNavTab? = null
        private set
    val edited = mutableListOf<String>()
    val loggedAgain = mutableListOf<String>()
    val deleted = mutableListOf<Pair<String, String>>()
    val addedFor = mutableListOf<LocalDate>()

    fun open(initialSelectedRowId: String? = null) {
        val repository =
            object : FinanceRecordRepository by mockk() {
                override suspend fun getById(id: RecordId): Result<FinanceRecord?> =
                    Result.Success(records.stored.firstOrNull { it.id == id })

                override suspend fun delete(id: RecordId): Result<Unit> {
                    records.replaceWith(*records.stored.filter { it.id != id }.toTypedArray())
                    return Result.Success(Unit)
                }
            }
        val debts = mockk<DebtRepository>()
        coEvery { debts.getAll() } returns Result.Success(emptyList())
        every { debts.observeAll() } returns flowOf(emptyList())
        val testModule =
            module {
                single<HistoryRepository> { records }
                single<FinanceRecordRepository> { repository }
                single<DebtRepository> { debts }
                single<RecentSearchRepository> { FakeRecentSearches() }
                factory { JournalLoader(get(), get(), TimeZone.currentSystemDefault()) }
                factory { DeleteRecordUseCase(get()) }
                factory { UpdateRecordNoteUseCase(get()) }
            }
        rule.setContent {
            KoinApplication(application = { modules(testModule) }) {
                ProExpenseTheme {
                    state = HistoryFeatureUi.rememberJournalTabState()
                    if (visible) JournalTab(initialSelectedRowId)
                }
            }
        }
    }

    @Composable
    private fun JournalTab(initialSelectedRowId: String?) =
        HistoryFeatureUi.JournalTab(
            state = state,
            selectedTab = HomeNavTab.Journal,
            onTabSelected = { tab = it },
            onAddClick = {},
            initialSelectedRowId = initialSelectedRowId,
            entryActions =
                JournalEntryActions(
                    onEdit = { edited += it },
                    onLogAgain = { loggedAgain += it },
                    onDelete = { id, title -> deleted += id to title },
                ),
            categories =
                listOf("food" to "Food", "transport" to "Transport").mapIndexed { index, (id, name) ->
                    Category(CategoryId(id), name, sortOrder = index)
                },
            events = emptyList(),
            debts = emptyList(),
            sharedCosts = emptyList(),
            onAddForDay = { year, month, day -> addedFor += LocalDate(year, month, day) },
        )

    fun back() {
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    /**
     * Runs [action] with storage held open and steps through [FRAMES] frames, failing on the first one
     * that shows any of [forbidden]; then lets storage answer.
     */
    fun acting(
        forbidden: List<String> = journalEmptyMessages,
        whileWaiting: () -> Unit = {},
        action: () -> Unit,
    ) {
        val held = CompletableDeferred<Unit>()
        records.gate = held
        rule.mainClock.autoAdvance = false
        action()
        repeat(FRAMES) { frame ->
            rule.mainClock.advanceTimeByFrame()
            val seen =
                forbidden.filter {
                    rule.onAllNodesWithText(it, substring = true).fetchSemanticsNodes().isNotEmpty()
                }
            assertTrue("Frame $frame shows $seen before the entries arrived", seen.isEmpty())
        }
        whileWaiting()
        records.gate = null
        held.complete(Unit)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
    }

    private companion object {
        /** Past the search delay and every page and sheet animation. */
        const val FRAMES = 40
    }
}

internal val journalEmptyMessages =
    listOf(
        "No entries yet",
        "Nothing logged",
        "Nothing in this filter",
        "Nothing in these dates",
        "No matches",
        "Couldn’t open your entries",
    )
