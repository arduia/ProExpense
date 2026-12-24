package com.arduia.expense.feature.reports

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.measureTime

// REQ-REP-2, speed: 10,000 entries, a new period within 300 ms.
class ReportSpeedTest {
    @Test
    fun aNewPeriodIsReadyWithin300MillisWith10000Entries() {
        val records =
            List(10_000) {
                val month = (it % 12 + 1).toString().padStart(2, '0')
                spent("${2020 + it % 6}-$month-${(it % 28 + 1).toString().padStart(2, '0')}", it % 90L + 1, "c${it % 9}")
            }
        val inputs = ReportInputs(ReportSources(records), day("2025-12-31"), zone)
        ReportBuilder.build(inputs, ReportPeriod.year(2024))
        val took = measureTime { ReportBuilder.build(inputs, ReportPeriod.year(2025)) }
        println("report over 10,000 entries: $took")
        assertTrue(took.inWholeMilliseconds < 300, "took $took")
    }
}
