package com.arduia.expense.feature.history.ui.preview

import com.arduia.expense.feature.history.JournalFilter
import com.arduia.expense.feature.history.ui.JournalListUi
import com.arduia.expense.feature.history.ui.JournalNotice
import com.arduia.expense.feature.history.ui.JournalPreviousWeekUi
import com.arduia.expense.feature.history.ui.JournalRangeUi
import com.arduia.expense.feature.history.ui.JournalSearchResultsUi
import com.arduia.expense.feature.history.ui.JournalSearchUi
import com.arduia.expense.feature.history.ui.JournalWeekUi
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.ProTransactionRowModel
import kotlinx.datetime.LocalDate

data class JournalDayUi(
    val id: String,
    val title: String,
    val total: String,
    val rows: List<ProTransactionRowModel>,
    /** Null when the day has none; never part of [total]. */
    val income: String? = null,
)

data class JournalFilterUi(
    val id: String,
    val label: String,
)

data class JournalLinkedTagUi(
    val title: String,
    val meta: String,
    val eventId: String? = null,
    val loanId: String? = null,
)

data class JournalDetailUiState(
    val id: String,
    val categoryId: String,
    val categoryLabel: String,
    val amountLabel: String,
    val dateTimeLabel: String,
    /** The recorded note only, blank when there is none. */
    val note: String,
    val linkedTag: JournalLinkedTagUi? = null,
    /** Only expenses offer Repeats (REQ-PRD-1 R4). */
    val isExpense: Boolean = false,
    val isIncome: Boolean = false,
    /** What a foreign entry was worth at home and at which rate, as recorded (REQ-HIS-3 R3). */
    val homeAmountLabel: String? = null,
    val rateLabel: String? = null,
    /** The tax inside the amount, as recorded (REQ-LOG-2 R12). */
    val taxLabel: String? = null,
)

data class JournalQuickNoteUiState(
    val row: ProTransactionRowModel,
    val note: String,
)

val journalFilters =
    listOf(
        JournalFilterUi("food", "Food"),
        JournalFilterUi("transport", "Transport"),
        JournalFilterUi("bills", "Bills"),
        JournalFilterUi("coffee", "Coffee runs"),
        JournalFilterUi("health", "Health"),
        JournalFilterUi("shopping", "Shopping"),
        JournalFilterUi("entertainment", "Entertainment"),
    )

private val categoryLabels = journalFilters.associate { it.id to it.label }

private fun entry(
    id: String,
    categoryId: String,
    note: String,
    time: String,
    amount: String,
    tag: String? = null,
) = ProTransactionRowModel(
    id = id,
    categoryId = categoryId,
    note = note,
    meta = "${categoryLabels[categoryId]} · $time",
    amount = amount,
    tag = tag,
    rawNote = note,
)

private val today =
    JournalDayUi(
        id = "2026-05-21",
        title = "Today · May 21",
        total = "$57.90",
        rows =
            listOf(
                entry("t1", "food", "Groceries", "5:30 PM", "$42.00"),
                entry("t2", "food", "Lunch with M.", "12:30 PM", "$12.40"),
                entry("t3", "transport", "Bus to office", "9:15 AM", "$3.50"),
            ).map { it.copy(detailDateTimeLabel = "Today · ${it.meta.substringAfterLast(" · ")}") },
    )

private val yesterday =
    JournalDayUi(
        id = "2026-05-20",
        title = "Yesterday · May 20",
        total = "$18.00",
        income = "$2,400.00",
        rows =
            listOf(
                entry("y1", "entertainment", "Movie · Dune", "8:10 PM", "$18.00"),
                ProTransactionRowModel(
                    id = "y2",
                    categoryId = "salary",
                    note = "May salary",
                    meta = "Salary · 9:00 AM",
                    amount = "$2,400.00",
                    isIncome = true,
                    rowKind = ProRowKind.INCOME,
                ),
            ),
    )

private val tuesday =
    JournalDayUi(
        id = "2026-05-19",
        title = "Tue · May 19",
        total = "$19.60",
        rows =
            listOf(
                entry("u1", "health", "Pharmacy", "6:05 PM", "$14.60"),
                entry("u2", "coffee", "Oat latte", "8:40 AM", "$5.00"),
            ),
    )

private val monday =
    JournalDayUi(
        id = "2026-05-18",
        title = "Mon · May 18",
        total = "$32.00",
        rows = listOf(entry("m1", "bills", "Water bill", "7:45 PM", "$32.00")),
    )

