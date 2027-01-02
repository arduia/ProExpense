package com.arduia.expense.feature.loan.ui.people

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.loan.FriendFilter
import com.arduia.expense.feature.loan.R
import com.arduia.expense.ui.design.ProAlertBanner
import com.arduia.expense.ui.design.ProAlertTone
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProChoiceChips
import com.arduia.expense.ui.design.ProDuoGlyph
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProHeaderIconButton
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInfoPill
import com.arduia.expense.ui.design.ProInfoPillTone
import com.arduia.expense.ui.design.ProMessageAction
import com.arduia.expense.ui.design.ProMessageState
import com.arduia.expense.ui.design.SearchField
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proListRowShape
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.first

const val FRIENDS_LIST_TAG = "friends-list"

@Composable
fun PeopleScreen(
    state: PeopleUiState,
    actions: PeopleActions,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(ProExpenseTheme.colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProFlatHeader(
            title = stringResource(R.string.people_title),
            eyebrow = stringResource(R.string.people_eyebrow),
            onBack = actions.onBack,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(dimens.space8)) {
                    ProHeaderIconButton(
                        glyph = ProIconGlyph.Qr,
                        contentDescription = stringResource(R.string.friends_code_cd),
                        onClick = actions.onCode,
                        modifier = Modifier.testTag("friends-code"),
                    )
                    ProHeaderIconButton(
                        glyph = ProIconGlyph.Plus,
                        contentDescription = stringResource(R.string.friends_add_cd),
                        onClick = actions.onAddFriend,
                        modifier = Modifier.testTag("friends-add"),
                    )
                }
            },
        )
        // Nothing below the header until the data has settled, so empty never shows for data still loading.
        if (state.isLoading) return@Column
        val sections = state.sections()
        ShowNewFriend(state, sections.size, listState)
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(FRIENDS_LIST_TAG),
            state = listState,
            // Room for a toast, so the last friend can always be scrolled clear of it.
            contentPadding = PaddingValues(bottom = dimens.toastMinHeight + dimens.space44),
        ) {
            items(sections, key = { it.name }, contentType = { it }) { section ->
                Box(Modifier.padding(top = dimens.space16)) {
                    PeopleSection(section, state, actions) {
                        listState.requestScrollToItem(0)
                        actions.onFilter(it)
                    }
                }
            }
            itemsIndexed(
                items = state.rows,
                key = { _, row -> "${row.key}|${row.currencyCode}" },
                contentType = { _, _ -> "row" },
            ) { index, row ->
                FriendListRow(
                    row = row,
                    isFirst = index == 0,
                    isLast = index == state.rows.lastIndex,
                    highlighted = row.key == state.highlightKey,
                    onClick = { actions.onPersonClick(row) },
                )
            }
            fromSplitsGroup(state, actions)
        }
    }
}

/** What stands above the rows, in order. */
private enum class PeopleSectionKind { Question, Totals, Filter, Search, Count, Message }

private fun PeopleUiState.sections(): List<PeopleSectionKind> =
    buildList {
        if (pendingPair != null) add(PeopleSectionKind.Question)
        if (showTotals) add(PeopleSectionKind.Totals)
        if (hasFriends) add(PeopleSectionKind.Filter)
        if (showSearch) add(PeopleSectionKind.Search)
        if (showSearch && query.isNotBlank() && !isEmpty) add(PeopleSectionKind.Count)
        if (isEmpty) add(PeopleSectionKind.Message)
    }

@Composable
private fun PeopleSection(
    section: PeopleSectionKind,
    state: PeopleUiState,
    actions: PeopleActions,
    onFilter: (FriendFilter) -> Unit,
) {
    val inset = Modifier.padding(horizontal = ProExpenseTheme.dimensions.screenPadding)
    when (section) {
        PeopleSectionKind.Question ->
            state.pendingPair?.let { (a, b) ->
                ProAlertBanner(
                    message = stringResource(R.string.people_pending_banner, a, b),
                    modifier = inset,
                    tone = ProAlertTone.Info,
                    actionLabel = stringResource(R.string.people_pending_action),
                    onAction = actions.onReviewPair,
                )
            }
        PeopleSectionKind.Totals -> PeopleTotals(state.owedToYouLabel, state.youOweLabel, inset)
        PeopleSectionKind.Filter ->
            ProChoiceChips(
                options = FriendFilter.entries.map { stringResource(it.label()) },
                selectedIndex = state.filter.ordinal,
                onSelected = { onFilter(FriendFilter.entries[it]) },
            )
        PeopleSectionKind.Search ->
            SearchField(
                value = state.query,
                onValueChange = actions.onQueryChange,
                placeholder = stringResource(R.string.people_search_hint),
                modifier = inset,
                active = state.query.isNotEmpty(),
            )
        PeopleSectionKind.Count ->
            Text(
                text = stringResource(R.string.people_search_count, state.found, state.totalInFilter),
                style = ProExpenseTheme.typography.caption,
                color = ProExpenseTheme.colors.onSurfaceMuted,
                modifier = inset,
            )
        PeopleSectionKind.Message -> PeopleMessage(state, actions, onFilter)
    }
}

