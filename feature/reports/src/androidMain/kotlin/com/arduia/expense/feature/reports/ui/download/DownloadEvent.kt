package com.arduia.expense.feature.reports.ui.download

import com.arduia.expense.feature.reports.DownloadTarget
import com.arduia.expense.feature.reports.ReportOptions
import com.arduia.expense.feature.reports.ReportPeriod

/** Everything a tap in the builder can mean. */
sealed interface DownloadEvent {
    data object Close : DownloadEvent

    data object ApplyDefaults : DownloadEvent

    data class Options(
        val options: ReportOptions,
    ) : DownloadEvent

    data class Dates(
        val period: ReportPeriod,
    ) : DownloadEvent

    data class Name(
        val name: String,
    ) : DownloadEvent

    /** Empty takes the password away. */
    data class Password(
        val password: String,
    ) : DownloadEvent

    data class Make(
        val target: DownloadTarget,
    ) : DownloadEvent

    data object StopMaking : DownloadEvent

    data object FailureSeen : DownloadEvent
}
