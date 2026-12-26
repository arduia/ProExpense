package com.arduia.expense.ui.design

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

private val FieldMinHeight = 58.dp
private val HighlightBorder = 2.dp
private val RestingBorder = 1.dp
private val ChipMinHeight = 32.dp
private val FixedFieldsMinHeight = 340.dp

const val DATE_RANGE_USE_TAG = "date_range_use"
const val DATE_RANGE_START_TAG = "date_range_start"
const val DATE_RANGE_END_TAG = "date_range_end"

val DateRangeSelectionSaver =
    listSaver<DateRangeSelection, String>(
        save = { listOf(it.start.toString(), it.end?.toString().orEmpty(), it.active.name) },
        restore = { (start, end, active) ->
            DateRangeSelection(
                start = LocalDate.parse(start),
                end = end.takeIf { it.isNotEmpty() }?.let(LocalDate::parse),
                active = DateRangeField.valueOf(active),
            )
        },
    )

/**
 * The app's one date range picker (REQ-UI-4): plan dates and the Journal filter. It takes and
 * returns calendar days, never instants; a caller that stores instants converts at its own edge.
 * Nothing reaches the caller before the main button; [onClear] is offered only when [initial] is set.
 */
@Composable
fun DateRangePickerSheet(
    visible: Boolean,
    title: String,
    initial: DateSpan?,
    kind: DateRangeKind,
    onUse: (DateSpan) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = remember(visible) { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
    calendarStart: CalendarStart = LocalCalendarStart.current,
) {
    // Composed only while open, so it registers after the form beneath and closes the picker first.
    if (visible) BackHandler(onBack = onDismiss)
    CloseKeyboardOnOpen(visible)

    ProBottomSheetHost(
        visible = visible,
        title = title,
        onClose = onDismiss,
        modifier = modifier,
        allowTall = true,
        contentPadding = 0.dp,
        headerAction = {
            // Fixed on opening: applying dates must not make Clear appear while the sheet leaves.
            val offered = remember { initial != null }
            if (offered) {
                ProTextAction(
                    text = stringResource(R.string.date_range_clear),
                    onClick = {
                        onClear()
                        onDismiss()
                    },
                    color = ProExpenseTheme.colors.primaryText,
                )
            }
        },
    ) {
        DateRangePickerContent(
            initial = initial,
            kind = kind,
            today = today,
            calendarStart = calendarStart,
            onUse = {
                onUse(it)
                onDismiss()
            },
        )
    }
}

@Composable
private fun DateRangePickerContent(
    initial: DateSpan?,
    kind: DateRangeKind,
    today: LocalDate,
    calendarStart: CalendarStart,
    onUse: (DateSpan) -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val text = rememberDateRangeText(currentYear = today.year)
    val haptics = LocalHapticFeedback.current
    var selection by rememberSaveable(stateSaver = DateRangeSelectionSaver) {
        mutableStateOf(DateRangeSelection.opening(initial, today))
    }
    val pagerState =
        rememberPagerState(initialPage = MonthLayout.pageOf(kind.focusDay(selection.span, today))) {
            MonthLayout.PAGE_COUNT
        }
    val showMonth = rememberMonthMover(pagerState)

    val fields: @Composable () -> Unit = {
        RangeFields(
            selection = selection,
            text = text,
            inset = dimens.space20,
            onHighlight = { field ->
                selection = selection.highlight(field)
                val shown = if (field == DateRangeField.Start) selection.span.start else selection.span.end
                showMonth(MonthLayout.pageOf(shown))
            },
        )
    }

    BoxWithConstraints {
        // Too low for fixed fields and a usable calendar (landscape, split screen): the fields scroll too.
        val fieldsScroll = maxHeight < FixedFieldsMinHeight
        Column(
            verticalArrangement = Arrangement.spacedBy(dimens.space10),
            // The sheet already leaves 24dp below its content; only a taller navigation bar adds more.
            modifier =
                Modifier.windowInsetsPadding(
                    WindowInsets.navigationBars.exclude(WindowInsets(bottom = dimens.space24)),
                ),
        ) {
            if (!fieldsScroll) fields()
            val scroll = rememberScrollState()
            Column(
                verticalArrangement = Arrangement.spacedBy(dimens.space6),
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .verticalFadingEdge(scroll)
                        .verticalScroll(scroll),
            ) {
                if (fieldsScroll) fields()
                PresetChips(
                    presets = kind.presets,
                    span = selection.span,
                    today = today,
                    calendarStart = calendarStart,
                    onPick = { span ->
                        selection = DateRangeSelection.of(span)
                        showMonth(MonthLayout.pageOf(kind.focusDay(span, today)))
                    },
                )
                ProMonthHeader(
                    label = text.month(MonthLayout.firstDayOf(pagerState.currentPage)),
                    canGoBack = pagerState.currentPage > 0,
                    canGoForward = pagerState.currentPage < MonthLayout.PAGE_COUNT - 1,
                    onStep = { showMonth(pagerState.targetPage + it) },
                )
                WeekdayRow(calendarStart.firstDayOfWeek, text, Modifier.padding(horizontal = dimens.space20))
                HorizontalPager(state = pagerState, modifier = Modifier.heightIn(min = MonthGridHeight)) { page ->
                    MonthGrid(
                        page = page,
                        span = selection.span,
                        today = today,
                        firstDayOfWeek = calendarStart.firstDayOfWeek,
                        text = text,
                        onDayClick = { day ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selection = selection.tap(day)
                        },
                        modifier = Modifier.padding(horizontal = dimens.space20),
                    )
                }
            }
            ProButton(
                text = text.use(selection.span),
                onClick = { onUse(selection.span) },
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                maxLines = 2,
                modifier = Modifier.padding(horizontal = dimens.space20).testTag(DATE_RANGE_USE_TAG),
            )
        }
    }
}

/**
 * The same range calendar inside another sheet (REQ-REP-2 R2): the two fields, then the months from the first
 * to the last day of [allowed]. The caller keeps the selection and gives the button.
 */
@Composable
fun ProDateRangeCalendar(
    selection: DateRangeSelection,
    onSelect: (DateRangeSelection) -> Unit,
    allowed: DateSpan,
    today: LocalDate,
    modifier: Modifier = Modifier,
    firstDayOfWeek: Int = LocalCalendarStart.current.firstDayOfWeek,
    /** Zero inside a container that already keeps the margin, so days stay wide enough to tap. */
    inset: Dp = ProExpenseTheme.dimensions.space20,
    /** Smaller than [inset] where the days would otherwise be too narrow to tap. */
    dayInset: Dp = inset,
) {
    val dimens = ProExpenseTheme.dimensions
    val text = rememberDateRangeText(currentYear = today.year)
    val haptics = LocalHapticFeedback.current
    val first = MonthLayout.pageOf(allowed.start)
    val last = MonthLayout.pageOf(allowed.end)
    val pagerState =
        rememberPagerState(
            initialPage = (MonthLayout.pageOf(selection.span.end) - first).coerceIn(0, last - first),
        ) { last - first + 1 }
    val showMonth = rememberMonthMover(pagerState)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(dimens.space6)) {
        RangeFields(
            selection = selection,
            text = text,
            inset = inset,
            onHighlight = { field ->
                onSelect(selection.highlight(field))
                val shown = if (field == DateRangeField.Start) selection.span.start else selection.span.end
                showMonth(MonthLayout.pageOf(shown) - first)
            },
        )
        ProMonthHeader(
            label = text.month(MonthLayout.firstDayOf(first + pagerState.currentPage)),
            canGoBack = pagerState.currentPage > 0,
            canGoForward = pagerState.currentPage < last - first,
            onStep = { showMonth(pagerState.targetPage + it) },
            inset = inset,
        )
        WeekdayRow(firstDayOfWeek, text, Modifier.padding(horizontal = dayInset))
        HorizontalPager(state = pagerState, modifier = Modifier.heightIn(min = MonthGridHeight)) { page ->
            MonthGrid(
                page = first + page,
                span = selection.span,
                today = today,
                firstDayOfWeek = firstDayOfWeek,
                text = text,
                onDayClick = { day ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(selection.tap(day))
                },
                modifier = Modifier.padding(horizontal = dayInset),
                allowed = allowed,
            )
        }
    }
}