private fun FriendFilter.label(): Int =
    when (this) {
        FriendFilter.ALL -> R.string.friends_filter_all
        FriendFilter.OWES_YOU -> R.string.friends_filter_owes_you
        FriendFilter.YOU_OWE -> R.string.friends_filter_you_owe
        FriendFilter.SETTLED -> R.string.friends_filter_settled
    }

@Composable
private fun PeopleMessage(
    state: PeopleUiState,
    actions: PeopleActions,
    onFilter: (FriendFilter) -> Unit,
) {
    val query = state.query.trim()
    when {
        !state.hasFriends ->
            ProMessageState(
                glyph = ProDuoGlyph.Friends,
                title = stringResource(R.string.friends_none_title),
                body = stringResource(R.string.friends_none_body),
                primary = ProMessageAction(stringResource(R.string.people_split_a_bill), actions.onSplitBill),
                secondary = ProMessageAction(stringResource(R.string.people_record_a_loan), actions.onRecordLoan),
            )
        query.isNotEmpty() -> {
            val clear = ProMessageAction(stringResource(R.string.people_search_clear)) { actions.onQueryChange("") }
            if (state.filter == FriendFilter.ALL) {
                ProMessageState(
                    glyph = ProDuoGlyph.Friends,
                    title = stringResource(R.string.people_search_empty, query),
                    body = null,
                    primary = clear,
                )
            } else {
                ProMessageState(
                    glyph = ProDuoGlyph.Friends,
                    title = stringResource(R.string.friends_search_empty_here, query),
                    body = stringResource(R.string.friends_search_only_under, stringResource(state.filter.label())),
                    primary =
                        ProMessageAction(stringResource(R.string.friends_search_all)) { onFilter(FriendFilter.ALL) },
                    secondary = clear,
                )
            }
        }
        else -> {
            val (title, body) = state.filter.emptyText()
            ProMessageState(
                glyph = ProDuoGlyph.Friends,
                title = stringResource(title),
                body = stringResource(body),
                primary = ProMessageAction(stringResource(R.string.friends_show_all)) { onFilter(FriendFilter.ALL) },
            )
        }
    }
}

private fun FriendFilter.emptyText(): Pair<Int, Int> =
    when (this) {
        FriendFilter.ALL -> R.string.friends_none_title to R.string.friends_none_body
        FriendFilter.OWES_YOU -> R.string.friends_no_owes_you_title to R.string.friends_no_owes_you_body
        FriendFilter.YOU_OWE -> R.string.friends_no_you_owe_title to R.string.friends_no_you_owe_body
        FriendFilter.SETTLED -> R.string.people_settled_empty_title to R.string.people_settled_empty_body
    }

/** A friend just added may be far down the list, or under the toast that says so. */
@Composable
private fun ShowNewFriend(
    state: PeopleUiState,
    rowsStart: Int,
    listState: LazyListState,
) {
    val dimens = ProExpenseTheme.dimensions
    val toastSpace = with(LocalDensity.current) { (dimens.toastMinHeight + dimens.space44).roundToPx() }
    val rowIndex = state.rows.indexOfFirst { it.key == state.highlightKey }
    LaunchedEffect(state.highlightKey, rowIndex) {
        if (state.highlightKey == null || rowIndex < 0) return@LaunchedEffect
        val index = rowsStart + rowIndex
        val layout = snapshotFlow { listState.layoutInfo }.first { it.totalItemsCount > index }
        val item = layout.visibleItemsInfo.firstOrNull { it.index == index }
        val clearEnd = layout.viewportEndOffset - toastSpace
        val inView = item != null && item.offset >= 0 && item.offset + item.size <= clearEnd
        if (!inView) listState.scrollToItem(index, -layout.viewportSize.height / 2)
    }
}