private val previousWeekDays =
    listOf(
        JournalDayUi(
            id = "2026-05-16",
            title = "Sat · May 16",
            total = "$15.00",
            rows = listOf(entry("p1", "health", "Haircut", "2:20 PM", "$15.00")),
        ),
        JournalDayUi(
            id = "2026-05-15",
            title = "Fri · May 15",
            total = "$60.00",
            rows = listOf(entry("p2", "shopping", "Running shoes", "6:40 PM", "$60.00")),
        ),
        JournalDayUi(
            id = "2026-05-13",
            title = "Wed · May 13",
            total = "$45.00",
            rows = listOf(entry("p3", "bills", "Phone plan", "10:00 AM", "$45.00")),
        ),
        JournalDayUi(
            id = "2026-05-12",
            title = "Tue · May 12",
            total = "$22.30",
            rows =
                listOf(
                    entry("p4", "food", "Fruit market", "7:10 PM", "$14.30"),
                    entry("p5", "shopping", "Coffee beans", "6:15 PM", "$8.00"),
                ),
        ),
    )

private fun mayDays(vararg days: Int) = days.map { LocalDate(2026, 5, it) }.toSet()

private val thisWeek =
    JournalWeekUi(
        weekStart = LocalDate(2026, 5, 18),
        centre = LocalDate(2026, 5, 21),
        today = LocalDate(2026, 5, 21),
        total = "$127.50",
        daysWithEntries = mayDays(18, 19, 20, 21),
    )

private val pastWeek =
    thisWeek.copy(
        weekStart = LocalDate(2026, 5, 11),
        centre = LocalDate(2026, 5, 14),
        total = "$142.30",
        daysWithEntries = mayDays(12, 13, 15, 16),
    )

/** Fixed week for previews and screenshots: May 18–24 2026, today Thu May 21. */
val previewJournalWeek =
    JournalListUi(
        eyebrow = "May · $486.20 spent",
        week = thisWeek,
        categories = journalFilters,
        days = listOf(today, yesterday, tuesday, monday),
        previousWeek = JournalPreviousWeekUi(dates = "May 11 – 17", entryCount = 5, total = "$142.30"),
    )

/** REQ-MORE-4: weeks from Sunday, months from day 15. The day spinner keeps today in the centre. */
val previewJournalFromDay15 =
    previewJournalWeek.copy(
        eyebrow = "May 15 – Jun 14 · $214.30 spent",
        week =
            thisWeek.copy(
                weekStart = LocalDate(2026, 5, 17),
                total = "$139.50",
                daysWithEntries = mayDays(17, 18, 19, 20, 21),
            ),
        previousWeek = JournalPreviousWeekUi(dates = "May 10 – 16", entryCount = 5, total = "$145.70"),
    )

val previewJournalPastWeek =
    previewJournalWeek.copy(
        week = pastWeek,
        days = previousWeekDays,
        previousWeek = JournalPreviousWeekUi(dates = "May 4 – 10", entryCount = 4, total = "$100.00"),
    )

/** The spinner is on a week that has not been read yet: the earlier list stays. */
val previewJournalWaiting = previewJournalWeek.copy(week = thisWeek.copy(centre = LocalDate(2025, 12, 17)))

val previewJournalOneDay =
    previewJournalWeek.copy(
        week = thisWeek.copy(centre = LocalDate(2026, 5, 20), selectedDay = LocalDate(2026, 5, 20)),
        days = listOf(yesterday),
        previousWeek = null,
    )

val previewJournalEmptyDay =
    previewJournalWeek.copy(
        week = pastWeek.copy(selectedDay = LocalDate(2026, 5, 14)),
        days = emptyList(),
        previousWeek = null,
        notice = JournalNotice.EmptyDay(day = LocalDate(2026, 5, 14), label = "May 14", filtered = false),
    )

val previewJournalEmptyWeek =
    previewJournalWeek.copy(
        eyebrow = "April · $212.40 spent",
        week =
            thisWeek.copy(
                weekStart = LocalDate(2026, 4, 20),
                centre = LocalDate(2026, 4, 23),
                total = "$0.00",
                daysWithEntries = emptySet(),
            ),
        days = emptyList(),
        previousWeek = null,
        notice = JournalNotice.EmptyWeek(latest = "Apr 17", lastDay = LocalDate(2026, 4, 26), filtered = false),
    )

val previewJournalFirstUse =
    previewJournalWeek.copy(
        eyebrow = "Your money notebook",
        week = thisWeek.copy(total = "$0.00", daysWithEntries = emptySet()),
        days = emptyList(),
        previousWeek = null,
        notice = JournalNotice.FirstUse,
    )

val previewJournalFiltered =
    previewJournalWeek.copy(
        eyebrow = "May · $151.60 · filtered",
        week = thisWeek.copy(total = "$57.90", daysWithEntries = mayDays(21)),
        filter = JournalFilter(categoryIds = setOf("food", "transport")),
        days = listOf(today),
        previousWeek = JournalPreviousWeekUi(dates = "May 11 – 17", entryCount = 1, total = "$14.30"),
    )

val previewJournalFilterEmpty =
    previewJournalWeek.copy(
        eyebrow = "May · $75.00 · filtered",
        week = thisWeek.copy(total = "$0.00", daysWithEntries = emptySet()),
        filter = JournalFilter(categoryIds = setOf("shopping")),
        days = emptyList(),
        previousWeek = null,
        notice = JournalNotice.EmptyWeek(latest = "May 15", lastDay = LocalDate(2026, 5, 21), filtered = true),
    )

