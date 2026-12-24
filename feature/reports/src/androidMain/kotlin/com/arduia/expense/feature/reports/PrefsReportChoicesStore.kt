package com.arduia.expense.feature.reports

import com.arduia.expense.storage.PlatformKeyValueStore

private const val LAST_TAB = "reports_last_tab"
private const val DOWNLOAD = "reports_download_choices"

class PrefsReportChoicesStore(
    private val prefs: PlatformKeyValueStore,
) : ReportChoicesStore {
    /** An unknown word, from a newer or older version, opens the first tab. */
    override var lastTab: ReportTab
        get() = prefs.getString(LAST_TAB).let { saved -> ReportTab.entries.firstOrNull { it.name == saved } ?: ReportTab.Spending }
        set(value) = prefs.putString(LAST_TAB, value.name)

    override var download: ReportOptions
        get() = ReportOptionsText.read(prefs.getString(DOWNLOAD))
        set(value) = prefs.putString(DOWNLOAD, ReportOptionsText.write(value))
}
