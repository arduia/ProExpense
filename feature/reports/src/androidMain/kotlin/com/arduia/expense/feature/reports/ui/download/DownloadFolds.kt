package com.arduia.expense.feature.reports.ui.download

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.arduia.expense.feature.reports.ReportPartGroup

enum class DownloadCard { Dates, Currencies, Include, Entries, Privacy }

/** The settings whose choices open under their row; one at a time. */
enum class DownloadRow { Paper, Language, Categories, Order }

enum class DownloadDialog { Name, Password }

/** What is folded, open or asked in the builder; it starts fresh each time the sheet opens. */
@Stable
class DownloadFolds(
    cards: Set<DownloadCard> = setOf(DownloadCard.Include),
    groups: Set<ReportPartGroup> = emptySet(),
    row: DownloadRow? = null,
    dialog: DownloadDialog? = null,
) {
    var cards by mutableStateOf(cards)
        private set
    var groups by mutableStateOf(groups)
        private set
    var row by mutableStateOf(row)
        private set
    var dialog by mutableStateOf(dialog)
    var isCalendarOpen by mutableStateOf(false)

    fun toggle(card: DownloadCard) {
        cards = if (card in cards) cards - card else cards + card
    }

    fun toggle(group: ReportPartGroup) {
        groups = if (group in groups) groups - group else groups + group
    }

    fun toggle(row: DownloadRow) {
        this.row = if (this.row == row) null else row
    }
}