/** Slides to a month, or jumps when the phone asks for reduced motion. */
@Composable
private fun rememberMonthMover(pagerState: PagerState): (Int) -> Unit {
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberProReduceMotion()
    return { page ->
        val target = page.coerceIn(0, pagerState.pageCount - 1)
        scope.launch {
            if (reduceMotion) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target)
        }
    }
}

/** The two fields alone, resting, before a tap opens the calendar under them. */
@Composable
fun ProRangeFields(
    span: DateSpan,
    today: LocalDate,
    onOpen: (DateRangeField) -> Unit,
) {
    RangeFields(
        selection = DateRangeSelection.of(span),
        text = rememberDateRangeText(currentYear = today.year),
        inset = 0.dp,
        onHighlight = onOpen,
        isResting = true,
    )
}

@Composable
private fun RangeFields(
    selection: DateRangeSelection,
    text: DateRangeText,
    inset: Dp,
    onHighlight: (DateRangeField) -> Unit,
    isResting: Boolean = false,
) {
    val dimens = ProExpenseTheme.dimensions
    val end = selection.end
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimens.space10),
        modifier = Modifier.padding(horizontal = inset),
    ) {
        RangeField(
            label = stringResource(R.string.date_range_picker_start_label),
            value = text.field(selection.start),
            isPlaceholder = false,
            highlighted = !isResting && selection.active == DateRangeField.Start,
            onClick = { onHighlight(DateRangeField.Start) },
            modifier = Modifier.weight(1f).testTag(DATE_RANGE_START_TAG),
        )
        RangeField(
            label = stringResource(R.string.date_range_picker_end_label),
            value = if (end == null) stringResource(R.string.date_range_same_day) else text.field(end),
            isPlaceholder = end == null,
            highlighted = !isResting && selection.active == DateRangeField.End,
            onClick = { onHighlight(DateRangeField.End) },
            modifier = Modifier.weight(1f).testTag(DATE_RANGE_END_TAG),
        )
    }
}

