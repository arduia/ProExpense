package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.preview.previewJournalEmptyDay
import com.arduia.expense.feature.history.ui.preview.previewJournalEmptyWeek
import com.arduia.expense.feature.history.ui.preview.previewJournalError
import com.arduia.expense.feature.history.ui.preview.previewJournalFilterEmpty
import com.arduia.expense.feature.history.ui.preview.previewJournalFiltered
import com.arduia.expense.feature.history.ui.preview.previewJournalFirstUse
import com.arduia.expense.feature.history.ui.preview.previewJournalLoading
import com.arduia.expense.feature.history.ui.preview.previewJournalPastWeek
import com.arduia.expense.feature.history.ui.preview.previewJournalRange
import com.arduia.expense.feature.history.ui.preview.previewJournalWeek
import com.arduia.expense.ui.design.FilterChip
import com.arduia.expense.ui.design.HomeBottomNav
import com.arduia.expense.ui.design.HomeNavTab
import com.arduia.expense.ui.design.ProFilterButton
import com.arduia.expense.ui.design.ProHeaderCircleButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMessageAction
import com.arduia.expense.ui.design.ProMessageState
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.ProTintHeader
import com.arduia.expense.ui.design.horizontalFadingEdge
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proHeaderTint
import com.arduia.expense.ui.design.proToastShadow
import com.arduia.expense.ui.design.rememberProSwipeGroupState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val HEADER_KEY = "journal-header"
private const val CARD_KEY = "journal-card"
private const val CARD_INDEX = 1

/** The card stays at the top only where it leaves most of the screen to the entries. */
private const val PINNED_CARD_MAX_SHARE = 3

private val HiddenCard = Modifier.graphicsLayer { alpha = 0f }.clearAndSetSemantics {}

/**
 * One week (or date range) of the Journal (REQ-HIS-2). The whole page scrolls; past the header its card
 * stays at the top.
 */
