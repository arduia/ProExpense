package com.arduia.expense.ui.connect

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.domain.FriendRules
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCaptionedField
import com.arduia.expense.ui.design.ProGlyphTone
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProQuestionSheet
import com.arduia.expense.ui.design.ProQuestionSheetHost
import com.arduia.expense.ui.design.ProRowAction
import com.arduia.expense.ui.design.ProRowSection
import com.arduia.expense.ui.design.ProRowTile
import com.arduia.expense.ui.design.ProSheetButton
import com.arduia.expense.ui.design.ProSheetButtons
import com.arduia.expense.ui.design.ProStatusRow
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

@Immutable
data class SendUi(
    /** Null while the file is being made. */
    val fileName: String? = null,
    val hasFailed: Boolean = false,
)

class SendActions(
    val onChooseApp: () -> Unit = {},
    val onTryAgain: () -> Unit = {},
    val onClose: () -> Unit = {},
)

/** The user's profile as a file. Whether it arrived is not known, so it is never called sent (REQ-PRD-5 R22). */
@Composable
internal fun SendSheet(
    state: SendUi?,
    actions: SendActions,
) {
    val shown = rememberLast(state)
    ProQuestionSheetHost(visible = state != null, onClose = actions.onClose) {
        if (shown != null) {
            ProQuestionSheet(stringResource(R.string.send_title), stringResource(R.string.send_line)) {
                ProRowSection(null) { FileRow(shown, actions.onTryAgain) }
                ProSheetButtons {
                    ProSheetButton(
                        text = stringResource(R.string.send_choose),
                        onClick = actions.onChooseApp,
                        modifier = Modifier.testTag("send-choose"),
                        enabled = shown.fileName != null,
                    )
                    ProSheetButton(
                        text = stringResource(R.string.send_cancel),
                        onClick = actions.onClose,
                        variant = ProButtonVariant.SecondaryAccent,
                    )
                }
            }
        }
    }
}

@Composable
private fun FileRow(
    state: SendUi,
    onTryAgain: () -> Unit,
) = when {
    state.hasFailed ->
        ProStatusRow(
            title = stringResource(R.string.send_failed),
            line = stringResource(R.string.send_failed_line),
            tile = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Attention),
            action = ProRowAction(stringResource(R.string.signout_try_again), onTryAgain),
        )
    state.fileName == null ->
        ProStatusRow(
            title = stringResource(R.string.send_making),
            line = stringResource(R.string.connect_opening_line),
            tile = ProRowTile(ProIconGlyph.More),
        )
    else ->
        ProStatusRow(
            title = state.fileName,
            line = stringResource(R.string.send_ready),
            tile = ProRowTile(ProIconGlyph.File),
        )
}

@Immutable
data class NameUi(
    val name: String = "",
    val isSaving: Boolean = false,
    val hasFailed: Boolean = false,
) {
    val canSave: Boolean get() = name.isNotBlank() && !isSaving
}

/** Without a name a friend would see nobody, so it is asked for first (REQ-PRD-5 R35). */
@Composable
internal fun AddNameSheet(
    visible: Boolean,
    state: NameUi,
    onName: (String) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
) = ProQuestionSheetHost(visible = visible, onClose = onClose) {
    val focus = rememberAutoFocusRequester()
    ProQuestionSheet(stringResource(R.string.code_name_title), stringResource(R.string.code_name_line)) {
        ProCaptionedField(
            label = null,
            value = state.name,
            onValueChange = { if (it.length <= FriendRules.NAME_MAX) onName(it) },
            caption = stringResource(R.string.visible_name_count, state.name.length, FriendRules.NAME_MAX),
            modifier = Modifier.testTag("code-name"),
            error = if (state.hasFailed) stringResource(R.string.visible_name_failed) else null,
            focus = focus,
            onDone = { if (state.canSave) onSave() },
            placeholder = stringResource(R.string.code_name_hint),
            description = stringResource(R.string.code_name_hint),
            isCaptionAtEnd = true,
        )
        ProSheetButtons {
            ProSheetButton(
                text = stringResource(R.string.code_name_save),
                onClick = onSave,
                modifier = Modifier.testTag("code-name-save"),
                enabled = state.canSave,
            )
            ProSheetButton(
                text = stringResource(R.string.connect_not_now),
                onClick = onClose,
                variant = ProButtonVariant.SecondaryAccent,
            )
        }
    }
}

@Composable
private fun SendPreview(state: SendUi) = ProExpenseTheme { Box(Modifier.fillMaxSize()) { SendSheet(state, SendActions()) } }

@Preview(name = "Send — ready", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SendReadyPreview() = SendPreview(SendUi("Ken.proexpense"))

@Preview(name = "Send — being made", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SendMakingPreview() = SendPreview(SendUi())

@Preview(name = "Send — could not be made", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SendFailedPreview() = SendPreview(SendUi(hasFailed = true))

@Preview(name = "Add your name", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun AddNamePreview() = ProExpenseTheme { Box(Modifier.fillMaxSize()) { AddNameSheet(true, NameUi(), {}, {}, {}) } }
