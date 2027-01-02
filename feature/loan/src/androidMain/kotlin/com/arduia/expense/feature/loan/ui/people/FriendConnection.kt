package com.arduia.expense.feature.loan.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.loan.R
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProGlyphTone
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProQuestionSheet
import com.arduia.expense.ui.design.ProQuestionSheetHost
import com.arduia.expense.ui.design.ProRowAction
import com.arduia.expense.ui.design.ProRowSection
import com.arduia.expense.ui.design.ProRowTile
import com.arduia.expense.ui.design.ProScrollPage
import com.arduia.expense.ui.design.ProSheetButton
import com.arduia.expense.ui.design.ProSheetButtons
import com.arduia.expense.ui.design.ProStatusRow
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

enum class ConnectionState {
    NONE,

    /** The friend does not have the user's profile yet. */
    WAITING,
    CONNECTED,

    /** Connected through a file, so it is not certain who it is. */
    FROM_FILE,

    /** The friend knows the user from before the sign-in. */
    NEEDS_PROFILE,
    ENDED,
}

/** How the user and a friend are connected (REQ-PRD-5 R26–R29, R36, R37). */
@Immutable
data class FriendConnectionUi(
    val state: ConnectionState = ConnectionState.NONE,
    val name: String = "",
    val initial: String = "",
    val avatarIndex: Int? = null,
    /** Set where the friend has a photo. */
    val photoFriendId: String? = null,
    /** The day, such as "Jan 5". */
    val since: String = "",
    val isByCode: Boolean = true,
    val isSignedIn: Boolean = false,
    val splits: Int = 0,
    val lastSplit: String? = null,
    val loans: Int = 0,
    val openLoans: Int = 0,
    /** "2 splits and 1 loan", or that there is nothing yet. */
    val together: String = "",
) {
    val isConnected: Boolean get() = state != ConnectionState.NONE && state != ConnectionState.ENDED
}

class FriendConnectionActions(
    val onConnect: () -> Unit = {},
    val onShowCode: () -> Unit = {},
    val onDetails: () -> Unit = {},
    val onScan: () -> Unit = {},
    val onSend: () -> Unit = {},
    val onConnectAgain: () -> Unit = {},
)

/** The first card of a friend's page. It shows no way to end the connection. */
@Composable
internal fun FriendConnectionCard(
    ui: FriendConnectionUi,
    actions: FriendConnectionActions,
) {
    val name = ui.name
    val row = Modifier.testTag("friend-connection").semantics { liveRegion = LiveRegionMode.Polite }
    ProRowSection(null) {
        when (ui.state) {
            ConnectionState.NONE ->
                ProStatusRow(
                    title = stringResource(R.string.friend_connect, name),
                    line = stringResource(R.string.friend_connect_line, name),
                    modifier = row,
                    tile = ProRowTile(ProIconGlyph.Qr),
                    onClick = actions.onConnect,
                )
            ConnectionState.WAITING ->
                ProStatusRow(
                    title = stringResource(R.string.friend_waiting, name),
                    line = stringResource(R.string.friend_waiting_line, name),
                    modifier = row,
                    tile = ProRowTile(ProIconGlyph.More),
                    action = ProRowAction(stringResource(R.string.friend_show_code), actions.onShowCode),
                )
            ConnectionState.CONNECTED ->
                ProStatusRow(
                    title = stringResource(R.string.friend_connected),
                    line = stringResource(R.string.friend_connected_line, name),
                    modifier = row,
                    tile = ProRowTile(ProIconGlyph.Check, ProGlyphTone.Good),
                    onClick = actions.onDetails,
                )
            ConnectionState.FROM_FILE ->
                ProStatusRow(
                    title = stringResource(R.string.friend_from_file),
                    line = stringResource(R.string.friend_from_file_line, name),
                    modifier = row,
                    tile = ProRowTile(ProIconGlyph.Check, ProGlyphTone.Good),
                    action = ProRowAction(stringResource(R.string.friend_scan), actions.onScan),
                )
            ConnectionState.NEEDS_PROFILE ->
                ProStatusRow(
                    title = stringResource(R.string.friend_needs, name),
                    line = stringResource(R.string.friend_needs_line, name),
                    modifier = row,
                    tile = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Attention),
                    action = ProRowAction(stringResource(R.string.friend_send), actions.onSend),
                )
            ConnectionState.ENDED ->
                ProStatusRow(
                    title = stringResource(R.string.friend_ended),
                    line = stringResource(R.string.friend_ended_line),
                    modifier = row,
                    tile = ProRowTile(ProIconGlyph.Link),
                    action = ProRowAction(stringResource(R.string.friend_connect_again), actions.onConnectAgain),
                )
        }
    }
}

/** Since when, and what was shared; it only tells. */
@Composable
fun ConnectionDetailsSheet(
    visible: Boolean,
    ui: FriendConnectionUi,
    onClose: () -> Unit,
) = ProQuestionSheetHost(visible = visible, onClose = onClose) {
    val since = if (ui.isByCode) R.string.friend_since_code else R.string.friend_since_file
    ProQuestionSheet(stringResource(R.string.friend_connected_with, ui.name), stringResource(since, ui.since)) {
        ProRowSection(null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(ProExpenseTheme.dimensions.space14),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
            ) {
                ProAvatar(ui.initial, size = ProAvatarSize.Row, avatarIndex = ui.avatarIndex, photoFriendId = ui.photoFriendId)
                Column {
                    Text(
                        text = ui.name,
                        style = ProExpenseTheme.typography.bodySemiBold,
                        color = ProExpenseTheme.colors.onSurface,
                    )
                    Text(
                        text = stringResource(if (ui.isSignedIn) R.string.friend_type_google else R.string.friend_type_anonymous),
                        style = ProExpenseTheme.typography.caption,
                        color = ProExpenseTheme.colors.onSurfaceMuted,
                    )
                }
            }
            ProItemDivider()
            ProStatusRow(
                title = stringResource(R.string.friend_together),
                line = ui.together,
                tile = ProRowTile(ProIconGlyph.Heart),
            )
        }
        ProSheetButton(stringResource(R.string.friend_details_done), onClose, Modifier.testTag("connection-details-done"))
    }
}