@Composable
fun JournalListScreen(
    state: JournalListUi,
    actions: JournalListActions,
    rowActions: JournalRowActions,
    selectedTab: HomeNavTab,
    onTabSelected: (HomeNavTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    swipeGroup: ProSwipeGroupState = rememberProSwipeGroupState(),
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val statusBarPx = WindowInsets.statusBars.getTop(LocalDensity.current)
    val cardGapPx = with(LocalDensity.current) { dimens.space16.roundToPx() }
    val bottomBarPx = with(LocalDensity.current) { dimens.navBarHeight.roundToPx() }
    var cardHeightPx by remember { mutableIntStateOf(0) }
    val isPinned by remember(listState, statusBarPx, cardGapPx, bottomBarPx) {
        derivedStateOf {
            val info = listState.layoutInfo
            val card = info.visibleItemsInfo.firstOrNull { it.key == CARD_KEY }
            val isPast =
                if (card != null) {
                    card.offset + cardGapPx < statusBarPx
                } else {
                    listState.firstVisibleItemIndex > CARD_INDEX
                }
            isPast && cardHeightPx * PINNED_CARD_MAX_SHARE <= info.viewportSize.height - bottomBarPx
        }
    }
    val returnToTop = remember { mutableStateOf(false) }
    ShowNewContentFromItsStart(
        state = state,
        listState = listState,
        toTop = returnToTop.value,
        cardOffset = cardGapPx - statusBarPx,
        isPinned = { isPinned },
    ) {
        returnToTop.value = false
    }
    LoadMoreNearEnd(listState, actions.onLoadMore)

    Box(modifier = modifier.fillMaxSize().background(colors.paper).navigationBarsPadding()) {
        Spacer(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // The header's wash scrolls away with the header.
                    val isAtTop = listState.firstVisibleItemIndex == 0
                    translationY = -(if (isAtTop) listState.firstVisibleItemScrollOffset.toFloat() else size.height)
                }.proHeaderTint(),
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = dimens.navShellBottomInset),
        ) {
            item(key = HEADER_KEY) { JournalHeader(eyebrow = state.eyebrow, actions = actions) }
            item(key = CARD_KEY) {
                Box(
                    Modifier
                        .padding(top = dimens.space16)
                        .padding(horizontal = dimens.screenPadding)
                        .onSizeChanged { cardHeightPx = it.height }
                        // The bar at the top stands in for the card while it is there.
                        .then(if (isPinned) HiddenCard else Modifier),
                ) { JournalCard(state = state, actions = actions, flat = false) }
            }
            item(key = "journal-chips") {
                JournalChipRow(
                    state = state,
                    actions = actions,
                    modifier = Modifier.padding(top = dimens.space8, bottom = dimens.space2),
                )
            }
            journalBody(state, actions, rowActions, swipeGroup) {
                returnToTop.value = true
                actions.onWeekShift(-1)
            }
        }
        if (isPinned) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .proToastShadow(RectangleShape)
                    .background(colors.surface)
                    // Keeps a tap on the bar's empty parts from reaching the row below it.
                    .pointerInput(Unit) {}
                    .statusBarsPadding()
                    .onSizeChanged { cardHeightPx = it.height }
                    .padding(horizontal = dimens.screenPadding),
            ) { JournalCard(state = state, actions = actions, flat = true) }
        }
        HomeBottomNav(
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            onAddClick = onAddClick,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** A new week, day, range or filter starts at its first entry instead of wherever the last one was scrolled to. */
@Composable
private fun ShowNewContentFromItsStart(
    state: JournalListUi,
    listState: LazyListState,
    toTop: Boolean,
    cardOffset: Int,
    isPinned: () -> Boolean,
    onShown: () -> Unit,
) {
    val shown = listOf(state.week?.weekStart, state.week?.selectedDay, state.range?.label, state.filter)
    var last by remember { mutableStateOf(shown) }
    LaunchedEffect(shown) {
        if (shown == last) return@LaunchedEffect
        last = shown
        when {
            toTop -> listState.requestScrollToItem(0)
            isPinned() -> listState.requestScrollToItem(CARD_INDEX, cardOffset)
        }
        onShown()
    }
}

private fun LazyListScope.journalBody(
    state: JournalListUi,
    actions: JournalListActions,
    rowActions: JournalRowActions,
    swipeGroup: ProSwipeGroupState,
    onPreviousWeek: () -> Unit,
) {
    val notice = state.notice
    when {
        state.isLoading -> item(key = "journal-loading") { JournalProgress(ProExpenseTheme.dimensions.space24) }
        notice != null -> item(key = "journal-notice") { JournalNoticeContent(notice, actions) }
        else -> journalDays(state.days, rowActions, swipeGroup)
    }
    if (state.previousWeek != null) {
        item(key = "journal-previous-week") {
            JournalPreviousWeekCard(
                week = state.previousWeek,
                onClick = onPreviousWeek,
                modifier =
                    Modifier
                        .padding(horizontal = ProExpenseTheme.dimensions.screenPadding)
                        .padding(top = ProExpenseTheme.dimensions.space18),
            )
        }
    }
    if (state.isLoadingMore) item(key = "journal-loading-more") { JournalProgress() }
}

@Composable
private fun JournalHeader(
    eyebrow: String?,
    actions: JournalListActions,
) {
    ProTintHeader(
        title = stringResource(R.string.journal_title),
        // Keeps the title in place until the month has been read.
        eyebrow = eyebrow ?: " ",
        eyebrowAsWritten = true,
    ) {
        ProHeaderCircleButton(
            glyph = ProIconGlyph.Search,
            contentDescription = stringResource(R.string.journal_search_open),
            onClick = actions.onSearch,
        )
        ProHeaderCircleButton(
            glyph = ProIconGlyph.Calendar,
            contentDescription = stringResource(R.string.journal_date_range_cd),
            onClick = actions.onDates,
        )
    }
}

@Composable
private fun JournalCard(
    state: JournalListUi,
    actions: JournalListActions,
    flat: Boolean,
) {
    if (state.range != null) {
        JournalRangeCard(range = state.range, onClear = actions.onClearRange, flat = flat)
    } else if (state.week != null) {
        JournalWeekStrip(
            weekStart = state.week.weekStart,
            today = state.week.today,
            selectedDay = state.week.selectedDay,
            onDayClick = actions.onDay,
            onWeekShift = actions.onWeekShift,
            onDayLongClick = actions.onHoldDay,
            onThisWeek = actions.onThisWeek,
            total = state.week.total,
            daysWithEntries = state.week.daysWithEntries,
            flat = flat,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalRangeCard(
    range: JournalRangeUi,
    onClear: () -> Unit,
    flat: Boolean,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.weekCard
    val entries = pluralStringResource(R.plurals.journal_entries, range.entryCount, range.entryCount)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(if (flat) Modifier else Modifier.proCardShadow(shape).background(colors.surface, shape))
                .padding(start = dimens.space16, end = dimens.space8, top = dimens.space10, bottom = dimens.space10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = range.label, style = typography.monoFigure, color = colors.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(dimens.space4)) {
                Text(
                    text = range.total,
                    style = typography.weekAmount,
                    color = colors.onSurface,
                    modifier = Modifier.alignByBaseline(),
                )
                Text(
                    text = "${stringResource(R.string.journal_spent)} · $entries",
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
        ProTextAction(
            text = stringResource(R.string.journal_date_range_clear),
            onClick = onClear,
            style = typography.bodySemiBold,
            color = colors.primaryText,
        )
    }
}

@Composable
private fun JournalChipRow(
    state: JournalListUi,
    actions: JournalListActions,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    val chosen = if (state.filter.kind?.ignoresCategories == true) emptySet() else state.filter.categoryIds
    val firstChosen = state.categories.firstOrNull { it.id in chosen }?.id
    var chosenX by remember { mutableIntStateOf(0) }
    var rowWidth by remember { mutableIntStateOf(0) }
    val edge = with(LocalDensity.current) { dimens.space44.roundToPx() * 2 }
    LaunchedEffect(firstChosen, chosenX, rowWidth) {
        // Chips keep their order; a chosen one that is out of sight is brought into view instead.
        val isHidden = chosenX < scroll.value || chosenX > scroll.value + rowWidth - edge
        if (firstChosen != null && rowWidth > 0 && isHidden) scroll.animateScrollTo((chosenX - edge).coerceAtLeast(0))
    }
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        // The button stays while the chips scroll. Its 48dp target reaches 6dp past its circle on each side.
        Spacer(Modifier.width(dimens.screenPadding - dimens.space6))
        JournalFilterButton(count = state.filter.activeCount, onClick = actions.onFilter)
        Row(
            modifier =
                Modifier
                    .weight(1f)
                    .onSizeChanged { rowWidth = it.width }
                    .horizontalFadingEdge(scroll)
                    .horizontalScroll(scroll),
            horizontalArrangement = Arrangement.spacedBy(dimens.space6),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            JournalChip(
                label = stringResource(R.string.journal_filter_all),
                selected = !state.filter.isActive,
                onClick = { actions.onCategory(null) },
            )
            state.categories.forEach { category ->
                JournalChip(
                    label = category.label,
                    selected = category.id in chosen,
                    onClick = { actions.onCategory(category.id) },
                    modifier =
                        if (category.id == firstChosen) {
                            Modifier.onPlaced { chosenX = it.positionInParent().x.toInt() }
                        } else {
                            Modifier
                        },
                )
            }
            Spacer(Modifier.width(dimens.screenPadding - dimens.space6))
        }
    }
}

@Composable
private fun JournalFilterButton(
    count: Int,
    onClick: () -> Unit,
) = ProFilterButton(
    count = count,
    contentDescription =
        if (count == 0) {
            stringResource(R.string.journal_filter_open)
        } else {
            pluralStringResource(R.plurals.journal_filter_open_count, count, count)
        },
    onClick = onClick,
)

@Composable
internal fun JournalChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = FilterChip(
    label = label,
    selected = selected,
    onClick = onClick,
    modifier = modifier,
    containerColor = ProExpenseTheme.colors.surface,
    minHeight = ProExpenseTheme.dimensions.chipButtonHeight,
)

@Composable
private fun JournalPreviousWeekCard(
    week: JournalPreviousWeekUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    val entries = pluralStringResource(R.plurals.journal_entries, week.entryCount, week.entryCount)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colors.surface)
                .border(BorderStroke(1.dp, colors.line), shape)
                .proClickable(onClick = onClick, shape = shape, role = Role.Button)
                .padding(horizontal = dimens.space16, vertical = dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProIcon(ProIconGlyph.Back, contentDescription = null, tint = colors.primaryText, size = dimens.iconInline)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.journal_week_previous),
                style = typography.bodySemiBold,
                color = colors.onSurface,
            )
            Text(text = "${week.dates} · $entries", style = typography.caption, color = colors.onSurfaceMuted)
        }
        Text(text = week.total, style = typography.listAmount, color = colors.onSurface)
    }
}

