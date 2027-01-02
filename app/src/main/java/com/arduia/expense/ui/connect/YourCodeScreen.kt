package com.arduia.expense.ui.connect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.ui.account.AccountTitle
import com.arduia.expense.ui.design.ProAvatar
import com.arduia.expense.ui.design.ProAvatarSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProGlyphTone
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProQrCard
import com.arduia.expense.ui.design.ProRowAction
import com.arduia.expense.ui.design.ProRowSection
import com.arduia.expense.ui.design.ProRowTile
import com.arduia.expense.ui.design.ProScrollPage
import com.arduia.expense.ui.design.ProSheetButton
import com.arduia.expense.ui.design.ProSheetButtons
import com.arduia.expense.ui.design.ProStatusRow
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.more.ProfileAvatar
import com.arduia.expense.ui.more.ProfilePictureUi
import com.arduia.expense.ui.preview.previewCodeText
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Immutable
data class CodeUi(
    val name: String = "",
    val picture: ProfilePictureUi = ProfilePictureUi(),
    /** What the code says; null until it was made. */
    val code: String? = null,
    val canScan: Boolean = true,
)

class CodeActions(
    val onBack: () -> Unit = {},
    val onScan: () -> Unit = {},
    val onSend: () -> Unit = {},
    val onOpenFile: () -> Unit = {},
)

/** The user's own code, to be scanned by a friend, and the ways to get a friend's (REQ-PRD-5 R21, R22). */
@Composable
fun YourCodeScreen(
    state: CodeUi,
    actions: CodeActions,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    ProScrollPage(stringResource(R.string.code_title), actions.onBack, modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            if (state.name.isEmpty() && state.picture.isEmpty) {
                ProAvatar(initial = "?", size = ProAvatarSize.Hero)
            } else {
                ProfileAvatar(name = state.name, picture = state.picture)
            }
            AccountTitle(state.name)
        }
        OwnCode(state.code)
        if (state.canScan) {
            CenteredLine(stringResource(R.string.code_hint))
            ProSheetButtons {
                ProSheetButton(stringResource(R.string.code_scan), actions.onScan, Modifier.testTag("code-scan"))
                ProSheetButton(
                    text = stringResource(R.string.code_send),
                    onClick = actions.onSend,
                    modifier = Modifier.testTag("code-send"),
                    variant = ProButtonVariant.SecondaryAccent,
                )
                ProTextAction(
                    text = stringResource(R.string.code_open_file),
                    onClick = actions.onOpenFile,
                    modifier = Modifier.align(Alignment.CenterHorizontally).testTag("code-open-file"),
                    style = ProExpenseTheme.typography.bodySemiBold,
                    color = ProExpenseTheme.colors.primaryText,
                )
            }
        } else {
            ProRowSection(null) {
                ProStatusRow(
                    title = stringResource(R.string.code_no_scanner),
                    line = stringResource(R.string.code_no_scanner_line),
                    tile = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Attention),
                )
            }
            ProSheetButtons {
                ProSheetButton(stringResource(R.string.code_send), actions.onSend, Modifier.testTag("code-send"))
                ProSheetButton(
                    text = stringResource(R.string.code_open_file),
                    onClick = actions.onOpenFile,
                    modifier = Modifier.testTag("code-open-file"),
                    variant = ProButtonVariant.SecondaryAccent,
                )
            }
        }
    }
}

@Composable
private fun OwnCode(code: String?) {
    val squares = remember(code) { code?.let(::qrSquares) }
    ProQrCard(squares, stringResource(R.string.code_description), Modifier.testTag("qr"))
}

@Composable
private fun CenteredLine(text: String) =
    Text(
        text = text,
        style = ProExpenseTheme.typography.caption,
        color = ProExpenseTheme.colors.onSurfaceMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )

@Immutable
data class AlmostUi(
    val friendName: String,
    val code: String? = null,
    /** The friend has the user's profile too. */
    val isDone: Boolean = false,
)

class AlmostActions(
    val onBack: () -> Unit = {},
    val onScanned: () -> Unit = {},
    val onDone: () -> Unit = {},
    val onSend: () -> Unit = {},
)

/** The user has the friend's profile; now the friend needs the user's (REQ-PRD-5 R26). */
@Composable
fun AlmostConnectedScreen(
    state: AlmostUi,
    actions: AlmostActions,
    modifier: Modifier = Modifier,
) {
    val name = state.friendName
    ProScrollPage(stringResource(R.string.almost_title), actions.onBack, modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space4),
        ) {
            Text(
                text = stringResource(R.string.almost_heading, name),
                style = ProExpenseTheme.typography.sectionHead,
                color = ProExpenseTheme.colors.onSurface,
                textAlign = TextAlign.Center,
            )
            CenteredLine(stringResource(R.string.almost_line, name))
        }
        OwnCode(state.code)
        ProRowSection(stringResource(R.string.almost_status)) {
            val good = ProRowTile(ProIconGlyph.Check, ProGlyphTone.Good)
            ProStatusRow(
                title = stringResource(R.string.almost_yours, name),
                line = stringResource(R.string.almost_done_line),
                tile = good,
            )
            ProItemDivider()
            val title = stringResource(R.string.almost_theirs, name)
            if (state.isDone) {
                ProStatusRow(title, stringResource(R.string.almost_done_line), tile = good)
            } else {
                ProStatusRow(
                    title = title,
                    line = stringResource(R.string.almost_waiting, name),
                    tile = ProRowTile(ProIconGlyph.More),
                    action =
                        ProRowAction(
                            stringResource(R.string.almost_scanned),
                            actions.onScanned,
                            Modifier.testTag("almost-scanned"),
                        ),
                )
            }
        }
        ProSheetButtons {
            ProSheetButton(stringResource(R.string.almost_finish), actions.onDone, Modifier.testTag("almost-done"))
            ProSheetButton(
                text = stringResource(R.string.almost_send, name),
                onClick = actions.onSend,
                modifier = Modifier.testTag("almost-send"),
                variant = ProButtonVariant.SecondaryAccent,
            )
        }
    }
}

@Composable
private fun CodePreview(
    state: CodeUi,
    darkTheme: Boolean = false,
) = ProExpenseTheme(darkTheme = darkTheme) { YourCodeScreen(state, CodeActions()) }

private val previewCode = CodeUi("Ken", ProfilePictureUi(avatarIndex = 3), previewCodeText)

@Preview(name = "Your code", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun YourCodePreview() = CodePreview(previewCode)

@Preview(name = "Your code — dark", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun YourCodeDarkPreview() = CodePreview(previewCode, darkTheme = true)

@Preview(name = "Your code — cannot scan", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun YourCodeNoScannerPreview() = CodePreview(previewCode.copy(canScan = false))

@Preview(name = "Your code — no name yet", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun YourCodeNoNamePreview() = CodePreview(CodeUi())

@Preview(name = "Almost connected", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AlmostConnectedPreview() = ProExpenseTheme { AlmostConnectedScreen(AlmostUi("Ken", previewCodeText), AlmostActions()) }

@Preview(name = "Almost connected — done", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun AlmostConnectedDonePreview() =
    ProExpenseTheme { AlmostConnectedScreen(AlmostUi("Ken", previewCodeText, isDone = true), AlmostActions()) }
