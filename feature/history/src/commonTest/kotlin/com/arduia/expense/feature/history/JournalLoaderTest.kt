package com.arduia.expense.feature.history

import com.arduia.expense.date.CalendarStart
import com.arduia.expense.domain.RecordKindFilter
import com.arduia.expense.domain.RecordType
import com.arduia.expense.ui.design.DateSpan
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** US-HIS-1 (totals, previous week, empty week), US-HIS-2 (search), US-HIS-3 (filter), US-HIS-8 (dates). */
class JournalLoaderTest {
    private fun List<JournalDay>.ids() = flatMap { day -> day.entries.map { it.id } }

    // US-HIS-8 Scenario 6 (C4): either side of UTC, a day is the phone's day.
    @Test
    fun aDayIsWholeAndLocal_eitherSideOfUtc() =
        runTest {
            listOf(
                TimeZone.of("Asia/Bangkok"),
                TimeZone.of("America/Los_Angeles"),
                TimeZone.of("Pacific/Auckland"),
                TimeZone.of("Europe/London"),
            ).forEach { zone ->
                val history =
                    FakeJournalHistory(
                        entry("before", at(LocalDate(2026, 5, 19), 23, 59, zone)),
                        entry("early", at(today, 0, 5, zone)),
                        entry("late", at(today, 23, 55, zone)),
                        entry("after", at(LocalDate(2026, 5, 21), 0, 0, zone)),
                    )
                val day = JournalLoader(history, FakeLoans(), zone).range(today, today, JournalFilter(), monday)
                assertEquals(listOf("late", "early"), day.days.ids(), zone.id)
            }
        }

    // US-HIS-8 Scenario 6 (C5): the last day of a range counts in full.
    @Test
    fun aRangeIncludesItsLastDay() =
        runTest {
            val history = FakeJournalHistory(entry("last", at(LocalDate(2026, 5, 17), 21)))
            val range = JournalLoader(history, FakeLoans(), bangkok).range(lastWeek, LocalDate(2026, 5, 17), JournalFilter(), monday)
            assertEquals(listOf("last"), range.days.ids())
        }

    // US-HIS-1 Scenario 4 (C6).
    @Test
    fun incomeIsShownApart_andNeverAddedToSpending() =
        runTest {
            val history =
                FakeJournalHistory(
                    entry("lunch", at(today), 1_800),
                    entry("salary", at(today, 9), 240_000, type = RecordType.INCOME),
                )
            val week = JournalLoader(history, FakeLoans(), bangkok).week(thisWeek, JournalFilter(), today, monday)
            assertEquals(1_800L to 240_000L, week.days.single().let { it.spentCents to it.incomeCents })
            assertEquals(1_800, week.totals.spentCents)
            assertEquals(1_800, week.monthSpentCents)
        }

    // US-HIS-1 Scenario 5 (C7): the month is that of the week's last shown day.
    @Test
    fun weekTotalCoversEveryEntry_andMonthFollowsTheLastShownDay() =
        runTest {
            val many = (1..60).map { entry("e$it", at(LocalDate(2026, 5, 27), 1, it % 60), 100) }
            val june = entry("june", at(LocalDate(2026, 6, 2)), 700)
            val history = FakeJournalHistory(*many.toTypedArray(), june)
            val week =
                JournalLoader(history, FakeLoans(), bangkok)
                    .week(LocalDate(2026, 5, 25), JournalFilter(), today = LocalDate(2026, 6, 20), calendarStart = monday)
            assertEquals(60, week.totals.count)
            assertEquals(6_000, week.totals.spentCents)
            assertEquals(DateSpan(LocalDate(2026, 5, 1), LocalDate(2026, 5, 31)), week.month)
            assertEquals(6_000, week.monthSpentCents)
        }

