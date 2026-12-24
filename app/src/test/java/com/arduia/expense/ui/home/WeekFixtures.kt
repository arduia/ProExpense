package com.arduia.expense.ui.home

import com.arduia.expense.domain.Amount
import com.arduia.expense.domain.CategoryId
import com.arduia.expense.domain.CurrencyCode
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.Money
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RecordType
import com.arduia.expense.ui.buildHomeWeek
import com.arduia.expense.ui.preview.HomeWeekState
import java.util.Calendar
import java.util.Locale

/** The weeks of the approved mockups, built from records so the figures come from the real rules. */
internal object WeekFixtures {
    private val names =
        mapOf("food" to "Food", "entertainment" to "Fun", "transport" to "Transport", "rent" to "Rent") +
            mapOf("shopping" to "Shopping", "coffee" to "Coffee")

    /** A moment on [day] May 2022; Monday the 23rd starts "this week". */
    fun at(
        day: Int,
        hour: Int = 12,
    ): Calendar =
        Calendar.getInstance(Locale.UK).apply {
            firstDayOfWeek = Calendar.MONDAY
            set(2022, Calendar.MAY, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

    fun record(
        day: Int,
        cents: Long,
        category: String = "food",
        note: String? = null,
    ) = FinanceRecord(
        id = RecordId("$day-$category-$cents-${note.orEmpty()}"),
        money = Money(Amount(cents), CurrencyCode("USD")),
        homeCurrencyMoney = Money(Amount(cents), CurrencyCode("USD")),
        categoryId = CategoryId(category),
        type = RecordType.EXPENSE,
        note = note,
        recordedAtEpochMillis = at(day).timeInMillis,
    )

    private fun day(
        day: Int,
        vararg entries: Pair<String, Long>,
    ) = entries.map { record(day, it.second, it.first, if (it.second == 2_800L) "Concert ticket" else null) }

    private const val OTHER = "uncategorized"

    /** May 16–22: $177.50, $25.35 a day, $18.20 more than May 9–15. */
    val records: List<FinanceRecord> =
        listOf(
            day(16, "food" to 1_240L, "transport" to 600L, OTHER to 400L),
            day(17, "food" to 1_040L, "transport" to 400L, OTHER to 400L),
            day(18, "food" to 600L, "food" to 400L, "transport" to 500L, OTHER to 1_500L),
            day(19, "food" to 1_110L, "transport" to 300L, OTHER to 410L),
            day(20, "food" to 800L, "entertainment" to 2_800L, "transport" to 500L),
            day(21, "food" to 700L, "food" to 550L, "entertainment" to 1_800L, "transport" to 500L),
            day(22, "food" to 800L, "transport" to 310L, OTHER to 90L),
            day(10, "food" to 15_930L),
            day(3, "food" to 17_190L),
            day(23, "food" to 1_350L),
            day(24, "shopping" to 2_400L, "food" to 900L),
            day(25, "coffee" to 900L),
            day(26, "food" to 1_250L, "coffee" to 380L, OTHER to 500L),
        ).flatten()

    fun week(
        records: List<FinanceRecord> = this.records,
        offset: Int = -1,
        today: Int = 26,
    ): HomeWeekState = buildHomeWeek(records, "$", at(today), offset, names).narrowLetters()

    // The JVM spells "EEEEE" out in full where Android gives one letter.
    private fun HomeWeekState.narrowLetters() = copy(days = days.map { it.copy(letter = it.letter.take(1)) })

    val past get() = week()
    val current get() = week(offset = 0)
    val empty get() =
        week(records.filterNot { it.recordedAtEpochMillis in at(16, 0).timeInMillis..at(22, 23).timeInMillis })
    val first get() = week(listOf(record(23, 1_200)), offset = 0, today = 23)
    val oneCategory: HomeWeekState
        get() {
            val thisWeek = listOf(record(16, 1_200), record(18, 2_000), record(18, 1_000), record(20, 1_800))
            return week(thisWeek + record(10, 15_930))
        }
    val largeDay
        get() =
            week(
                listOf(
                    record(16, 1_700),
                    record(17, 85_000, "rent"),
                    record(17, 2_300),
                    record(18, 1_500),
                    record(19, 4_200),
                    record(20, 1_900, "transport"),
                    record(20, 0),
                    record(21, 2_450),
                    record(21, 1_100, "transport"),
                    record(22, 800, OTHER),
                    record(10, 15_930),
                ),
            )
    val huge
        get() =
            buildHomeWeek(
                listOf(
                    record(16, 1_370_000, "a"),
                    record(17, 8_500_000, "b"),
                    record(18, 1_240_000_000, "b"),
                    record(19, 483_300, "c"),
                    record(20, 99_999_999_999, "a"),
                    record(21, 67_100, "d"),
                    record(22, 40, "e"),
                    record(10, 2_000_000_000),
                ),
                "$",
                at(26),
                -1,
                mapOf("a" to "House renovation", "b" to "Entertainment and events", "c" to "Transportation and fuel"),
            ).narrowLetters()
}