@Composable
private fun FriendListRow(
    row: PersonRowUi,
    isFirst: Boolean,
    isLast: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val colors = ProExpenseTheme.colors
    Box(
        modifier =
            Modifier
                .padding(horizontal = dimens.screenPadding)
                .padding(top = if (isFirst) dimens.space16 else 0.dp)
                .clip(proListRowShape(isFirst, isLast))
                .background(colors.surface)
                .cardOutline(colors.line, dimens.cardRadius, isFirst, isLast),
    ) {
        PersonRow(row, onClick, showDivider = !isFirst, highlighted = highlighted)
    }
}

/** The outline of one card around all rows: each row draws its own part, and its clip hides the rest. */
internal fun Modifier.cardOutline(
    color: Color,
    radius: Dp,
    isFirst: Boolean,
    isLast: Boolean,
) = drawWithContent {
    drawContent()
    val line = 1.dp.toPx()
    val corner = radius.toPx()
    val top = if (isFirst) line / 2 else -corner * 2
    val bottom = if (isLast) size.height - line / 2 else size.height + corner * 2
    drawRoundRect(
        color = color,
        topLeft = Offset(line / 2, top),
        size = Size(size.width - line, bottom - top),
        cornerRadius = CornerRadius(corner),
        style = Stroke(line),
    )
}

/** Side by side while both amounts fit in full size, otherwise one below the other. */
@Composable
private fun PeopleTotals(
    owedToYou: String,
    youOwe: String,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val measurer = rememberTextMeasurer()
    val style = ProExpenseTheme.typography.summaryAmount
    ProCard(modifier) {
        BoxWithConstraints {
            val half = constraints.maxWidth / 2
            val fits = listOf(owedToYou, youOwe).all { measurer.measure(it, style, maxLines = 1).size.width <= half }
            if (fits) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TotalOf(R.string.people_owed_to_you, owedToYou, colors.success, Modifier.weight(1f))
                    TotalOf(R.string.people_you_owe, youOwe, colors.danger, Modifier.weight(1f), Alignment.End)
                }
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space16)) {
                    TotalOf(R.string.people_owed_to_you, owedToYou, colors.success)
                    TotalOf(R.string.people_you_owe, youOwe, colors.danger)
                }
            }
        }
    }
}

@Composable
private fun TotalOf(
    label: Int,
    amount: String,
    color: Color,
    modifier: Modifier = Modifier,
    align: Alignment.Horizontal = Alignment.Start,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = align,
        verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8),
    ) {
        Text(
            stringResource(label).uppercase(),
            style = ProExpenseTheme.typography.eyebrow,
            color = ProExpenseTheme.colors.onSurfaceMuted,
        )
        TotalAmount(amount, color)
    }
}

/** Shrinks instead of breaking the amount over two lines. */
@Composable
private fun TotalAmount(
    text: String,
    color: Color,
) {
    val typography = ProExpenseTheme.typography
    BasicText(
        text = text,
        style = typography.summaryAmount.copy(color = color),
        maxLines = 1,
        softWrap = false,
        autoSize =
            TextAutoSize.StepBased(
                minFontSize = typography.listAmount.fontSize,
                maxFontSize = typography.summaryAmount.fontSize,
            ),
    )
}

@Composable
internal fun PersonTone.color(): Color {
    val colors = ProExpenseTheme.colors
    return when (this) {
        PersonTone.OwesYou -> colors.success
        PersonTone.YouOwe -> colors.danger
        PersonTone.Neutral -> colors.onSurfaceMuted
    }
}

