package com.arduia.expense.feature.sharedcost.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.sharedcost.R
import com.arduia.expense.feature.sharedcost.SharedCostSplitLogic
import com.arduia.expense.feature.sharedcost.SharedSplitMode
import com.arduia.expense.feature.sharedcost.ui.components.SharedCostEditTotalButton
import com.arduia.expense.feature.sharedcost.ui.components.SharedCostNoteField
import com.arduia.expense.feature.sharedcost.ui.components.SharedCostPeopleCard
import com.arduia.expense.feature.sharedcost.ui.components.SharedCostSharesCard
import com.arduia.expense.feature.sharedcost.ui.components.SharesHeaderUi
import com.arduia.expense.feature.sharedcost.ui.preview.SharedCostUiState
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitCustom
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitCustomOff
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitFriends
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitLongest
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitMixed
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitMixedSaved
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitState
import com.arduia.expense.feature.sharedcost.ui.preview.previewSplitUnnamed
import com.arduia.expense.ui.design.AmountDisplay
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.FriendOption
import com.arduia.expense.ui.design.FriendRowAction
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProFriendAvatarRow
import com.arduia.expense.ui.design.ProHeaderMenuButton
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.SegmentedToggle
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** What the user can do on the details step. The view-only page uses only [onBack], [onMore] and [onAddToFriends]. */
data class SplitDetailsActions(
    val onBack: () -> Unit = {},
    val onMore: () -> Unit = {},
    val onEditTotal: () -> Unit = {},
    val onNoteChange: (String) -> Unit = {},
    val onPeopleCountChange: (Int) -> Unit = {},
    val onModeSelected: (SharedSplitMode) -> Unit = {},
    val onChooseFriends: () -> Unit = {},
    val onAddFriend: (FriendOption) -> Unit = {},
    val onEditPerson: (Int) -> Unit = {},
    val onAddToFriends: (Int) -> Unit = {},
    val onPayerChange: (Int) -> Unit = {},
    val onSettledToggle: (Int) -> Unit = {},
    val onPickEvent: () -> Unit = {},
    val onRecordAsTransactionChange: (Boolean) -> Unit = {},
    val onSave: () -> Unit = {},
)

/**
 * Step 2 of a split, and the page a saved split opens on ([readOnly]). [friendOffers] are the friends who
 * can still be added with one tap; when there are none the shares card shows a link to the friends sheet.
 */
@Composable
fun SharedCostsDetailsScreen(
    state: SharedCostUiState,
    actions: SplitDetailsActions,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    friendOffers: List<FriendOption> = emptyList(),
    eventName: String? = null,
    backLabel: String = stringResource(R.string.shared_back_history),
    homeCurrencySymbol: String = "$",
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    // Fraction dropped when zero: a stored total always arrives as "120.00".
    val totalDisplay = AmountInput.formatMoney(SharedCostSplitLogic.totalCents(state.rawTotal))

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
    ) {
        ProFlatHeader(
            title = stringResource(R.string.shared_costs_title),
            eyebrow = stringResource(R.string.shared_expenses_eyebrow),
            onBack = actions.onBack,
            systemBack = false,
            backContentDescription = backLabel,
            trailing =
                if (readOnly) {
                    {
                        ProHeaderMenuButton(
                            onClick = actions.onMore,
                            contentDescription = stringResource(R.string.shared_more_action),
                        )
                    }
                } else {
                    null
                },
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = dimens.screenPadding)
                    .padding(bottom = dimens.space24),
            verticalArrangement = Arrangement.spacedBy(dimens.space14),
        ) {
            if (readOnly) SavedTitle(state.note)
            DetailsTotal(totalDisplay, homeCurrencySymbol, if (readOnly) null else actions.onEditTotal)
            if (!readOnly) SplitControls(state, actions)
            SharesCard(state, actions, readOnly, friendOffers, homeCurrencySymbol)
            if (!readOnly) {
                SharedCostExtras(
                    state = state,
                    actions = actions,
                    eventName = eventName,
                    modifier = Modifier.padding(top = dimens.space6),
                )
            }
        }
        if (!readOnly) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
            ProButton(
                text = stringResource(R.string.shared_save_split_amount, "$homeCurrencySymbol$totalDisplay"),
                onClick = actions.onSave,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                modifier =
                    Modifier
                        .proToastFloor()
                        .padding(horizontal = dimens.screenPadding, vertical = dimens.space16),
            )
        }
    }
}

@Composable
private fun SavedTitle(note: String) {
    val title = note.trim()
    if (title.isEmpty()) return
    Text(
        text = title,
        style = ProExpenseTheme.typography.messageTitle,
        color = ProExpenseTheme.colors.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = ProExpenseTheme.dimensions.space12),
    )
}

@Composable
private fun DetailsTotal(
    totalDisplay: String,
    currencySymbol: String,
    onEditTotal: (() -> Unit)?,
) {
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = if (onEditTotal == null) 0.dp else dimens.space14),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        AmountDisplay(
            amountText = totalDisplay,
            currencySymbol = currencySymbol,
            isZero = false,
            eyebrowText = stringResource(R.string.shared_total_bill),
            amountStyle = ProExpenseTheme.typography.summaryAmount,
            onAmountClick = onEditTotal,
            modifier = Modifier.weight(1f),
        )
        if (onEditTotal != null) SharedCostEditTotalButton(onClick = onEditTotal)
    }
}

