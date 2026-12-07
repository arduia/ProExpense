package com.arduia.expense.feature.history.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.preview.JournalListUiState
import com.arduia.expense.feature.history.ui.preview.previewJournalEmpty
import com.arduia.expense.feature.history.ui.preview.previewJournalList
import com.arduia.expense.feature.history.ui.preview.previewJournalLoading
import com.arduia.expense.feature.history.ui.preview.previewJournalSearchEmpty
import com.arduia.expense.feature.history.ui.preview.previewJournalWeek
import com.arduia.expense.ui.design.DayHeader
import com.arduia.expense.ui.design.EmptyStateContent
import com.arduia.expense.ui.design.FilterChip
import com.arduia.expense.ui.design.HomeBottomNav
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProHeaderCircleButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProRowKind
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.ProTintHeader
import com.arduia.expense.ui.design.ProTransactionRowModel
import com.arduia.expense.ui.design.SearchField
import com.arduia.expense.ui.design.TransactionRow
import com.arduia.expense.ui.design.horizontalFadingEdge
import com.arduia.expense.ui.design.proBoundedRipple
import com.arduia.expense.ui.design.proCircularRippleClickable
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proHeaderTint
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun JournalListScreen(
    state: JournalListUiState,
    onQueryChange: (String) -> Unit,
    onFilterSelected: (String) -> Unit,
    onRowClick: (ProTransactionRowModel) -> Unit,
    onRowLongPress: (ProTransactionRowModel) -> Unit,
    selectedTab: HomeNavTab,
    onTabSelected: (HomeNavTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    dateRangeLabel: String? = null,
    onDateRangeClick: () -> Unit = {},
    onClearDateRange: () -> Unit = {},
    isLoadingMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    eyebrow: String? = null,
    week: JournalWeekUi? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val listState = rememberLazyListState()
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    val searchMode = searchOpen || state.searchActive
    val searchFocus = remember { FocusRequester() }
    LaunchedEffect(searchOpen) {
        if (searchOpen) searchFocus.requestFocus()
    }
    BackHandler(enabled = searchMode) {
        onQueryChange("")
        searchOpen = false
    }
    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            layoutInfo.totalItemsCount > 0 && lastVisibleIndex >= layoutInfo.totalItemsCount - 5
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) onLoadMore()
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .navigationBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize().proHeaderTint()) {
            if (searchMode) {
                ProTintHeader(title = stringResource(R.string.journal_search_title)) {
                    ProTextAction(
                        color = colors.primaryText,
                        text = stringResource(R.string.journal_search_cancel),
                        onClick = {
                            onQueryChange("")
                            searchOpen = false
                        },
                    )
                }
                SearchField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = stringResource(R.string.journal_search_placeholder),
                    active = true,
                    modifier =
                        Modifier
                            .padding(horizontal = dimens.screenPadding)
                            .padding(top = dimens.space12)
                            .focusRequester(searchFocus),
                )
            } else {
                ProTintHeader(
                    title = stringResource(R.string.journal_title),
                    eyebrow = eyebrow ?: stringResource(R.string.journal_eyebrow),
                ) {
                    ProHeaderCircleButton(
                        glyph = ProIconGlyph.Search,
                        contentDescription = stringResource(R.string.journal_search_open),
                        onClick = { searchOpen = true },
                    )
                    ProHeaderCircleButton(
                        glyph = ProIconGlyph.Calendar,
                        contentDescription = stringResource(R.string.journal_date_range_cd),
                        onClick = onDateRangeClick,
                    )
                }
            }

            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            ) {
                // A single picked day is shown by the week strip, so only a wider range gets a chip.
                val rangeChipLabel = dateRangeLabel.takeIf { week?.selectedDay == null }
                // The date-range chip stays visible during search — an active range still
                // constrains results. Category chips hide so query results get the room.
                // With rows on screen the strip and chips scroll away with the list, so short windows
                // and large text still leave room for the entries.
                val listMode = state.days.isNotEmpty()
                val topControls: @Composable () -> Unit = {
                    Column {
                        if (!searchMode && week != null) {
                            JournalWeekStrip(
                                weekStart = week.weekStart,
                                today = week.today,
                                selectedDay = week.selectedDay,
                                onDayClick = week.onDayClick,
                                onWeekShift = week.onWeekShift,
                                onDayLongClick = week.onAddForDay,
                                onThisWeek = week.onThisWeek,
                                modifier =
                                    Modifier
                                        .padding(horizontal = dimens.screenPadding)
                                        .padding(top = dimens.space16),
                            )
                        }
                        if (rangeChipLabel != null || !searchMode) {
                            val chipScroll = rememberScrollState()
                            Row(
                                modifier =
                                    Modifier
                                        .padding(top = dimens.space16)
                                        .fillMaxWidth()
                                        .horizontalFadingEdge(chipScroll)
                                        .horizontalScroll(chipScroll),
                                horizontalArrangement = Arrangement.spacedBy(dimens.space6),
                            ) {
                                Spacer(Modifier.width(dimens.screenPadding - dimens.space6))
                                if (rangeChipLabel != null) {
                                    DateRangeChip(
                                        label = rangeChipLabel,
                                        onClick = onDateRangeClick,
                                        onClear = onClearDateRange,
                                    )
                                }
                                if (!searchMode) {
                                    state.filters.forEach { filter ->
                                        FilterChip(
                                            label = filter.label,
                                            selected = filter.id == state.selectedFilterId,
                                            onClick = { onFilterSelected(filter.id) },
                                        )
                                    }
                                }
                                Spacer(Modifier.width(dimens.screenPadding - dimens.space6))
                            }
                        }
                    }
                }
                if (!listMode) topControls()

                val hasActiveFilter = dateRangeLabel != null || state.selectedFilterId != "all"
                val pickedDayOnly = week?.selectedDay != null && state.selectedFilterId == "all"
                if (state.isLoading && state.days.isEmpty()) {
                    // Records load asynchronously after first composition — without this, "no data
                    // yet" and "genuinely no records" render identically and the empty-state
                    // illustration flashes on every visit for a user who actually has records.
                    // Only for the initial load though: a reload with rows already on screen keeps
                    // showing them (blanking mid-reload is the Journal "blink" glitch).
                    Box(modifier = Modifier.weight(1f).fillMaxWidth())
                } else if (state.searchActive && state.days.isEmpty()) {
                    JournalNoResults(
                        query = state.query,
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                    )
                } else if (!state.searchActive && state.days.isEmpty() && pickedDayOnly && week != null) {
                    JournalEmptyDay(
                        dayLabel = week.selectedDayLabel.orEmpty(),
                        onAdd = { week.selectedDay?.let(week.onAddForDay) ?: onAddClick() },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                } else if (!state.searchActive && state.days.isEmpty() && hasActiveFilter) {
                    JournalFilteredEmpty(
                        onClearFilter = {
                            onClearDateRange()
                            onFilterSelected("all")
                        },
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                    )
                } else if (!state.searchActive && state.days.isEmpty()) {
                    EmptyStateContent(
                        title = stringResource(R.string.journal_empty_title),
                        subtitle = stringResource(R.string.journal_empty_body),
                        actionLabel = stringResource(R.string.journal_empty_action),
                        onActionClick = onAddClick,
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = dimens.navShellBottomInset),
                    ) {
                        item(key = "journal-top-controls") {
                            Box(Modifier.padding(bottom = dimens.space12)) { topControls() }
                        }
                        state.days.forEach { day ->
                            item(key = "header-${day.id}") {
                                Box(Modifier.padding(horizontal = dimens.screenPadding)) {
                                    DayHeader(title = day.title, total = day.total)
                                }
                            }
                            itemsIndexed(
                                items = day.rows,
                                key = { _, row -> row.id },
                            ) { index, row ->
                                // Quick-note edits a FinanceRecord's note directly — meaningless for a
                                // Split/Debt row (its "note" is the split title, or there's no backing
                                // record at all for a toggle-off debt), so only offer it for plain rows.
                                val supportsQuickNote =
                                    row.rowKind == ProRowKind.EXPENSE || row.rowKind == ProRowKind.INCOME
                                Box(
                                    modifier =
                                        Modifier
                                            .padding(horizontal = dimens.screenPadding)
                                            .background(colors.surface, journalRowShape(index, day.rows.lastIndex))
                                            .clip(journalRowShape(index, day.rows.lastIndex))
                                            .combinedClickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = proBoundedRipple(),
                                                onClick = { onRowClick(row) },
                                                onLongClick =
                                                    if (supportsQuickNote) {
                                                        { onRowLongPress(row) }
                                                    } else {
                                                        null
                                                    },
                                            ).padding(horizontal = dimens.space12),
                                ) {
                                    TransactionRow(
                                        categoryId = row.categoryId,
                                        note = row.note,
                                        meta = row.meta,
                                        amount = row.amount,
                                        isIncome = row.isIncome,
                                        tag = row.tag,
                                        showDivider = index < day.rows.lastIndex,
                                        rowKind = row.rowKind,
                                    )
                                }
                            }
                        }
                        if (isLoadingMore) {
                            item(key = "journal-loading-more") {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = dimens.space16),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        modifier =
                                            Modifier
                                                .height(dimens.iconInline)
                                                .width(dimens.iconInline),
                                        color = colors.onSurfaceMuted,
                                        strokeWidth = 2.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!searchMode) {
            HomeBottomNav(
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
                onAddClick = onAddClick,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

private val JournalRowRadius = 16.dp

private fun journalRowShape(
    index: Int,
    lastIndex: Int,
): RoundedCornerShape =
    RoundedCornerShape(
        topStart = if (index == 0) JournalRowRadius else 0.dp,
        topEnd = if (index == 0) JournalRowRadius else 0.dp,
        bottomStart = if (index == lastIndex) JournalRowRadius else 0.dp,
        bottomEnd = if (index == lastIndex) JournalRowRadius else 0.dp,
    )

/** Week-strip wiring for [JournalListScreen]; null hides the strip (previews of other states). */
data class JournalWeekUi(
    val weekStart: LocalDate,
    val today: LocalDate,
    val selectedDay: LocalDate?,
    val selectedDayLabel: String?,
    val onDayClick: (LocalDate) -> Unit,
    val onWeekShift: (Int) -> Unit,
    val onThisWeek: () -> Unit = {},
    val onAddForDay: (LocalDate) -> Unit = {},
)

@Composable
private fun JournalEmptyDay(
    dayLabel: String,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Box(modifier = modifier.padding(horizontal = dimens.screenPadding).padding(top = dimens.space16)) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(colors.surface, ProExpenseTheme.shapes.card)
                    .padding(dimens.space20),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            Box(
                modifier =
                    Modifier
                        .background(colors.primaryTint, ProExpenseTheme.shapes.tile)
                        .padding(dimens.space12),
            ) {
                ProIcon(
                    glyph = ProIconGlyph.Note,
                    contentDescription = null,
                    tint = colors.primaryText,
                    size = dimens.iconInline,
                )
            }
            Text(
                text = stringResource(R.string.journal_empty_day_title, dayLabel),
                style = typography.bodySemiBold,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.journal_empty_day_body),
                style = typography.caption,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
            )
            ProButton(
                text = stringResource(R.string.journal_empty_day_action),
                onClick = onAdd,
                fillMaxWidth = true,
                modifier = Modifier.padding(top = dimens.space8),
            )
        }
    }
}

@Composable
private fun DateRangeChip(
    label: String,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.chip

    Row(
        modifier =
            modifier
                .clip(shape)
                .background(colors.onSurface)
                .border(BorderStroke(1.dp, colors.onSurface), shape)
                .proClickable(onClick = onClick, shape = shape)
                .padding(start = dimens.space12, end = dimens.space8, top = dimens.space6, bottom = dimens.space6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        Text(
            text = label,
            style = typography.chipLabelSelected,
            color = colors.paper,
        )
        // No proIconClickable here — its 48dp minimum-size box would double the chip's height
        // relative to the FilterChips beside it. The X is a secondary micro-target inside an
        // already-tappable chip, so an unbounded ripple without size inflation is enough.
        ProIcon(
            glyph = ProIconGlyph.Close,
            contentDescription = stringResource(R.string.journal_date_range_clear),
            tint = colors.paper,
            size = dimens.iconClear,
            modifier =
                Modifier
                    .clip(CircleShape)
                    .proCircularRippleClickable(onClick = onClear, role = Role.Button),
        )
    }
}

@Composable
private fun JournalFilteredEmpty(
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val titleStyle =
        typography.bodySemiBold.copy(
            fontSize = typography.sectionHead.fontSize,
            lineHeight = typography.sectionHead.lineHeight,
        )

    Column(
        modifier = modifier.padding(horizontal = dimens.space32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ProIcon(
            glyph = ProIconGlyph.Calendar,
            contentDescription = null,
            tint = colors.muted2,
            size = dimens.space32,
        )
        Text(
            text = stringResource(R.string.journal_filtered_empty_title),
            style = titleStyle,
            color = colors.onSurface,
            modifier = Modifier.padding(top = dimens.space18),
        )
        Text(
            text = stringResource(R.string.journal_filtered_empty_body),
            style = typography.body,
            color = colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = dimens.space8),
        )
        ProButton(
            text = stringResource(R.string.journal_filtered_empty_action),
            onClick = onClearFilter,
            variant = ProButtonVariant.Secondary,
            size = ProButtonSize.Md,
            modifier = Modifier.padding(top = dimens.space20),
        )
    }
}

@Composable
private fun JournalNoResults(
    query: String,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val titleStyle =
        typography.bodySemiBold.copy(
            fontSize = typography.sectionHead.fontSize,
            lineHeight = typography.sectionHead.lineHeight,
        )

    Column(
        modifier = modifier.padding(horizontal = dimens.space32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ProIcon(
            glyph = ProIconGlyph.Search,
            contentDescription = null,
            tint = colors.muted2,
            size = dimens.space32,
        )
        Text(
            text = stringResource(R.string.journal_no_matches_title),
            style = titleStyle,
            color = colors.onSurface,
            modifier = Modifier.padding(top = dimens.space18),
        )
        Text(
            text = stringResource(R.string.journal_no_matches_body, query),
            style = typography.body,
            color = colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = dimens.space8),
        )
    }
}

@Preview(
    name = "Journal — date grouped",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListPreview() {
    ProExpenseTheme {
        JournalListScreen(
            state = previewJournalList,
            onQueryChange = {},
            onFilterSelected = {},
            onRowClick = {},
            onRowLongPress = {},
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
            week = previewJournalWeek,
        )
    }
}

@Preview(
    name = "Journal — dark",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        JournalListScreen(
            state = previewJournalList,
            onQueryChange = {},
            onFilterSelected = {},
            onRowClick = {},
            onRowLongPress = {},
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
            week = previewJournalWeek,
        )
    }
}

@Preview(
    name = "Journal — no results",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalSearchEmptyPreview() {
    ProExpenseTheme {
        JournalListScreen(
            state = previewJournalSearchEmpty,
            onQueryChange = {},
            onFilterSelected = {},
            onRowClick = {},
            onRowLongPress = {},
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}

@Preview(
    name = "Journal — date range active",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListDateRangeActivePreview() {
    ProExpenseTheme {
        JournalListScreen(
            state = previewJournalList,
            onQueryChange = {},
            onFilterSelected = {},
            onRowClick = {},
            onRowLongPress = {},
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
            dateRangeLabel = "May 1 – May 15",
        )
    }
}

@Preview(
    name = "Journal — empty",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListEmptyPreview() {
    ProExpenseTheme {
        JournalListScreen(
            state = previewJournalEmpty,
            onQueryChange = {},
            onFilterSelected = {},
            onRowClick = {},
            onRowLongPress = {},
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}

@Preview(
    name = "Journal — loading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListLoadingPreview() {
    ProExpenseTheme {
        JournalListScreen(
            state = previewJournalLoading,
            onQueryChange = {},
            onFilterSelected = {},
            onRowClick = {},
            onRowLongPress = {},
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}

@Preview(
    name = "Journal — filtered empty",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListFilteredEmptyPreview() {
    ProExpenseTheme {
        JournalListScreen(
            state = previewJournalEmpty,
            onQueryChange = {},
            onFilterSelected = {},
            onRowClick = {},
            onRowLongPress = {},
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
            dateRangeLabel = "May 1 – May 15",
        )
    }
}

@Preview(
    name = "Journal — loading more",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListLoadingMorePreview() {
    ProExpenseTheme {
        JournalListScreen(
            state = previewJournalList,
            onQueryChange = {},
            onFilterSelected = {},
            onRowClick = {},
            onRowLongPress = {},
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
            isLoadingMore = true,
        )
    }
}

@Preview(
    name = "Journal — picked day with nothing logged",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListEmptyDayPreview() {
    ProExpenseTheme {
        JournalListScreen(
            state = previewJournalList.copy(days = emptyList()),
            onQueryChange = {},
            onFilterSelected = {},
            onRowClick = {},
            onRowLongPress = {},
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
            dateRangeLabel = "May 22 – May 22",
            week = com.arduia.expense.feature.history.ui.preview.previewJournalWeekEmptyDay,
        )
    }
}