@Composable
private fun JournalNoticeContent(
    notice: JournalNotice,
    actions: JournalListActions,
) {
    val add = stringResource(R.string.journal_empty_day_action)
    val clearFilter = ProMessageAction(stringResource(R.string.journal_filtered_empty_action), actions.onClearFilter)
    when (notice) {
        JournalNotice.FirstUse ->
            ProMessageState(
                glyph = ProIconGlyph.Journal,
                title = stringResource(R.string.journal_empty_title),
                body = stringResource(R.string.journal_empty_body),
                primary = ProMessageAction(stringResource(R.string.journal_empty_action), actions.onAdd),
            )
        JournalNotice.Failed -> JournalFailed(onRetry = actions.onRetry)
        is JournalNotice.EmptyDay ->
            if (notice.filtered) {
                ProMessageState(
                    glyph = ProIconGlyph.Filter,
                    title = stringResource(R.string.journal_filter_empty_day_title, notice.label),
                    body = stringResource(R.string.journal_filter_empty_day_body),
                    primary = clearFilter,
                )
            } else {
                ProMessageState(
                    glyph = ProIconGlyph.Journal,
                    title = stringResource(R.string.journal_empty_day_title, notice.label),
                    body = stringResource(R.string.journal_empty_day_body),
                    primary = ProMessageAction(add) { actions.onAddForDay(notice.day) },
                )
            }
        is JournalNotice.EmptyWeek ->
            JournalEmptyWeek(
                notice,
                actions,
                fallback =
                    if (notice.filtered) clearFilter else ProMessageAction(add) { actions.onAddForDay(notice.lastDay) },
            )
        is JournalNotice.EmptyRange ->
            ProMessageState(
                glyph = ProIconGlyph.Calendar,
                title = stringResource(R.string.journal_range_empty_title),
                body = stringResource(R.string.journal_range_empty_body),
                primary = clearFilter.takeIf { notice.filtered },
            )
    }
}