/** In Edit info, in place of Delete: a connected friend cannot be deleted (REQ-PRD-5 R36). */
@Composable
internal fun ConnectionInEdit(
    ui: FriendConnectionUi,
    onOpen: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)) {
        ProRowSection(stringResource(R.string.friend_section_connection)) {
            ProStatusRow(
                title = stringResource(R.string.friend_connected_with, ui.name),
                line = stringResource(R.string.friend_since, ui.since),
                modifier = Modifier.testTag("friend-connection-open"),
                tile = ProRowTile(ProIconGlyph.Check, ProGlyphTone.Good),
                onClick = onOpen,
            )
        }
        Text(
            text = stringResource(R.string.friend_info_stays, ui.name),
            style = ProExpenseTheme.typography.caption,
            color = ProExpenseTheme.colors.onSurfaceMuted,
            modifier = Modifier.testTag("friend-info-stays"),
        )
    }
}

class ConnectionActions(
    val onBack: () -> Unit = {},
    val onAskToEnd: () -> Unit = {},
    val onEnd: () -> Unit = {},
    val onStay: () -> Unit = {},
)

/** What the connection is good for, and, at its very end, the way out of it (REQ-PRD-5 R29). */
@Composable
fun ConnectionScreen(
    ui: FriendConnectionUi,
    actions: ConnectionActions,
    modifier: Modifier = Modifier,
    isAskingToEnd: Boolean = false,
) {
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val colors = ProExpenseTheme.colors
    Box(modifier.fillMaxSize()) {
        ProScrollPage(stringResource(R.string.friend_connection_title), actions.onBack, eyebrow = ui.name) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(dimens.space8),
            ) {
                ProAvatar(ui.initial, size = ProAvatarSize.Hero, avatarIndex = ui.avatarIndex, photoFriendId = ui.photoFriendId)
                Text(
                    text = stringResource(R.string.friend_you_and, ui.name),
                    style = typography.sheetTitle,
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.friend_connected_since, ui.since),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
            ProRowSection(stringResource(R.string.friend_section_together)) {
                ProStatusRow(
                    title = stringResource(R.string.friend_splits),
                    line = ui.lastSplit?.let { stringResource(R.string.friend_last_split, it) },
                    trailing = { Count(ui.splits) },
                )
                ProItemDivider()
                ProStatusRow(
                    title = stringResource(R.string.friend_loans),
                    line = if (ui.openLoans > 0) stringResource(R.string.friend_open_loans, ui.openLoans) else null,
                    trailing = { Count(ui.loans) },
                )
            }
            ProRowSection(stringResource(R.string.friend_section_while)) {
                val good = ProRowTile(ProIconGlyph.Check, ProGlyphTone.Good)
                ProStatusRow(
                    title = stringResource(R.string.friend_recognise),
                    line = stringResource(R.string.friend_recognise_line),
                    tile = good,
                )
                ProItemDivider()
                ProStatusRow(
                    title = stringResource(R.string.friend_known, ui.name),
                    line = stringResource(R.string.friend_known_line, ui.name),
                    tile = good,
                )
            }
            ProTextAction(
                text = stringResource(R.string.friend_end),
                onClick = actions.onAskToEnd,
                modifier = Modifier.testTag("connection-end"),
                style = typography.body,
                color = colors.onSurfaceMuted,
            )
        }
        ProQuestionSheetHost(visible = isAskingToEnd, onClose = actions.onStay) {
            ProQuestionSheet(
                stringResource(R.string.friend_end_title, ui.name),
                stringResource(R.string.friend_end_line, ui.name),
            ) {
                ProSheetButtons {
                    ProSheetButton(stringResource(R.string.friend_stay), actions.onStay, Modifier.testTag("connection-stay"))
                    ProSheetButton(
                        text = stringResource(R.string.friend_end),
                        onClick = actions.onEnd,
                        modifier = Modifier.testTag("connection-end-yes"),
                        variant = ProButtonVariant.SecondaryAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun Count(count: Int) {
    Text(
        text = count.toString(),
        style = ProExpenseTheme.typography.bodySemiBold,
        color = ProExpenseTheme.colors.onSurface,
    )
}

@Preview(name = "Connection card — every state", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ConnectionCardsPreview() {
    ProExpenseTheme {
        Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)) {
            ConnectionState.entries.forEach {
                FriendConnectionCard(previewConnection.copy(state = it), FriendConnectionActions())
            }
        }
    }
}

@Preview(name = "Connection", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ConnectionScreenPreview() {
    ProExpenseTheme { ConnectionScreen(previewConnection, ConnectionActions()) }
}

@Preview(name = "End the connection?", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ConnectionEndPreview() {
    ProExpenseTheme { ConnectionScreen(previewConnection, ConnectionActions(), isAskingToEnd = true) }
}

@Preview(name = "Connection details", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ConnectionDetailsPreview() {
    ProExpenseTheme { Box(Modifier.fillMaxSize()) { ConnectionDetailsSheet(true, previewConnection, {}) } }
}
