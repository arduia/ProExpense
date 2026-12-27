package com.arduia.expense.feature.reports.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportDates
import com.arduia.expense.feature.reports.ReportPeriod
import com.arduia.expense.feature.reports.ReportPeriodKind
import com.arduia.expense.feature.reports.ReportWeek
import com.arduia.expense.feature.reports.ui.preview.ReportSample
import com.arduia.expense.feature.reports.words.ReportWords
import com.arduia.expense.ui.design.DateRangeSelection
import com.arduia.expense.ui.design.DateRangeSelectionSaver
import com.arduia.expense.ui.design.DateSpan
import com.arduia.expense.ui.design.ProBottomSheet
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProDateRangeCalendar
import com.arduia.expense.ui.design.ProMonthHeader
import com.arduia.expense.ui.design.SegmentedToggle
import com.arduia.expense.ui.design.proSelectableClickable
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate

private const val MONTH_COLUMNS = 4
private const val YEAR_COLUMNS = 3
private const val MONTHS = 12

internal val ReportPeriodSaver =
    listSaver<ReportPeriod, String>(save = { wordsOf(it) }, restore = { periodOf(it) })

internal fun wordsOf(period: ReportPeriod): List<String> =
    with(period) { listOf(kind.name, start.toString(), end.toString(), monthStartsOn.toString()) }

internal fun periodOf(words: List<String>): ReportPeriod {
    val (kind, start, end) = words
    val span = DateSpan(LocalDate.parse(start), LocalDate.parse(end))
    return ReportPeriod(ReportPeriodKind.valueOf(kind), span, words.last().toInt())
}

/** Week, month, year or a range of days (R2); nothing changes before the button, which names the choice. */
@Composable
internal fun ChooseDatesContent(
    shown: ReportPeriod,
    dates: ReportDates,
    words: ReportWords,
    onShow: (ReportPeriod) -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val (firstDayOfWeek, monthDay) = dates.calendarStart
    // The day the choice starts from in every other kind: the last one shown that has already come.
    val near = remember { minOf(shown.end, dates.allowed.end).coerceAtLeast(dates.allowed.start) }
    var kind by rememberSaveable { mutableStateOf(shown.kind) }
    var week by rememberSaveable(stateSaver = ReportPeriodSaver) { mutableStateOf(ReportPeriod.week(near, firstDayOfWeek)) }
    var month by rememberSaveable(stateSaver = ReportPeriodSaver) { mutableStateOf(ReportPeriod.month(near, monthDay)) }
    var year by rememberSaveable { mutableIntStateOf(near.year) }
    var range by rememberSaveable(stateSaver = DateRangeSelectionSaver) {
        mutableStateOf(DateRangeSelection.of(shown.span.within(dates.allowed)))
    }
    val choice =
        when (kind) {
            ReportPeriodKind.Week -> week
            ReportPeriodKind.Month -> month
            ReportPeriodKind.Year -> ReportPeriod.year(year)
            ReportPeriodKind.Custom -> range.span.let { ReportPeriod.custom(it.start, it.end) }
        }
    Column(
        modifier = Modifier.navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(dimens.space14),
    ) {
        KindToggle(kind) { kind = it }
        Box(Modifier.weight(1f, fill = false)) {
            when (kind) {
                ReportPeriodKind.Week -> WeekList(dates.weeks, week, words) { week = it }
                ReportPeriodKind.Month -> MonthChoice(dates, month, words) { month = it }
                ReportPeriodKind.Year -> YearChoice(dates.years, year) { year = it }
                ReportPeriodKind.Custom ->
                    ProDateRangeCalendar(
                        selection = range,
                        onSelect = { range = it },
                        allowed = dates.allowed,
                        today = words.today,
                        firstDayOfWeek = firstDayOfWeek,
                        inset = 0.dp,
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    )
            }
        }
        ProButton(
            text = words.showLabel(choice),
            onClick = { onShow(choice) },
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            maxLines = 2,
        )
    }
}

/** One row of four, or two rows of two where the words need the width. */
@Composable
private fun KindToggle(
    selected: ReportPeriodKind,
    onSelect: (ReportPeriodKind) -> Unit,
) {
    val kinds =
        listOf(
            ReportPeriodKind.Week to R.string.reports_kind_week,
            ReportPeriodKind.Month to R.string.reports_kind_month,
            ReportPeriodKind.Year to R.string.reports_kind_year,
            ReportPeriodKind.Custom to R.string.reports_kind_custom,
        )
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space6)) {
        kinds.chunked(if (isLargeText()) kinds.size / 2 else kinds.size).forEach { row ->
            SegmentedToggle(
                options = row.map { (_, name) -> stringResource(name) },
                selectedIndex = row.indexOfFirst { it.first == selected },
                onSelected = { onSelect(row[it].first) },
                usePrimarySelection = true,
            )
        }
    }
}

private fun DateSpan.within(allowed: DateSpan): DateSpan {
    val from = start.coerceIn(allowed.start, allowed.end)
    return DateSpan(from, end.coerceIn(from, allowed.end))
}

private fun ReportWords.showLabel(choice: ReportPeriod): String =
    when (choice.kind) {
        ReportPeriodKind.Month -> text(R.string.reports_show, dates.monthToShow(choice))
        ReportPeriodKind.Custom -> count(R.plurals.reports_show_days, choice.span.days)
        ReportPeriodKind.Week, ReportPeriodKind.Year -> text(R.string.reports_show, period(choice))
    }