@Composable
private fun JournalEmptyWeek(
    notice: JournalNotice.EmptyWeek,
    actions: JournalListActions,
    fallback: ProMessageAction,
) {
    val latest = notice.latest
    ProMessageState(
        glyph = if (notice.filtered) ProIconGlyph.Filter else ProIconGlyph.Journal,
        title =
            stringResource(
                if (notice.filtered) R.string.journal_filter_empty_title else R.string.journal_empty_week_title,
            ),
        body =
            when {
                latest != null && notice.filtered -> stringResource(R.string.journal_filter_empty_body, latest)
                latest != null -> stringResource(R.string.journal_empty_week_body, latest)
                notice.filtered -> stringResource(R.string.journal_filter_empty_none_body)
                else -> stringResource(R.string.journal_empty_week_first_body)
            },
        primary =
            if (latest == null) {
                fallback
            } else {
                ProMessageAction(stringResource(R.string.journal_go_to, latest), actions.onGoToLatest)
            },
        secondary = fallback.takeIf { latest != null },
    )
}

@Composable
internal fun JournalFailed(onRetry: () -> Unit) =
    ProMessageState(
        glyph = ProIconGlyph.Refresh,
        title = stringResource(R.string.journal_error_title),
        body = stringResource(R.string.journal_error_body),
        primary = ProMessageAction(stringResource(R.string.journal_try_again), onRetry),
    )

@Composable
private fun JournalListPreviewHost(state: JournalListUi) {
    ProExpenseTheme {
        JournalListScreen(
            state = state,
            actions = JournalListActions(),
            rowActions = JournalRowActions(),
            selectedTab = HomeNavTab.Journal,
            onTabSelected = {},
            onAddClick = {},
        )
    }
}

@Preview(
    name = "Journal — this week",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListWeekPreview() = JournalListPreviewHost(previewJournalWeek)

@Preview(
    name = "Journal — past week",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListPastPreview() = JournalListPreviewHost(previewJournalPastWeek)

@Preview(
    name = "Journal — empty day",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListEmptyDayPreview() = JournalListPreviewHost(previewJournalEmptyDay)

@Preview(
    name = "Journal — empty week",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListEmptyWeekPreview() = JournalListPreviewHost(previewJournalEmptyWeek)

@Preview(
    name = "Journal — filtered",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListFilteredPreview() = JournalListPreviewHost(previewJournalFiltered)

@Preview(
    name = "Journal — nothing in filter",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListFilterEmptyPreview() = JournalListPreviewHost(previewJournalFilterEmpty)

@Preview(
    name = "Journal — date range",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListRangePreview() = JournalListPreviewHost(previewJournalRange)

@Preview(
    name = "Journal — first use",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListFirstUsePreview() = JournalListPreviewHost(previewJournalFirstUse)

@Preview(
    name = "Journal — loading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListLoadingPreview() = JournalListPreviewHost(previewJournalLoading)

@Preview(
    name = "Journal — could not read",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalListErrorPreview() = JournalListPreviewHost(previewJournalError)
