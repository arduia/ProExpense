package com.arduia.expense.feature.loan.ui.people

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.loan.R
import com.arduia.expense.ui.design.ProAlertBanner
import com.arduia.expense.ui.design.ProAlertTone
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProHeaderIconButton
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInfoPill
import com.arduia.expense.ui.design.ProInfoPillTone
import com.arduia.expense.ui.design.SearchField
import com.arduia.expense.ui.design.SegmentedToggle
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
fun PeopleScreen(
    state: PeopleUiState,
    onTabChange: (open: Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onPersonClick: (PersonRowUi) -> Unit,
    onSplitBill: () -> Unit,
    onRecordLoan: () -> Unit,
    onReviewPair: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onAddFriend: () -> Unit = {},
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProFlatHeader(
            title = stringResource(R.string.people_title),
            eyebrow = stringResource(R.string.people_eyebrow),
            onBack = onBack,
            trailing = {
                ProHeaderIconButton(
                    glyph = ProIconGlyph.Plus,
                    contentDescription = stringResource(R.string.friends_add_cd),
                    onClick = onAddFriend,
                    modifier = Modifier.testTag("friends-add"),
                )
            },
            content = {
                SegmentedToggle(
                    options =
                        listOf(
                            stringResource(R.string.people_tab_open),
                            stringResource(R.string.people_tab_settled),
                        ),
                    selectedIndex = if (state.openTab) 0 else 1,
                    onSelected = { onTabChange(it == 0) },
                    usePrimarySelection = true,
                    modifier = Modifier.padding(top = dimens.space16),
                )
            },
        )
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = dimens.screenPadding)
                    .padding(top = dimens.space16, bottom = dimens.space24),
            verticalArrangement = Arrangement.spacedBy(dimens.space16),
        ) {
            // Nothing below the toggle until the data has settled, so empty never shows for data still loading.
            if (!state.isLoading) {
                PeopleBody(state, onQueryChange, onPersonClick, onSplitBill, onRecordLoan, onReviewPair)
            }
        }
    }
}

@Composable
private fun PeopleBody(
    state: PeopleUiState,
    onQueryChange: (String) -> Unit,
    onPersonClick: (PersonRowUi) -> Unit,
    onSplitBill: () -> Unit,
    onRecordLoan: () -> Unit,
    onReviewPair: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    state.pendingPair?.let { (a, b) ->
        ProAlertBanner(
            message = stringResource(R.string.people_pending_banner, a, b),
            tone = ProAlertTone.Info,
            actionLabel = stringResource(R.string.people_pending_action),
            onAction = onReviewPair,
        )
    }
    if (state.totalInTab == 0) {
        PeopleEmpty(state.openTab, onSplitBill, onRecordLoan)
        return
    }
    if (state.openTab) PeopleTotals(state.owedToYouLabel, state.youOweLabel)
    if (state.showSearch) {
        SearchField(
            value = state.query,
            onValueChange = onQueryChange,
            placeholder = stringResource(R.string.people_search_hint),
            active = state.query.isNotEmpty(),
        )
        if (state.query.isNotBlank() && state.rows.isNotEmpty()) {
            Text(
                text = stringResource(R.string.people_search_count, state.rows.size, state.totalInTab),
                style = ProExpenseTheme.typography.caption,
                color = ProExpenseTheme.colors.onSurfaceMuted,
            )
        }
    }
    if (state.rows.isEmpty()) {
        PeopleSearchEmpty(state.query) { onQueryChange("") }
    } else {
        ProCard(padding = 0.dp) {
            Column {
                state.rows.forEachIndexed { index, row ->
                    PersonRow(
                        row,
                        onClick = { onPersonClick(row) },
                        showDivider = index > 0,
                        highlighted = row.key == state.highlightKey,
                    )
                }
            }
        }
    }
}

