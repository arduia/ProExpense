package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.history.JournalSearchText
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.preview.JournalFilterUi
import com.arduia.expense.feature.history.ui.preview.previewJournalSearchFailed
import com.arduia.expense.feature.history.ui.preview.previewJournalSearchNone
import com.arduia.expense.feature.history.ui.preview.previewJournalSearchResults
import com.arduia.expense.feature.history.ui.preview.previewJournalSearchStart
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMessageState
import com.arduia.expense.ui.design.ProSurfaceChip
import com.arduia.expense.ui.design.ProSwipeGroupState
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.ProTintHeader
import com.arduia.expense.ui.design.SearchField
import com.arduia.expense.ui.design.horizontalFadingEdge
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proHeaderTint
import com.arduia.expense.ui.design.proIconClickable
import com.arduia.expense.ui.design.rememberProSwipeGroupState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Search over every entry (REQ-HIS-2 R1): recent searches first, then the matches of the last finished search. */
@Composable
fun JournalSearchScreen(
    state: JournalSearchUi,
    actions: JournalSearchActions,
    rowActions: JournalRowActions,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    swipeGroup: ProSwipeGroupState = rememberProSwipeGroupState(),
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val focus = remember { FocusRequester() }
    // Only on opening: coming back from an entry leaves the results free of the keyboard.
    var focused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!focused) focus.requestFocus()
        focused = true
    }
    LaunchedEffect(state.results?.query) {
        if (state.results != null && !listState.isScrollInProgress) listState.scrollToItem(0)
    }
    LoadMoreNearEnd(listState, actions.onLoadMore)
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .proHeaderTint()
                .navigationBarsPadding()
                .imePadding(),
    ) {
        ProTintHeader(title = stringResource(R.string.journal_search_title)) {
            ProTextAction(
                text = stringResource(R.string.journal_search_cancel),
                onClick = actions.onCancel,
                style = ProExpenseTheme.typography.bodySemiBold,
                color = colors.primaryText,
            )
        }
        SearchField(
            value = state.query,
            onValueChange = actions.onQuery,
            placeholder = stringResource(R.string.journal_search_placeholder),
            active = true,
            onSearch = actions.onSubmit,
            modifier =
                Modifier
                    .padding(horizontal = dimens.screenPadding)
                    .padding(top = dimens.space10)
                    .focusRequester(focus),
        )
        if (state.rangeLabel != null) {
            JournalSearchDates(label = state.rangeLabel, onClear = actions.onAllDates)
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = dimens.space32),
        ) { searchBody(state, actions, rowActions, swipeGroup) }
    }
}

private fun LazyListScope.searchBody(
    state: JournalSearchUi,
    actions: JournalSearchActions,
    rowActions: JournalRowActions,
    swipeGroup: ProSwipeGroupState,
) {
    val results = state.results
    when {
        state.failed -> item(key = "search-failed") { JournalFailed(onRetry = actions.onRetry) }
        // The first results replace the start page; until then nothing claims "no matches".
        state.query.isBlank() || results == null -> searchStart(state, actions)
        results.days.isEmpty() ->
            item(key = "search-none") {
                ProMessageState(
                    glyph = ProIconGlyph.Search,
                    title = stringResource(R.string.journal_no_matches_title, results.query),
                    body = stringResource(R.string.journal_no_matches_body),
                )
            }
        else -> {
            item(key = "search-summary") { SearchSummary(results) }
            journalDays(results.days, rowActions, swipeGroup) { JournalSearchText.matches(it, results.query) }
            if (state.isLoadingMore) item(key = "search-loading-more") { JournalProgress() }
        }
    }
}

private fun LazyListScope.searchStart(
    state: JournalSearchUi,
    actions: JournalSearchActions,
) {
    if (state.recents.isNotEmpty()) {
        item(key = "recent-title") {
            SearchSectionTitle(stringResource(R.string.journal_recent_searches)) {
                ProTextAction(
                    text = stringResource(R.string.journal_recent_clear_all),
                    onClick = actions.onClearRecents,
                    style = ProExpenseTheme.typography.bodySemiBold,
                    color = ProExpenseTheme.colors.primaryText,
                )
            }
        }
        item(key = "recents") { RecentSearches(state.recents, actions) }
    }
    if (state.categories.isNotEmpty()) {
        item(key = "categories-title") { SearchSectionTitle(stringResource(R.string.journal_try_category)) }
        item(key = "categories") { SearchCategories(state.categories, actions.onQuery) }
    }
}

