package com.arduia.expense.feature.loan.ui.people

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.loan.R
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProCheckMark
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** One bill of "Which bills are this Mira's?"; words and amounts are ready to show. */
@Immutable
data class BillTickUi(
    val title: String,
    val caption: String,
    /** Empty when there is nothing between this person and the user for it. */
    val amountText: String,
    val tone: PersonTone,
    val isTicked: Boolean,
    /** False for the bill it was opened from. */
    val canUntick: Boolean = true,
)

@Immutable
data class WhichBillsUi(
    val name: String = "",
    val rows: List<BillTickUi> = emptyList(),
    /** The friend is stored already, so the button only says that the choice is made. */
    val isStored: Boolean = false,
    val isSaving: Boolean = false,
)

/** REQ-SHC-3 R8, R11: the name is on other bills too; every one is ticked until the user says otherwise. */
@Composable
fun WhichBillsSheet(
    visible: Boolean,
    ui: WhichBillsUi,
    onToggle: (index: Int) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    ProBottomSheetHost(
        visible = visible,
        title = stringResource(R.string.friends_bills_title, ui.name),
        onClose = onClose,
        allowTall = true,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space16)) {
            // The question scrolls with the bills, so Save stays in reach in a short window.
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(dimens.space16),
            ) {
                SheetBody(pluralStringResource(R.plurals.friends_bills_body, ui.rows.size, ui.name, ui.rows.size))
                ProCard(padding = 0.dp) {
                    Column {
                        ui.rows.forEachIndexed { index, row ->
                            if (index > 0) {
                                Box(Modifier.fillMaxWidth().height(1.dp).background(ProExpenseTheme.colors.lineSoft))
                            }
                            BillTickRow(row, enabled = row.canUntick && !ui.isSaving, onToggle = { onToggle(index) })
                        }
                    }
                }
            }
            ProButton(
                text = stringResource(if (ui.isStored) R.string.friends_bills_done else R.string.friends_save),
                onClick = onSave,
                loading = ui.isSaving,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                modifier = Modifier.testTag("friend-bills-save"),
            )
        }
    }
}

@Composable
private fun BillTickRow(
    row: BillTickUi,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(
                    value = row.isTicked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = { onToggle() },
                ).padding(horizontal = dimens.cardPadding, vertical = dimens.space12),
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProCheckMark(if (row.isTicked) ToggleableState.On else ToggleableState.Off)
        PersonRowText(
            name = {
                Text(
                    text = row.title,
                    style = typography.bodyMedium,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            amount =
                row.amountText
                    .takeIf {
                        it.isNotEmpty()
                    }?.let { { Text(it, style = typography.listAmount, color = row.tone.color(), maxLines = 1) } },
            subtitle = { Text(row.caption, style = typography.caption, color = colors.onSurfaceMuted) },
            modifier = Modifier.weight(1f),
        )
    }
}

/** REQ-SHC-3 R9: a friend has this name already. */
@Composable
fun SameFriendSheet(
    visible: Boolean,
    name: String,
    isSaving: Boolean,
    onSame: () -> Unit,
    onSomeoneElse: () -> Unit,
    onClose: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    ProBottomSheetHost(
        visible = visible,
        title = stringResource(R.string.friends_same_title, name),
        onClose = onClose,
        allowTall = true,
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            SheetBody(
                text = stringResource(R.string.friends_same_body, name),
                modifier = Modifier.padding(bottom = dimens.space12),
            )
            ProButton(
                text = stringResource(R.string.friends_same_yes, name),
                onClick = onSame,
                loading = isSaving,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                modifier = Modifier.testTag("friend-same-yes"),
            )
            ProButton(
                text = stringResource(R.string.friends_same_no),
                onClick = onSomeoneElse,
                enabled = !isSaving,
                variant = ProButtonVariant.Secondary,
                size = ProButtonSize.Lg,
                fillMaxWidth = true,
                modifier = Modifier.testTag("friend-same-no"),
            )
        }
    }
}

@Composable
private fun SheetBody(
    text: String,
    modifier: Modifier = Modifier,
) = Text(
    text = text,
    style = ProExpenseTheme.typography.body,
    color = ProExpenseTheme.colors.onSurfaceMuted,
    modifier = modifier,
)

val previewWhichBills =
    WhichBillsUi(
        name = "Mira",
        rows =
            listOf(
                BillTickUi("Dinner at Nobu", "This bill · Dec 30", "$30", PersonTone.OwesYou, true, canUntick = false),
                BillTickUi("Ramen night", "Dec 12", "$18", PersonTone.OwesYou, true),
                BillTickUi("Airport taxi", "Nov 28", "$9", PersonTone.OwesYou, false),
            ),
    )

val previewWhichBillsMany =
    WhichBillsUi(
        name = "Wolfeschlegelsteinhausen",
        rows =
            List(20) {
                BillTickUi(
                    "Dinner with everybody from the office and their families",
                    "Dec ${30 - it}",
                    "$999,999,999.99",
                    if (it % 3 == 0) PersonTone.YouOwe else PersonTone.OwesYou,
                    true,
                )
            },
    )

@Composable
private fun SheetPreview(content: @Composable () -> Unit) =
    ProExpenseTheme { Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content() } }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun WhichBillsPreview() = SheetPreview { WhichBillsSheet(true, previewWhichBills, {}, {}, {}) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun WhichBillsManyPreview() = SheetPreview { WhichBillsSheet(true, previewWhichBillsMany, {}, {}, {}) }

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SameFriendPreview() = SheetPreview { SameFriendSheet(true, "Mira", false, {}, {}, {}) }