    // REQ-HIS-2 R14: the day spinner also shows days of the weeks beside it; no total counts them.
    @Test
    fun daysBesideTheWeek_haveTheirDots_butCountInNoTotal() =
        runTest {
            val history =
                FakeJournalHistory(
                    entry("tooFar", at(LocalDate(2026, 5, 14)), 10),
                    entry("before", at(LocalDate(2026, 5, 15), 0, 1), 20),
                    entry("inWeek", at(today), 400),
                    entry("after", at(LocalDate(2026, 5, 27), 23, 59), 80),
                    entry("tooLate", at(LocalDate(2026, 5, 28), 0, 0), 160),
                )
            val loans = FakeLoans(loan("lent", at(LocalDate(2026, 5, 16))))
            val week =
                JournalLoader(
                    history,
                    loans,
                    bangkok,
                ).week(thisWeek, JournalFilter(), today = LocalDate(2026, 6, 20), calendarStart = monday)
            assertEquals(setOf(15, 16, 20, 27), week.daysWithEntries.map { it.dayOfMonth }.toSet())
            assertEquals(listOf("inWeek"), week.days.ids())
            assertEquals(400L to 1, week.totals.spentCents to week.totals.count)
        }

    // US-HIS-1 Scenarios 6 and 7 (C14).
    @Test
    fun earlierEntries_giveAPreviousWeekAndADateToGoTo() =
        runTest {
            val old = LocalDate(2026, 4, 3)
            val loader = JournalLoader(FakeJournalHistory(entry("old", at(old))), FakeLoans(), bangkok)

            val empty = loader.week(thisWeek, JournalFilter(), today, monday)
            assertEquals(old, empty.latestBefore)
            assertEquals(JournalWeekSummary(lastWeek, 0, 0), empty.previousWeek)
            assertFalse(empty.isJournalEmpty)

            val beforeFirst = loader.week(LocalDate(2026, 3, 23), JournalFilter(), today, monday)
            assertNull(beforeFirst.latestBefore)
            assertNull(beforeFirst.previousWeek)
            assertFalse(beforeFirst.isJournalEmpty)
            assertTrue(
                JournalLoader(FakeJournalHistory(), FakeLoans(), bangkok).week(thisWeek, JournalFilter(), today, monday).isJournalEmpty,
            )
        }

    // A loan kept out of the records is listed and counted, and never part of a total.
    @Test
    fun unrecordedLoan_isListedButNeverInATotal() =
        runTest {
            val loans = FakeLoans(loan("open", at(today)), loan("recorded", at(today), recorded = true))
            val loader = JournalLoader(FakeJournalHistory(), loans, bangkok)

            val week = loader.week(thisWeek, JournalFilter(), today, monday)
            assertEquals(listOf("open"), week.days.ids())
            assertEquals(1, week.totals.count)
            assertEquals(0, week.totals.spentCents)
            assertFalse(week.isJournalEmpty)
            assertEquals(1, loader.count(JournalFilter(kind = RecordKindFilter.LOAN)))
            assertEquals(0, loader.count(JournalFilter(categoryIds = setOf("food"))))
            assertEquals(0, loader.count(JournalFilter(kind = RecordKindFilter.SPENT)))
        }

    // US-HIS-3 Scenario 3 (C13): the button's count is the list's.
    @Test
    fun combinedFilter_countEqualsTheList() =
        runTest {
            val history =
                FakeJournalHistory(
                    entry("food", at(today), currency = "THB"),
                    entry("taxi", at(today), category = "transport", currency = "THB"),
                    entry("usd", at(today)),
                    entry("rent", at(today), category = "bills", currency = "THB"),
                )
            val loader = JournalLoader(history, FakeLoans(), bangkok)
            val filter = JournalFilter(RecordKindFilter.SPENT, setOf("food", "transport"), "THB")
            val week = loader.week(thisWeek, filter, today, monday)
            assertEquals(setOf("food", "taxi"), week.days.ids().toSet())
            assertEquals(2, loader.count(filter, thisWeek..JournalLoader.weekEnd(thisWeek)))
            assertEquals(4, filter.activeCount)
        }