@Composable
private fun WeekList(
    weeks: List<ReportWeek>,
    selected: ReportPeriod,
    words: ReportWords,
    onSelect: (ReportPeriod) -> Unit,
) {
    val at = weeks.indexOfFirst { it.period == selected }.coerceAtLeast(0)
    val list = rememberLazyListState()
    LaunchedEffect(Unit) {
        val shown = snapshotFlow { list.layoutInfo }.first { it.visibleItemsInfo.isNotEmpty() }
        val isInView = shown.visibleItemsInfo.any { it.index == at && it.offset + it.size <= shown.viewportEndOffset }
        // The chosen week with the newer one above it.
        if (!isInView) list.scrollToItem((at - 1).coerceAtLeast(0))
    }
    LazyColumn(state = list, modifier = Modifier.selectableGroup()) {
        itemsIndexed(weeks, key = { _, week -> week.period.start.toString() }) { index, week ->
            if (index > 0) HorizontalDivider(color = ProExpenseTheme.colors.line)
            WeekRow(
                name = words.dates.range(week.period.span),
                total = if (index == 0) stringResource(R.string.reports_chip_this_week) else words.money(week.spentCents),
                selected = week.period == selected,
                onClick = { onSelect(week.period) },
            )
        }
    }
}

@Composable
private fun WeekRow(
    name: String,
    total: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .proSelectableClickable(selected, onClick, role = Role.RadioButton)
                .heightIn(min = dimens.touchTargetMin)
                .padding(vertical = dimens.space6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        Text(name, Modifier.weight(1f), style = ProExpenseTheme.typography.rowLabel, color = colors.onSurface)
        Text(total, style = ProExpenseTheme.typography.rowAmount, color = colors.onSurfaceMuted)
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = colors.primaryText, unselectedColor = colors.inactive),
        )
    }
}

@Composable
private fun MonthChoice(
    dates: ReportDates,
    selected: ReportPeriod,
    words: ReportWords,
    onSelect: (ReportPeriod) -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    var year by rememberSaveable { mutableIntStateOf(selected.start.year) }
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.space10),
    ) {
        ProMonthHeader(
            label = year.toString(),
            canGoBack = year > dates.monthYears.first,
            canGoForward = year < dates.monthYears.last,
            onStep = { year += it },
            previousLabel = stringResource(R.string.reports_previous_year),
            nextLabel = stringResource(R.string.reports_next_year),
            inset = 0.dp,
        )
        val months = (1..MONTHS).map { ReportPeriod.monthStartingIn(year, it, dates.calendarStart.monthDay) }
        ChoiceTiles(
            tiles = months.map { ChoiceTile(words.dates.monthShort(it.start), it == selected, dates.offers(it)) },
            columns = MONTH_COLUMNS,
            onClick = { onSelect(months[it]) },
        )
    }
}

@Composable
private fun YearChoice(
    years: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        ChoiceTiles(
            tiles = years.map { ChoiceTile(it.toString(), it == selected, isOffered = true) },
            columns = YEAR_COLUMNS,
            onClick = { onSelect(years[it]) },
        )
    }
}

private data class ChoiceTile(
    val label: String,
    val isSelected: Boolean,
    val isOffered: Boolean,
)

@Composable
private fun ChoiceTiles(
    tiles: List<ChoiceTile>,
    columns: Int,
    onClick: (Int) -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        tiles.chunked(columns).forEachIndexed { row, group ->
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.space8)) {
                group.forEachIndexed { column, tile ->
                    Tile(tile, Modifier.weight(1f)) { onClick(row * columns + column) }
                }
                repeat(columns - group.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Tile(
    tile: ChoiceTile,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val fill =
        when {
            tile.isSelected -> colors.primary
            tile.isOffered -> colors.paper
            else -> colors.surface
        }
    val ink =
        when {
            tile.isSelected -> colors.onPrimary
            tile.isOffered -> colors.onSurface
            else -> colors.inactive
        }
    Box(
        modifier =
            modifier
                .clip(ProExpenseTheme.shapes.tileSmall)
                .background(fill)
                .proSelectableClickable(tile.isSelected, onClick, enabled = tile.isOffered, role = Role.RadioButton)
                .heightIn(min = dimens.space44)
                .padding(horizontal = dimens.space4, vertical = dimens.space10),
        contentAlignment = Alignment.Center,
    ) {
        Text(tile.label, style = ProExpenseTheme.typography.rowLabel, color = ink, textAlign = TextAlign.Center)
    }
}

@Preview(name = "Choose dates — week", widthDp = 360, heightDp = 520)
@Composable
private fun ChooseWeekPreview() = ChooseDatesPreviewHost(ReportSample.Week)

@Preview(name = "Choose dates — month", widthDp = 360, heightDp = 520)
@Composable
private fun ChooseMonthPreview() = ChooseDatesPreviewHost(ReportSample.May)

@Preview(name = "Choose dates — year", widthDp = 360, heightDp = 520)
@Composable
private fun ChooseYearPreview() = ChooseDatesPreviewHost(ReportSample.Year)

@Preview(name = "Choose dates — custom", widthDp = 360, heightDp = 720)
@Composable
private fun ChooseCustomPreview() = ChooseDatesPreviewHost(ReportSample.Custom)

@Composable
private fun ChooseDatesPreviewHost(shown: ReportPeriod) {
    ProExpenseTheme {
        ProBottomSheet(title = stringResource(R.string.reports_choose_dates), onClose = {}, allowTall = true) {
            ChooseDatesContent(shown, ReportSample.page(shown).dates, rememberReportWords(ReportSample.Today), {})
        }
    }
}
