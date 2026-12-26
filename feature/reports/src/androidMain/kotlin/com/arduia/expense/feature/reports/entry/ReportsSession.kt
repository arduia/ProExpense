package com.arduia.expense.feature.reports.entry

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.feature.reports.ReportChip
import com.arduia.expense.feature.reports.ReportChoicesStore
import com.arduia.expense.feature.reports.ReportDownloadHolder
import com.arduia.expense.feature.reports.ReportFigure
import com.arduia.expense.feature.reports.ReportMaker
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportPeriodKind
import com.arduia.expense.feature.reports.ReportTab
import com.arduia.expense.feature.reports.ReportsPlace
import com.arduia.expense.feature.reports.ReportsSource
import com.arduia.expense.feature.reports.ReportsStateHolder
import com.arduia.expense.feature.reports.words.ReportCategoryLook
import com.arduia.expense.ui.design.DateSpan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.datetime.LocalDate

class ReportsVisit internal constructor(
    internal val scope: CoroutineScope,
    val holder: ReportsStateHolder,
    val download: ReportDownloadHolder,
    /** Kept with the visit, so the page comes back whole. Always there once the holder has a page. */
    val categories: StateFlow<ReportCategoryLook?>,
)

/**
 * One visit to Reports, kept by the app shell: opening an entry covers the page, and coming back shows it
 * exactly as it was left. Nothing is read before the page opens, and nothing after [leave].
 */
class ReportsSession(
    private val scope: CoroutineScope,
    private val source: () -> ReportsSource,
    private val categories: () -> Flow<ReportCategoryLook>,
    private val choices: ReportChoicesStore,
    private val maker: () -> ReportMaker,
    private var place: ReportsPlace? = null,
) {
    private var visit: ReportsVisit? = null

    /** Changes when an open page has to start again. */
    var visits by mutableIntStateOf(0)
        private set

    /** The open page with its builder; the same one until [leave]. */
    fun visit(calendarStart: CalendarStart): ReportsVisit = visit ?: begin(calendarStart).also { visit = it }

    private fun begin(calendarStart: CalendarStart): ReportsVisit {
        val visitScope = scope + SupervisorJob(scope.coroutineContext[Job])
        val look = MutableStateFlow<ReportCategoryLook?>(null)
        val holder =
            ReportsStateHolder(
                scope = visitScope,
                source = source(),
                calendarStart = calendarStart,
                place = place,
                firstTab = choices.lastTab,
                onTabChosen = { choices.lastTab = it },
                // Names and figures appear together, never a category's id first.
                firstPageNeeds = { look.first { it != null } },
            )
        visitScope.launch { categories().collect { look.value = it } }
        val download = ReportDownloadHolder(visitScope, holder.inputs, choices, holder::calendarStart, maker())
        return ReportsVisit(visitScope, holder, download, look)
    }

    /** The page is closed: the next visit starts with this month again (R1). */
    fun leave() {
        visit?.scope?.cancel()
        visit = null
        place = null
    }

    /** From the month-ready reminder: a new visit on the month before this one, even when Reports is open. */
    fun openLastMonth() {
        leave()
        // The quick choice decides the dates once today is known; these only fill the place.
        val anyMonth = ReportPeriod.month(LocalDate.fromEpochDays(0))
        place = ReportsPlace(anyMonth, choices.lastTab, day = null, figure = null, chip = ReportChip.LastMonth)
        visits++
    }

    /** A saved report is finished; the page is shown with what became of it. */
    fun closeDownload() {
        visit?.download?.close()
    }

    fun place(): ReportsPlace? = visit?.holder?.place() ?: place
}

/** [ReportsPlace] as plain words, for Android to keep while the app is restarted. */
object ReportsPlaceWords {
    private const val SIZE = 8

    fun save(place: ReportsPlace?): ArrayList<String> =
        if (place == null) {
            arrayListOf()
        } else {
            with(place) {
                val key = (figure as? ReportFigure.Category)?.key.orEmpty()
                val period = with(period) { listOf(kind.name, start.toString(), end.toString(), monthStartsOn.toString()) }
                ArrayList(period + listOf(tab.name, day?.toString().orEmpty(), chip?.name.orEmpty(), nameOf(figure) + key))
            }
        }

    fun restore(words: List<String>): ReportsPlace? {
        if (words.size != SIZE) return null
        val (kind, start, end, monthStartsOn) = words
        val (tab, day, chip, figure) = words.takeLast(SIZE / 2)
        val span = DateSpan(LocalDate.parse(start), LocalDate.parse(end))
        return ReportsPlace(
            period = ReportPeriod(ReportPeriodKind.valueOf(kind), span, monthStartsOn.toInt()),
            tab = ReportTab.valueOf(tab),
            day = day.takeIf(String::isNotEmpty)?.let(LocalDate::parse),
            figure = figureOf(figure),
            chip = ReportChip.entries.firstOrNull { it.name == chip },
        )
    }

    private const val CATEGORY = "category:"
    private val figures =
        mapOf(
            "spending" to ReportFigure.Spending,
            "categories" to ReportFigure.Categories,
            "in" to ReportFigure.MoneyIn,
            "bills" to ReportFigure.Bills,
            "foreign" to ReportFigure.Foreign,
        )

    private fun nameOf(figure: ReportFigure?): String =
        if (figure is ReportFigure.Category) {
            CATEGORY
        } else {
            figures.entries
                .firstOrNull { it.value == figure }
                ?.key
                .orEmpty()
        }

    private fun figureOf(word: String): ReportFigure? =
        if (word.startsWith(CATEGORY)) ReportFigure.Category(word.removePrefix(CATEGORY)) else figures[word]
}