@Composable
private fun SearchSectionTitle(
    title: String,
    action: @Composable () -> Unit = {},
) {
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.screenPadding)
                .padding(start = dimens.space4, top = dimens.space18, bottom = dimens.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = ProExpenseTheme.typography.bodySemiBold,
            color = ProExpenseTheme.colors.onSurfaceVariant,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        action()
    }
}

@Composable
private fun RecentSearches(
    recents: List<String>,
    actions: JournalSearchActions,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.card
    Column(modifier = Modifier.padding(horizontal = dimens.screenPadding).background(colors.surface, shape)) {
        recents.forEachIndexed { index, term ->
            if (index > 0) Spacer(Modifier.fillMaxWidth().background(colors.lineSoft).padding(top = 1.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier =
                        Modifier
                            .weight(1f)
                            .proClickable(onClick = { actions.onQuery(term) }, shape = shape, role = Role.Button)
                            .padding(horizontal = dimens.space16, vertical = dimens.space16),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dimens.space12),
                ) {
                    ProIcon(
                        ProIconGlyph.Clock,
                        contentDescription = null,
                        tint = colors.onSurfaceMuted,
                        size = dimens.iconInline,
                    )
                    Text(
                        text = term,
                        style = ProExpenseTheme.typography.bodySemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier.proIconClickable(onClick = { actions.onRemoveRecent(term) }),
                    contentAlignment = Alignment.Center,
                ) {
                    ProIcon(
                        ProIconGlyph.Close,
                        contentDescription = stringResource(R.string.journal_recent_remove, term),
                        tint = colors.onSurfaceMuted,
                        size = dimens.iconInline,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchCategories(
    categories: List<JournalFilterUi>,
    onQuery: (String) -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val scroll = rememberScrollState()
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = dimens.space6)
                .horizontalFadingEdge(scroll)
                .horizontalScroll(scroll),
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        Spacer(Modifier.width(dimens.screenPadding - dimens.space6))
        categories.forEach { category ->
            ProSurfaceChip(label = category.label, selected = false, onClick = { onQuery(category.label) })
        }
        Spacer(Modifier.width(dimens.screenPadding - dimens.space6))
    }
}

@Composable
private fun SearchSummary(results: JournalSearchResultsUi) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.screenPadding + dimens.space4)
                .padding(top = dimens.space18)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        Text(
            text = pluralStringResource(R.plurals.journal_entries, results.entryCount, results.entryCount),
            style = typography.bodySemiBold,
            color = colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(text = results.total, style = typography.listAmount, color = colors.onSurface)
        Text(text = stringResource(R.string.journal_spent), style = typography.caption, color = colors.onSurfaceMuted)
    }
}

/** A date range set in the Journal also narrows its search; tapping it searches every date. */
@Composable
private fun JournalSearchDates(
    label: String,
    onClear: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val description = stringResource(R.string.journal_search_dates_clear, label)
    Row(
        modifier =
            Modifier
                .padding(start = dimens.screenPadding, top = dimens.space10)
                .background(colors.onSurface, ProExpenseTheme.shapes.chip)
                .proClickable(onClick = onClear, shape = ProExpenseTheme.shapes.chip, role = Role.Button)
                .semantics(mergeDescendants = true) { contentDescription = description }
                .heightIn(min = dimens.space44)
                .padding(horizontal = dimens.space16, vertical = dimens.space8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        Text(text = label, style = ProExpenseTheme.typography.chipLabelSelected, color = colors.paper)
        ProIcon(ProIconGlyph.Close, contentDescription = null, tint = colors.paper, size = dimens.iconClear)
    }
}

@Composable
private fun JournalSearchPreviewHost(state: JournalSearchUi) {
    ProExpenseTheme {
        JournalSearchScreen(state = state, actions = JournalSearchActions(), rowActions = JournalRowActions())
    }
}

@Preview(
    name = "Journal search — just opened",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalSearchStartPreview() = JournalSearchPreviewHost(previewJournalSearchStart)

@Preview(
    name = "Journal search — results",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalSearchResultsPreview() = JournalSearchPreviewHost(previewJournalSearchResults)

@Preview(
    name = "Journal search — no matches",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalSearchNonePreview() = JournalSearchPreviewHost(previewJournalSearchNone)

@Preview(
    name = "Journal search — could not read",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun JournalSearchFailedPreview() = JournalSearchPreviewHost(previewJournalSearchFailed)