    // US-HIS-2 Scenario 4 (C1–C3).
    @Test
    fun search_findsNoteCategoryAmountAndPerson_inAnyWeek() =
        runTest {
            val history =
                FakeJournalHistory(
                    entry("note", at(today), note = "Iced COFFEE"),
                    entry("category", at(LocalDate(2025, 1, 5)), category = "cafe"),
                    entry("amount", at(lastWeek), 14_250),
                )
            val loader = JournalLoader(history, FakeLoans(loan("aiko", at(today)), loan("ben", at(today), "Ben")), bangkok)
            val labels = mapOf("cafe" to "Coffee & tea", "food" to "Food")

            assertEquals(listOf("note", "category"), loader.search(" coffee ", labels, null).days.ids())
            assertEquals(listOf("amount"), loader.search("42", labels, null).days.ids())
            val people = loader.search("aiko", labels, null)
            assertEquals(listOf("aiko"), people.days.ids())
            assertEquals(1, people.totals.count)
            assertEquals(listOf("note"), loader.search("coffee", labels, thisWeek..today).days.ids())
        }

    // US-HIS-2 Scenario 5: a page ends with a finished day, and totals cover what is not loaded yet.
    @Test
    fun firstPage_neverCutsADay_andTotalsCoverAllMatches() =
        runTest {
            val days =
                (0 until 3).flatMap { d ->
                    (0 until 30).map { entry("d$d-$it", at(LocalDate(2026, 5, 10 - d), 8, it), 100, note = "tea") }
                }
            val results = JournalLoader(FakeJournalHistory(*days.toTypedArray()), FakeLoans(), bangkok).search("tea", emptyMap(), null)
            assertEquals(listOf(30, 30), results.days.map { it.entries.size })
            assertFalse(results.endReached)
            assertEquals(90, results.totals.count)
            assertEquals(9_000, results.totals.spentCents)
        }

    @Test
    fun amountText_isReadInAnyDigits_andOnlyWhenItIsAnAmount() {
        assertEquals("1240.5", JournalSearchText.amountOf("1,240.5"))
        assertEquals("42", JournalSearchText.amountOf("๔๒"))
        assertEquals("42", JournalSearchText.amountOf("၄၂"))
        assertNull(JournalSearchText.amountOf("42 noodles"))
        assertNull(JournalSearchText.amountOf("1.2.3"))
        assertNull(JournalSearchText.amountOf("."))
    }

    @Test
    fun highlight_marksEveryOccurrenceIgnoringCase() {
        assertEquals(listOf(0..2, 8..10), JournalSearchText.matches("Tea and tea", " TEA "))
        assertTrue(JournalSearchText.matches("Tea", " ").isEmpty())
    }

    // REQ-MORE-4 R10, C5: the month total counts the user's month, over the end of the calendar one.
    @Test
    fun moreR10_monthTotalRunsFromTheChosenDay() =
        runTest {
            val history =
                FakeJournalHistory(
                    entry("before", at(LocalDate(2026, 5, 14), 23, 59), 700),
                    entry("first", at(LocalDate(2026, 5, 15), 0), 1_000),
                    entry("last", at(LocalDate(2026, 6, 14), 23, 59), 2_000),
                    entry("after", at(LocalDate(2026, 6, 15), 0), 90_000),
                )
            val loader = JournalLoader(history, FakeLoans(), bangkok)
            val payday = CalendarStart(firstDayOfWeek = 7, monthDay = 15)
            val month = DateSpan(LocalDate(2026, 5, 15), LocalDate(2026, 6, 14))

            val week = loader.week(LocalDate(2026, 5, 17), JournalFilter(), today, payday)
            assertEquals(month, week.month)
            assertEquals(3_000, week.monthSpentCents)

            val range = loader.range(LocalDate(2026, 5, 1), LocalDate(2026, 6, 3), JournalFilter(), payday)
            assertEquals(month, range.month)
            assertEquals(3_000, range.monthSpentCents)
        }
}