@Composable
private fun RangeField(
    label: String,
    value: String,
    isPlaceholder: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Column(
        verticalArrangement = Arrangement.Center,
        modifier =
            modifier
                .heightIn(min = FieldMinHeight)
                .proSelectableClip(selected = highlighted, onClick = onClick, shape = shape, role = Role.RadioButton)
                .background(colors.surface)
                .border(
                    width = if (highlighted) HighlightBorder else RestingBorder,
                    color = if (highlighted) colors.primaryText else colors.lineStrong,
                    shape = shape,
                ).padding(horizontal = dimens.space14, vertical = dimens.space8),
    ) {
        Text(
            text = label,
            style = typography.captionMedium,
            color = if (highlighted) colors.primaryText else colors.muted,
        )
        Text(
            text = value,
            style = typography.pickerDaySelected,
            color = if (isPlaceholder) colors.muted else colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PresetChips(
    presets: List<DateRangePreset>,
    span: DateSpan,
    today: LocalDate,
    calendarStart: CalendarStart,
    onPick: (DateSpan) -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    Row(
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
        modifier =
            Modifier
                .fillMaxWidth()
                .horizontalFadingEdge(scroll)
                .horizontalScroll(scroll)
                .padding(horizontal = dimens.space20),
    ) {
        presets.forEach { preset ->
            val range = preset.rangeFor(today, calendarStart)
            FilterChip(
                label = stringResource(preset.label),
                selected = range == span,
                onClick = { onPick(range) },
                modifier = Modifier.heightIn(min = ChipMinHeight),
            )
        }
    }
}

private val DateRangePreset.label: Int
    get() =
        when (this) {
            DateRangePreset.Today -> R.string.date_range_today
            DateRangePreset.ThisWeekend -> R.string.date_range_this_weekend
            DateRangePreset.NextWeekend -> R.string.date_range_next_weekend
            DateRangePreset.Next7Days -> R.string.date_range_next_7_days
            DateRangePreset.Last7Days -> R.string.date_range_last_7_days
            DateRangePreset.ThisMonth -> R.string.date_range_this_month
            DateRangePreset.LastMonth -> R.string.date_range_last_month
            DateRangePreset.ThisYear -> R.string.date_range_this_year
        }

/** A name between two arrows: the month of a range calendar, or the year of month tiles. */
@Composable
fun ProMonthHeader(
    label: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onStep: (Int) -> Unit,
    previousLabel: String = stringResource(R.string.date_range_previous_month),
    nextLabel: String = stringResource(R.string.date_range_next_month),
    inset: Dp = ProExpenseTheme.dimensions.space20,
) {
    val dimens = ProExpenseTheme.dimensions
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = inset),
    ) {
        ProStepperControl(
            glyph = ProIconGlyph.Back,
            contentDescription = previousLabel,
            enabled = canGoBack,
            onClick = { onStep(-1) },
        )
        Text(
            text = label,
            style = ProExpenseTheme.typography.appBarTitle,
            color = ProExpenseTheme.colors.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        ProStepperControl(
            glyph = ProIconGlyph.ChevronRight,
            contentDescription = nextLabel,
            enabled = canGoForward,
            onClick = { onStep(1) },
        )
    }
}

@Composable
private fun SheetPreview(
    initial: DateSpan?,
    kind: DateRangeKind,
) {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) {
            DateRangePickerSheet(
                visible = true,
                title = if (kind == DateRangeKind.Plan) "Trip dates" else "Filter by date",
                initial = initial,
                kind = kind,
                onUse = {},
                onClear = {},
                onDismiss = {},
                today = LocalDate(2024, 5, 25),
            )
        }
    }
}

@Preview(
    name = "Date range — opened on today",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun DateRangePickerOpenedPreview() = SheetPreview(initial = null, kind = DateRangeKind.Plan)

@Preview(
    name = "Date range — both dates",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun DateRangePickerSetPreview() =
    SheetPreview(
        initial = DateSpan(LocalDate(2024, 6, 28), LocalDate(2024, 7, 3)),
        kind = DateRangeKind.Plan,
    )

@Preview(
    name = "Date range — Journal",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun DateRangePickerJournalPreview() =
    SheetPreview(
        initial = DateSpan(LocalDate(2024, 5, 19), LocalDate(2024, 5, 25)),
        kind = DateRangeKind.History,
    )

@Preview(name = "Range calendar in another sheet", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProDateRangeCalendarPreview() {
    ProExpenseTheme {
        ProDateRangeCalendar(
            selection = DateRangeSelection.of(DateSpan(LocalDate(2026, 5, 1), LocalDate(2026, 5, 21))),
            onSelect = {},
            allowed = DateSpan(LocalDate(2024, 2, 1), LocalDate(2026, 5, 31)),
            today = LocalDate(2026, 5, 31),
        )
    }
}
