package com.arduia.expense.domain

/** Calendar date as year, month (1–12) and day (1–31), converted to and from epoch days. */
data class CivilDate(
    val year: Int,
    val month: Int,
    val day: Int,
) {
    fun toEpochDay(): Long {
        val y = if (month <= 2) year - 1 else year
        val era = (if (y >= 0) y else y - ERA_YEARS + 1) / ERA_YEARS
        val yoe = y - era * ERA_YEARS
        val mp = (month + MONTHS_IN_YEAR - MARCH) % MONTHS_IN_YEAR
        val doy = (DAYS_IN_FIVE_MONTHS * mp + 2) / FIVE_MONTHS + day - 1
        val doe = yoe * DAYS_IN_YEAR + yoe / LEAP_EVERY - yoe / CENTURY + doy
        return era.toLong() * DAYS_IN_ERA + doe - EPOCH_SHIFT
    }

    companion object {
        fun fromEpochDay(epochDay: Long): CivilDate {
            val z = epochDay + EPOCH_SHIFT
            val era = (if (z >= 0) z else z - DAYS_IN_ERA + 1) / DAYS_IN_ERA
            val doe = z - era * DAYS_IN_ERA
            val leapAdjusted = doe - doe / (DAYS_IN_FOUR_YEARS - 1) + doe / DAYS_IN_CENTURY - doe / (DAYS_IN_ERA - 1)
            val yoe = leapAdjusted / DAYS_IN_YEAR
            val doy = doe - (DAYS_IN_YEAR * yoe + yoe / LEAP_EVERY - yoe / CENTURY)
            val mp = (FIVE_MONTHS * doy + 2) / DAYS_IN_FIVE_MONTHS
            val day = (doy - (DAYS_IN_FIVE_MONTHS * mp + 2) / FIVE_MONTHS + 1).toInt()
            val month = (if (mp < MONTHS_BEFORE_JAN) mp + MARCH else mp - MONTHS_BEFORE_JAN + 1).toInt()
            val year = (yoe + era * ERA_YEARS).toInt() + if (month <= 2) 1 else 0
            return CivilDate(year, month, day)
        }

        fun isLeap(year: Int): Boolean = year % LEAP_EVERY == 0 && (year % CENTURY != 0 || year % ERA_YEARS == 0)

        fun lengthOfMonth(
            year: Int,
            month: Int,
        ): Int =
            when (month) {
                2 -> if (isLeap(year)) FEB_LEAP else FEB
                APR, JUN, SEP, NOV -> SHORT_MONTH
                else -> LONG_MONTH
            }

        private const val ERA_YEARS = 400
        private const val CENTURY = 100
        private const val LEAP_EVERY = 4
        private const val DAYS_IN_YEAR = 365
        private const val DAYS_IN_ERA = 146_097L
        private const val DAYS_IN_FOUR_YEARS = 1_461L
        private const val DAYS_IN_CENTURY = 36_524L
        private const val EPOCH_SHIFT = 719_468L
        private const val DAYS_IN_FIVE_MONTHS = 153
        private const val FIVE_MONTHS = 5
        private const val MONTHS_IN_YEAR = 12
        private const val MARCH = 3
        private const val MONTHS_BEFORE_JAN = 10
        private const val FEB = 28
        private const val FEB_LEAP = 29
        private const val SHORT_MONTH = 30
        private const val LONG_MONTH = 31
        private const val APR = 4
        private const val JUN = 6
        private const val SEP = 9
        private const val NOV = 11
    }
}

/**
 * Due-date maths for repeating bills (REQ-PRD-1 R4): a monthly bill falls on its day, or on the last
 * day of a shorter month (Jan 31 → Feb 28/29 → Mar 31); a yearly Feb 29 bill falls on Feb 28 in other
 * years.
 */
object RepeatSchedule {
    /** The first due date strictly after [afterEpochDay]. */
    fun nextAfter(
        frequency: RepeatFrequency,
        anchorDay: Int,
        anchorMonth: Int?,
        afterEpochDay: Long,
    ): Long {
        val after = CivilDate.fromEpochDay(afterEpochDay)
        return when (frequency) {
            RepeatFrequency.MONTHLY -> nextMonthly(anchorDay, after, afterEpochDay)
            RepeatFrequency.YEARLY -> nextYearly(anchorDay, requireNotNull(anchorMonth), after, afterEpochDay)
        }
    }

    private fun nextMonthly(
        anchorDay: Int,
        after: CivilDate,
        afterEpochDay: Long,
    ): Long {
        val sameMonth = clamped(after.year, after.month, anchorDay)
        if (sameMonth > afterEpochDay) return sameMonth
        val nextYear = if (after.month == DECEMBER) after.year + 1 else after.year
        val nextMonth = if (after.month == DECEMBER) 1 else after.month + 1
        return clamped(nextYear, nextMonth, anchorDay)
    }

    private fun nextYearly(
        anchorDay: Int,
        anchorMonth: Int,
        after: CivilDate,
        afterEpochDay: Long,
    ): Long {
        val sameYear = clamped(after.year, anchorMonth, anchorDay)
        return if (sameYear > afterEpochDay) sameYear else clamped(after.year + 1, anchorMonth, anchorDay)
    }

    private fun clamped(
        year: Int,
        month: Int,
        anchorDay: Int,
    ): Long = CivilDate(year, month, minOf(anchorDay, CivilDate.lengthOfMonth(year, month))).toEpochDay()

    private const val DECEMBER = 12
}
