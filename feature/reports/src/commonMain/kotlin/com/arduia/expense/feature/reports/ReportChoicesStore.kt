package com.arduia.expense.feature.reports

/** What Reports remembers between visits (REQ-REP-2 R5, R22). */
interface ReportChoicesStore {
    var lastTab: ReportTab
}
