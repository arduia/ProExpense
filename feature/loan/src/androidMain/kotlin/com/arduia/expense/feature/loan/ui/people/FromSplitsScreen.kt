package com.arduia.expense.feature.loan.ui.people

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.loan.R
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProDuoGlyph
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMessageState
import com.arduia.expense.ui.design.ProPersonFriendIcon
import com.arduia.expense.ui.design.ProSectionHeader
import com.arduia.expense.ui.design.ProTonalPill
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proListRowShape
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

const val FROM_SPLITS_PAGE_TAG = "from-splits-page"

@Immutable
data class FromSplitsActions(
    val onBack: () -> Unit = {},
    val onOpenBill: (splitId: String) -> Unit = {},
    val onPaid: (FromSplitRowUi) -> Unit = {},
    val onAdd: (FromSplitRowUi) -> Unit = {},
)

/** Every open share of people who are not friends, by bill (REQ-SHC-3 R14). [bills] is null while they load. */
@Composable
fun FromSplitsScreen(
    bills: List<FromSplitBillUi>?,
    actions: FromSplitsActions,
    modifier: Modifier = Modifier,
    canAdd: Boolean = true,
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
            title = stringResource(R.string.from_splits_title),
            eyebrow = stringResource(R.string.people_title),
            onBack = actions.onBack,
        )
        when {
            bills == null -> Unit
            bills.isEmpty() ->
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    ProMessageState(
                        glyph = ProDuoGlyph.Friends,
                        title = stringResource(R.string.from_splits_empty_title),
                        body = stringResource(R.string.from_splits_empty_body),
                    )
                }
            else ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag(FROM_SPLITS_PAGE_TAG),
                    // Room for the toast with Undo, so the last row can always be scrolled clear of it.
                    contentPadding = PaddingValues(bottom = dimens.toastMinHeight + dimens.space44),
                ) {
                    bills.forEach { bill ->
                        item(key = "bill|${bill.splitId}", contentType = "label") { GroupLabel(bill.label) }
                        itemsIndexed(
                            bill.rows,
                            key = { _, row -> row.shareId },
                            contentType = { _, _ -> "row" },
                        ) { index, row ->
                            CardRow(isFirst = index == 0, isLast = index == bill.rows.lastIndex) {
                                ShareRow(row, actions, canAdd)
                            }
                        }
                    }
                }
        }
    }
}

/** The group under the friends: who is open from splits, then the way to all of them (R13). */
internal fun LazyListScope.fromSplitsGroup(
    state: PeopleUiState,
    actions: PeopleActions,
) {
    if (state.fromSplits.isEmpty()) return
    item(key = "from-splits", contentType = "label") { GroupLabel(stringResource(R.string.from_splits_title)) }
    itemsIndexed(
        items = state.fromSplits,
        key = { _, row -> "split|${row.shareId}" },
        contentType = { _, _ -> "split-row" },
    ) { index, row ->
        CardRow(isFirst = index == 0, isLast = false) { GroupRow(row, actions, state.canAdd) }
    }
    item(key = "from-splits-all", contentType = "see-all") {
        CardRow(isFirst = false, isLast = true) { SeeAllRow(actions.onSeeAllFromSplits) }
    }
}

@Composable
private fun GroupLabel(text: String) {
    val dimens = ProExpenseTheme.dimensions
    ProSectionHeader(
        label = text.uppercase(),
        modifier =
            Modifier
                .padding(horizontal = dimens.screenPadding)
                .padding(top = dimens.space24, bottom = dimens.space10)
                .semantics { heading() },
    )
}

@Composable
private fun CardRow(
    isFirst: Boolean,
    isLast: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            Modifier
                .padding(horizontal = dimens.screenPadding)
                .fillMaxWidth()
                .clip(proListRowShape(isFirst, isLast))
                .background(colors.surface)
                .cardOutline(colors.line, dimens.cardRadius, isFirst, isLast),
    ) {
        if (!isFirst) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
        content()
    }
}

@Composable
private fun GroupRow(
    row: FromSplitRowUi,
    actions: PeopleActions,
    canAdd: Boolean,
) {
    PersonOfBillRow(
        row = row,
        caption = row.billTitle,
        onClick = { actions.onOpenBill(row.splitId) },
        amount = {
            Text(
                text = row.amountText,
                style = ProExpenseTheme.typography.listAmount,
                color = row.tone.color(),
                maxLines = 1,
            )
        },
        end = { ProPersonFriendIcon(row.name, row.isFriend, { actions.onAddFromSplit(row) }, enabled = canAdd) },
    )
}

@Composable
private fun ShareRow(
    row: FromSplitRowUi,
    actions: FromSplitsActions,
    canAdd: Boolean,
) {
    val isMine = row.tone == PersonTone.YouOwe
    val said = if (isMine) R.string.from_splits_paid_cd else R.string.from_splits_paid_back_cd
    PersonOfBillRow(
        row = row,
        caption = row.owesText,
        onClick = { actions.onOpenBill(row.splitId) },
        amount = {
            ProTonalPill(
                text = stringResource(if (isMine) R.string.from_splits_paid else R.string.from_splits_paid_back),
                onClick = { actions.onPaid(row) },
                description = stringResource(said, row.name, row.amountText),
            )
        },
        end = { ProPersonFriendIcon(row.name, row.isFriend, { actions.onAdd(row) }, enabled = canAdd) },
        amountGoesLast = true,
    )
}

@Composable
private fun PersonOfBillRow(
    row: FromSplitRowUi,
    caption: String,
    onClick: () -> Unit,
    amount: @Composable () -> Unit,
    end: @Composable () -> Unit,
    amountGoesLast: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .proClickable(onClick = onClick, shape = RectangleShape, role = Role.Button)
                .padding(start = dimens.cardPadding, end = dimens.space24)
                .padding(vertical = dimens.space12),
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProAvatar(initial = row.initial, size = ProAvatarSize.Row, muted = !row.isFriend)
        PersonRowText(
            name = {
                Text(
                    text = row.name,
                    style = typography.bodyMedium,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            amount = amount,
            subtitle = {
                Text(
                    text = caption,
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            modifier = Modifier.weight(1f),
            amountGoesLast = amountGoesLast,
        )
        Box(Modifier.padding(start = dimens.space10)) { end() }
    }
}

@Composable
private fun SeeAllRow(onClick: () -> Unit) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .proClickable(onClick = onClick, shape = RectangleShape, role = Role.Button)
                .testTag("from-splits-see-all")
                .heightIn(min = dimens.touchTargetMin)
                .padding(horizontal = dimens.cardPadding, vertical = dimens.space14),
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.from_splits_see_all),
            style = ProExpenseTheme.typography.bodyMedium,
            color = colors.onPrimaryTint,
            modifier = Modifier.weight(1f),
        )
        ProIcon(
            glyph = ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            size = dimens.iconInline,
        )
    }
}

@Composable
private fun FromSplitsPreviewHost(bills: List<FromSplitBillUi>?) {
    ProExpenseTheme { FromSplitsScreen(bills, FromSplitsActions()) }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun FromSplitsListPreview() = FromSplitsPreviewHost(previewFromSplitBills)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun FromSplitsSettledPreview() = FromSplitsPreviewHost(emptyList())

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun FromSplitsLongestPreview() = FromSplitsPreviewHost(previewFromSplitBillsLongest)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun FromSplitsLoadingPreview() = FromSplitsPreviewHost(null)