@Composable
private fun PeopleTotals(
    owedToYou: String,
    youOwe: String,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    ProCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                Text(
                    stringResource(R.string.people_owed_to_you).uppercase(),
                    style = typography.eyebrow,
                    color = colors.onSurfaceMuted,
                )
                TotalAmount(owedToYou, colors.success)
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(dimens.space8),
            ) {
                Text(
                    stringResource(R.string.people_you_owe).uppercase(),
                    style = typography.eyebrow,
                    color = colors.onSurfaceMuted,
                )
                TotalAmount(youOwe, colors.danger)
            }
        }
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

@OptIn(ExperimentalLayoutApi::class)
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
    val accent = if (row.owedToYou) colors.success else colors.danger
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
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space2)) {
                // The amount drops under a long name (large font) instead of squeezing it mid-word.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(dimens.space8),
                    verticalArrangement = Arrangement.spacedBy(dimens.space2),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    // A badge that does not fit goes under the name, so the amount keeps its place at the end.
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
                        verticalArrangement = Arrangement.spacedBy(dimens.space2),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            row.name,
                            style = typography.bodyMedium,
                            color = colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        row.lateBadge?.let {
                            // Its whole width counts, so the amount moves down before the words are cut.
                            ProInfoPill(it, ProInfoPillTone.Warning, Modifier.width(IntrinsicSize.Max))
                        }
                    }
                    if (row.amountText.isNotEmpty()) Text(row.amountText, style = typography.listAmount, color = accent)
                }
                if (row.subtitle.isNotEmpty()) {
                    Text(
                        text = row.subtitle,
                        style = typography.caption,
                        color = if (row.subtitleWarn) colors.warning else colors.onSurfaceMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun PeopleEmpty(
    openTab: Boolean,
    onSplitBill: () -> Unit,
    onRecordLoan: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = dimens.space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space16),
    ) {
        Box(
            modifier = Modifier.size(dimens.emptyIconDiscSize).clip(CircleShape).background(colors.primaryTint),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                glyph = ProIconGlyph.People,
                contentDescription = null,
                tint = colors.primary,
                size = dimens.emptyIconDiscGlyph,
            )
        }
        Text(
            text = stringResource(if (openTab) R.string.people_empty_title else R.string.people_settled_empty_title),
            style = typography.sheetTitle,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(if (openTab) R.string.people_empty_body else R.string.people_settled_empty_body),
            style = typography.body,
            color = colors.onSurfaceMuted,
            textAlign = TextAlign.Center,
        )
        if (openTab) {
            ProButton(
                text = stringResource(R.string.people_split_a_bill),
                onClick = onSplitBill,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
            )
            ProButton(
                text = stringResource(R.string.people_record_a_loan),
                onClick = onRecordLoan,
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
            )
        }
    }
}

@Composable
private fun PeopleSearchEmpty(
    query: String,
    onClear: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = dimens.space24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space16),
    ) {
        Text(
            text = stringResource(R.string.people_search_empty, query.trim()),
            style = ProExpenseTheme.typography.sheetTitle,
            color = ProExpenseTheme.colors.onSurface,
            textAlign = TextAlign.Center,
        )
        ProButton(
            text = stringResource(R.string.people_search_clear),
            onClick = onClear,
            variant = ProButtonVariant.Secondary,
        )
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleListPreview() = PeopleStatePreview(previewPeopleList)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleLateLoanPreview() = PeopleStatePreview(previewPeopleLateLoan)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleEmptyPreview() = PeopleStatePreview(previewPeopleEmpty)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleSearchEmptyPreview() = PeopleStatePreview(previewPeopleSearchEmpty)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeoplePendingPreview() = PeopleStatePreview(previewPeopleList.copy(pendingPair = "dewi" to "dewi a."))

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun PeopleLoadingPreview() = PeopleStatePreview(PeopleUiState(isLoading = true))

@Composable
private fun PeopleStatePreview(state: PeopleUiState) {
    ProExpenseTheme {
        PeopleScreen(state, {}, {}, {}, {}, {}, {}, {})
    }
}