@Composable
internal fun PersonRow(
    row: PersonRowUi,
    onClick: () -> Unit,
    showDivider: Boolean,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val accent = row.tone.color()
    Column(modifier = modifier.fillMaxWidth()) {
        if (showDivider) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(if (highlighted) colors.primaryTint else Color.Transparent)
                    .proClickable(onClick = onClick, shape = RectangleShape, role = Role.Button)
                    .padding(horizontal = dimens.cardPadding, vertical = dimens.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            ProAvatar(
                initial =
                    row.initial.ifEmpty {
                        row.name
                            .trim()
                            .firstOrNull()
                            ?.uppercase()
                            .orEmpty()
                    },
                size = ProAvatarSize.Row,
                avatarIndex = row.avatarIndex,
                photoFriendId = row.friendId.takeIf { row.hasPhoto },
            )
            PersonRowText(
                name = { PersonRowName(row) },
                amount =
                    row.amountText.takeIf { it.isNotEmpty() }?.let {
                        { Text(it, style = typography.listAmount, color = accent) }
                    },
                subtitle =
                    row.subtitle.takeIf { it.isNotEmpty() }?.let {
                        {
                            Text(
                                text = it,
                                style = typography.caption,
                                color = if (row.subtitleWarn) colors.warning else colors.onSurfaceMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonRowName(row: PersonRowUi) {
    val dimens = ProExpenseTheme.dimensions
    // A badge that does not fit goes under the name, so the amount keeps its place at the end.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
        verticalArrangement = Arrangement.spacedBy(dimens.space2),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            row.name,
            style = ProExpenseTheme.typography.bodyMedium,
            color = ProExpenseTheme.colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        // Its whole width counts, so the amount moves down before the words are cut.
        row.lateBadge?.let { ProInfoPill(it, ProInfoPillTone.Warning, Modifier.width(IntrinsicSize.Max)) }
    }
}

/** The amount stands at the end, centred on the row; it moves under the name instead of squeezing it mid-word. */
@Composable
internal fun PersonRowText(
    name: @Composable () -> Unit,
    amount: (@Composable () -> Unit)?,
    subtitle: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    // A button reads best after all the words.
    amountGoesLast: Boolean = false,
) {
    val dimens = ProExpenseTheme.dimensions
    Layout(
        contents = listOf(name, amount ?: {}, subtitle ?: {}),
        modifier = modifier,
    ) { (names, amounts, subtitles), constraints ->
        val width = constraints.maxWidth
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val gap = dimens.space8.roundToPx()
        val lineGap = dimens.space2.roundToPx()
        val amountPlaceable = amounts.firstOrNull()?.measure(loose)
        val amountSpace = amountPlaceable?.let { it.width + gap } ?: 0
        val room = width - amountSpace
        val beside = names.first().minIntrinsicWidth(constraints.maxHeight) <= room
        // A subtitle too long for the room keeps the full width below; the amount then stands beside the name only.
        val centred = beside && subtitles.all { it.maxIntrinsicWidth(constraints.maxHeight) <= room }
        val namePlaceable = names.first().measure(loose.copy(maxWidth = if (beside) room else width))
        val subtitlePlaceable =
            subtitles.firstOrNull()?.measure(loose.copy(maxWidth = if (centred) room else width))
        val below = amountPlaceable.takeIf { !beside }
        val lines =
            if (amountGoesLast) {
                listOfNotNull(namePlaceable, subtitlePlaceable, below)
            } else {
                listOfNotNull(namePlaceable, below, subtitlePlaceable)
            }
        val textHeight = lines.sumOf { it.height } + lineGap * (lines.size - 1)
        val height = maxOf(textHeight, amountPlaceable?.height ?: 0)
        layout(width, height) {
            var y = (height - textHeight) / 2
            lines.forEach {
                it.placeRelative(0, y)
                y += it.height + lineGap
            }
            if (beside && amountPlaceable != null) {
                val band = if (centred) height else maxOf(namePlaceable.height, amountPlaceable.height)
                amountPlaceable.placeRelative(width - amountPlaceable.width, (band - amountPlaceable.height) / 2)
            }
        }
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleListPreview() = PeopleStatePreview(previewPeopleList)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleOwesYouPreview() = PeopleStatePreview(previewPeopleOwesYou)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleYouOwePreview() = PeopleStatePreview(previewPeopleYouOwe)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleSettledPreview() = PeopleStatePreview(previewPeopleSettled)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleFilterEmptyPreview() = PeopleStatePreview(previewPeopleFilterEmpty)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleAllSettledPreview() = PeopleStatePreview(previewPeopleAllSettled)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleSearchPreview() = PeopleStatePreview(previewPeopleSearch)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleSearchEmptyPreview() = PeopleStatePreview(previewPeopleSearchEmpty)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleSearchEmptyInAllPreview() = PeopleStatePreview(previewPeopleSearchEmptyInAll)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleAddedPreview() = PeopleStatePreview(previewPeopleAdded)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleNonePreview() = PeopleStatePreview(previewPeopleEmpty)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleLongestPreview() = PeopleStatePreview(previewPeopleLongest)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleLateLoanPreview() = PeopleStatePreview(previewPeopleLateLoan)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeoplePendingPreview() = PeopleStatePreview(previewPeopleList.copy(pendingPair = "dewi" to "dewi a."))

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleLoadingPreview() = PeopleStatePreview(PeopleUiState(isLoading = true))

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleFromSplitsPreview() = PeopleStatePreview(previewPeopleFromSplits)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleOnlyFromSplitsPreview() = PeopleStatePreview(previewPeopleOnlyFromSplits)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleFromSplitsYouOwePreview() = PeopleStatePreview(previewPeopleFromSplitsYouOwe)

@Composable
private fun PeopleStatePreview(state: PeopleUiState) {
    ProExpenseTheme { PeopleScreen(state, PeopleActions()) }
}