@Composable
private fun SplitControls(
    state: SharedCostUiState,
    actions: SplitDetailsActions,
) {
    SharedCostNoteField(
        value = state.note,
        onValueChange = actions.onNoteChange,
        placeholder = stringResource(R.string.shared_note_placeholder),
    )
    SharedCostPeopleCard(
        count = state.peopleCount,
        onDecrement = { actions.onPeopleCountChange(state.peopleCount - 1) },
        onIncrement = { actions.onPeopleCountChange(state.peopleCount + 1) },
    )
    SegmentedToggle(
        options = listOf(stringResource(R.string.shared_split_even), stringResource(R.string.shared_split_custom)),
        selectedIndex = if (state.mode == SharedSplitMode.Equal) 0 else 1,
        onSelected = { actions.onModeSelected(if (it == 0) SharedSplitMode.Equal else SharedSplitMode.Custom) },
        usePrimarySelection = true,
    )
}

@Composable
private fun SharesCard(
    state: SharedCostUiState,
    actions: SplitDetailsActions,
    readOnly: Boolean,
    friendOffers: List<FriendOption>,
    currencySymbol: String,
) {
    val dimens = ProExpenseTheme.dimensions
    val showFriends = !readOnly && friendOffers.isNotEmpty()
    val chooseFriends = stringResource(R.string.shared_choose_friends)
    val allFriends = stringResource(R.string.shared_friends_all)
    SharedCostSharesCard(
        header = sharesHeader(state, readOnly, showFriends, currencySymbol),
        people = state.participants,
        onPersonClick = if (readOnly) null else actions.onEditPerson,
        onAddToFriends = actions.onAddToFriends.takeIf { state.canAddFriend },
        onChooseFriends = if (readOnly || showFriends) null else actions.onChooseFriends,
        friendRow =
            if (showFriends) {
                {
                    ProFriendAvatarRow(
                        friends = friendOffers,
                        onPick = actions.onAddFriend,
                        action = FriendRowAction(ProIconGlyph.Search, allFriends, chooseFriends, actions.onChooseFriends),
                        edgeInset = dimens.cardPadding,
                    )
                }
            } else {
                null
            },
    )
}

@Composable
private fun sharesHeader(
    state: SharedCostUiState,
    readOnly: Boolean,
    showFriends: Boolean,
    currencySymbol: String,
): SharesHeaderUi {
    val even = state.mode == SharedSplitMode.Equal
    val hint =
        when {
            readOnly && even -> stringResource(R.string.shared_people_even, state.peopleCount)
            readOnly -> stringResource(R.string.shared_people_custom, state.peopleCount)
            showFriends -> stringResource(R.string.shared_friends_tap_hint)
            else -> null
        }
    if (even) {
        return SharesHeaderUi(
            eyebrow = stringResource(R.string.shared_per_person),
            amount = state.participants.lastOrNull()?.shareLabel ?: SharedCostSplitLogic.formatCents(0, currencySymbol),
            hint = hint,
        )
    }
    val sumCents = SharedCostSplitLogic.customShareSumCents(state.shareRaws)
    val matches = sumCents == SharedCostSplitLogic.totalCents(state.rawTotal)
    return SharesHeaderUi(
        eyebrow = stringResource(R.string.shared_custom_shares_label),
        amount = SharedCostSplitLogic.formatCents(sumCents, currencySymbol),
        hint = hint,
        caption =
            if (matches) {
                stringResource(R.string.shared_custom_matches_total)
            } else {
                stringResource(
                    R.string.shared_custom_vs_total,
                    SharedCostSplitLogic.formatRawTotal(state.rawTotal, currencySymbol),
                )
            },
        captionIsGood = matches,
    )
}

@Composable
private fun DetailsPreview(
    state: SharedCostUiState,
    readOnly: Boolean = false,
    dark: Boolean = false,
    offers: List<FriendOption> =
        previewSplitFriends.filter { friend -> state.participants.none { it.name == friend.name } },
) {
    ProExpenseTheme(darkTheme = dark) {
        SharedCostsDetailsScreen(
            state = state,
            actions = SplitDetailsActions(),
            readOnly = readOnly,
            friendOffers = offers,
        )
    }
}

@Preview(
    name = "Split details — nobody named",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsDetailsNewPreview() = DetailsPreview(previewSplitUnnamed)

@Preview(
    name = "Split details — even",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsDetailsEvenPreview() = DetailsPreview(previewSplitState())

@Preview(
    name = "Split details — even (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsDetailsEvenDarkPreview() = DetailsPreview(previewSplitState(), dark = true)

@Preview(
    name = "Split details — custom, matches",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsDetailsCustomPreview() = DetailsPreview(previewSplitCustom)

@Preview(
    name = "Split details — custom, does not match",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsDetailsCustomOffPreview() = DetailsPreview(previewSplitCustomOff)

@Preview(
    name = "Split details — no friends to offer",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsDetailsNoFriendsPreview() = DetailsPreview(previewSplitUnnamed, offers = emptyList())

@Preview(
    name = "Split details — 20 people",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsDetailsMaxPreview() {
    DetailsPreview(previewSplitState(names = SharedCostSplitLogic.defaultNames(SharedCostSplitLogic.MAX_PEOPLE)))
}

@Preview(
    name = "Saved split — even",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsDetailsSavedPreview() = DetailsPreview(previewSplitMixedSaved, readOnly = true)

@Preview(
    name = "Split details — a friend, somebody else, nobody yet",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsDetailsMixedPreview() = DetailsPreview(previewSplitMixed)

@Preview(
    name = "Split details — long name and amounts",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsDetailsLongestPreview() = DetailsPreview(previewSplitLongest)

@Preview(
    name = "Saved split — custom",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun SharedCostsDetailsSavedCustomPreview() = DetailsPreview(previewSplitCustom, readOnly = true)
