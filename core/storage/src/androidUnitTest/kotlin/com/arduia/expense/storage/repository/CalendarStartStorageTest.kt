package com.arduia.expense.storage.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.arduia.expense.data.CalendarStartChoice
import com.arduia.expense.data.DataKind
import com.arduia.expense.data.Result
import com.arduia.expense.data.ThemeMode
import com.arduia.expense.data.WeekStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// REQ-MORE-4 R6, C16 — the choice is kept, told to every screen, and reset by Clear all data.
class CalendarStartStorageTest {
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    private val database = inMemoryDatabase(driver)
    private val store = AppMetaLocalStore(database, Dispatchers.Unconfined)
    private val repo = AppMetaCalendarStartRepository(store, database.appMetaQueries, Dispatchers.Unconfined)

    private fun exec(sql: String) {
        driver.execute(null, sql, 0)
    }

    @Test
    fun startsOnTheRegionAndDayOne() = runTest { assertEquals(CalendarStartChoice(), repo.observe().first()) }

    @Test
    fun keepsBothChoicesAndTheOtherSettings() =
        runTest {
            AppMetaThemeRepository(store).setThemeMode(ThemeMode.DARK)

            assertEquals(Result.Success(Unit), repo.setWeekStart(WeekStart.SUNDAY))
            assertEquals(Result.Success(Unit), repo.setMonthDay(31))

            val reopened = AppMetaLocalStore(database, Dispatchers.Unconfined)
            assertEquals(
                CalendarStartChoice(WeekStart.SUNDAY, 31),
                AppMetaCalendarStartRepository(reopened, database.appMetaQueries, Dispatchers.Unconfined).observe().first(),
            )
            assertEquals(Result.Success(ThemeMode.DARK), AppMetaThemeRepository(reopened).getThemeMode())
        }

    @Test
    fun refusesADayNoMonthHas() =
        runTest {
            assertTrue(repo.setMonthDay(32) is Result.Error)
            assertTrue(repo.setMonthDay(0) is Result.Error)
            assertEquals(1, repo.observe().first().monthDay)
        }

    @Test
    fun readsAnUnknownStoredValueAsTheDefault() =
        runTest {
            repo.setMonthDay(15)
            database.appMetaQueries.transaction {
                exec("UPDATE app_meta SET week_starts_on = 'friday', month_starts_on = 40")
            }
            assertEquals(CalendarStartChoice(), repo.observe().first())
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun tellsAboutAChangeOnce_andNotAboutOtherSettings() =
        runTest {
            val seen = mutableListOf<CalendarStartChoice>()
            val job = launch(UnconfinedTestDispatcher(testScheduler)) { repo.observe().toList(seen) }

            AppMetaThemeRepository(store).setThemeMode(ThemeMode.DARK)
            repo.setMonthDay(15)
            job.cancel()

            assertEquals(listOf(CalendarStartChoice(), CalendarStartChoice(monthDay = 15)), seen)
        }

    @Test
    fun clearAllDataPutsTheDefaultsBack_andAPartialClearDoesNot() =
        runTest {
            repo.setWeekStart(WeekStart.SATURDAY)
            repo.setMonthDay(25)
            val clear = SqlDelightClearDataRepository(database, Dispatchers.Unconfined, store)

            clear.clear(setOf(DataKind.EXPENSES))
            assertEquals(CalendarStartChoice(WeekStart.SATURDAY, 25), repo.observe().first())

            clear.clearAll()
            assertEquals(CalendarStartChoice(), repo.observe().first())
        }
}