val previewJournalRange =
    previewJournalWeek.copy(
        week = null,
        range = JournalRangeUi(label = "May 04 – May 17", total = "$242.30", entryCount = 9),
        days = previousWeekDays,
        previousWeek = null,
    )

val previewJournalError =
    previewJournalWeek.copy(
        eyebrow = null,
        week = thisWeek.copy(total = null, daysWithEntries = emptySet()),
        days = emptyList(),
        previousWeek = null,
        notice = JournalNotice.Failed,
    )

val previewJournalLoading = previewJournalError.copy(notice = null, isLoading = true)

/** Expense + Split + Loan-lent + Loan-owed rows side by side — distinct icon/tint per kind. */
val previewJournalMixedDays =
    listOf(
        JournalDayUi(
            id = "2026-05-21",
            title = "Today · May 21",
            total = "$61.40",
            rows =
                listOf(
                    entry("x1", "food", "Lunch with M.", "12:30 PM", "$12.40", tag = "Bali Trip"),
                    ProTransactionRowModel(
                        id = "sc1",
                        categoryId = "shopping",
                        note = "Split · Dinner",
                        meta = "Shared split · 07:20 PM",
                        amount = "$49.00",
                        rowKind = ProRowKind.SPLIT,
                        linkedId = "sc1",
                    ),
                    ProTransactionRowModel(
                        id = "d1",
                        categoryId = "",
                        note = "Lent to John",
                        meta = "Lent · 03:10 PM",
                        amount = "$50.00",
                        rowKind = ProRowKind.LOAN_LENT,
                        linkedId = "d1",
                    ),
                    ProTransactionRowModel(
                        id = "d2",
                        categoryId = "",
                        note = "Owe Priya",
                        meta = "Owe · 09:00 AM",
                        amount = "$25.00",
                        rowKind = ProRowKind.LOAN_OWED,
                        linkedId = "d2",
                    ),
                ),
        ),
    )

val previewJournalMixedKinds = previewJournalWeek.copy(days = previewJournalMixedDays)

val previewJournalSearchStart =
    JournalSearchUi(recents = listOf("coffee", "phone plan", "Aiko"), categories = journalFilters)

val previewJournalSearchResults =
    previewJournalSearchStart.copy(
        query = "coffee",
        results =
            JournalSearchResultsUi(
                query = "coffee",
                entryCount = 3,
                total = "$24.50",
                days =
                    listOf(
                        tuesday.copy(total = "$5.00", rows = tuesday.rows.takeLast(1)),
                        previousWeekDays.last().copy(total = "$8.00", rows = previousWeekDays.last().rows.takeLast(1)),
                        JournalDayUi(
                            id = "2026-04-28",
                            title = "Tue · Apr 28",
                            total = "$11.50",
                            rows = listOf(entry("a1", "food", "Coffee with Aiko", "3:30 PM", "$11.50")),
                        ),
                    ),
            ),
    )

val previewJournalSearchNone =
    previewJournalSearchStart.copy(
        query = "cofee",
        results = JournalSearchResultsUi(query = "cofee", entryCount = 0, total = "$0.00", days = emptyList()),
    )

val previewJournalSearchFailed = previewJournalSearchStart.copy(query = "coffee", failed = true)

val previewJournalDetail =
    JournalDetailUiState(
        id = "t1",
        categoryId = "food",
        categoryLabel = "Food",
        amountLabel = "$12.40",
        dateTimeLabel = "Wed · May 20 · 12:30 PM",
        note = "Lunch with M.",
        isExpense = true,
    )

val previewJournalDetailForeign =
    previewJournalDetail.copy(
        amountLabel = "€45",
        dateTimeLabel = "Wed · May 20 · 8:15 PM",
        note = "Dinner in Lisbon",
        homeAmountLabel = "$48.60",
        rateLabel = "1 EUR = 1.08 USD",
    )

val previewJournalDetailTax =
    previewJournalDetail.copy(
        categoryId = "shopping",
        categoryLabel = "Shopping",
        amountLabel = "$54",
        note = "Running shoes",
        taxLabel = "$4 · 8%",
    )

val previewJournalDetailIncome =
    previewJournalDetail.copy(
        categoryId = "salary",
        categoryLabel = "Salary",
        amountLabel = "$2,400",
        dateTimeLabel = "Tue · May 19 · 9:00 AM",
        note = "May salary",
        isExpense = false,
        isIncome = true,
    )

val previewJournalDetailLinked =
    previewJournalDetail.copy(
        amountLabel = "$20",
        note = "Lunch for Sam",
        linkedTag = JournalLinkedTagUi(title = "Sam", meta = "May 20", loanId = "d1"),
    )

val previewJournalQuickNote =
    JournalQuickNoteUiState(
        row = ProTransactionRowModel("t1", "food", "Lunch with M.", "Food · 12:30 PM", "$12.40"),
        note = "Split the bill — M. covered the tip",
    )
