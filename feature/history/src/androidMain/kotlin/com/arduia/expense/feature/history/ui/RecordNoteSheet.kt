package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.history.R
import com.arduia.expense.ui.design.NOTE_INPUT_MAX_LENGTH
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.acceptsNoteChange
import com.arduia.expense.ui.design.proOptionRowPadding
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.design.verticalFadingEdge
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The note of an entry in the making; [canSave] is false while nothing changed or a save is running. */
data class RecordNoteUi(
    val note: String,
    val canSave: Boolean = true,
    val saveFailed: Boolean = false,
)

/** Changes only the note, from the entry's own page (REQ-HIS-3 R6, R7, R12). */
@Composable
fun RecordNoteSheetContent(
    state: RecordNoteUi,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    val focusRequester = rememberAutoFocusRequester()
    val scroll = rememberScrollState()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space12)) {
        // The text scrolls; the message and the button stay above the keyboard.
        Box(Modifier.weight(1f, fill = false).verticalFadingEdge(scroll).verticalScroll(scroll)) {
            JournalNoteField(
                note = state.note,
                onNoteChange = onNoteChange,
                fieldModifier = Modifier.focusRequester(focusRequester),
            )
        }
        if (state.saveFailed) {
            Text(
                text = stringResource(R.string.journal_note_save_failed),
                style = ProExpenseTheme.typography.caption,
                color = ProExpenseTheme.colors.danger,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        ProButton(
            text = stringResource(R.string.journal_save_note),
            onClick = onSave,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            enabled = state.canSave,
        )
    }
}

/** The note box with its counter, shared by the entry's page and the list's Quick note. */
@Composable
internal fun JournalNoteField(
    note: String,
    onNoteChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val atLimit = note.length >= NOTE_INPUT_MAX_LENGTH
    // Starts at the end of the text, where a note is usually continued.
    var field by remember { mutableStateOf(TextFieldValue(note, TextRange(note.length))) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        BasicTextField(
            value = if (field.text == note) field else TextFieldValue(note, TextRange(note.length)),
            onValueChange = { next ->
                if (next.text == note || acceptsNoteChange(note, next.text)) {
                    field = next
                    if (next.text != note) onNoteChange(next.text)
                }
            },
            modifier = fieldModifier.fillMaxWidth(),
            textStyle = typography.body.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            decorationBox = { inner ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = dimens.space44 + dimens.space44)
                            .background(colors.surface, ProExpenseTheme.shapes.searchField)
                            .border(
                                BorderStroke(1.dp, if (atLimit) colors.danger else colors.primary),
                                ProExpenseTheme.shapes.searchField,
                            ).proOptionRowPadding(),
                ) {
                    if (note.isEmpty()) {
                        Text(
                            text = stringResource(R.string.journal_quick_note_placeholder),
                            style = typography.body,
                            color = colors.muted,
                        )
                    }
                    inner()
                }
            },
        )
        Text(
            text = "${note.length}/$NOTE_INPUT_MAX_LENGTH",
            style = typography.caption,
            color = if (atLimit) colors.danger else colors.onSurfaceMuted,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PreviewSheet(
    title: Int,
    state: RecordNoteUi,
    darkTheme: Boolean = false,
) {
    ProExpenseTheme(darkTheme = darkTheme) {
        ProBottomSheetHost(visible = true, title = stringResource(title), onClose = {}) {
            RecordNoteSheetContent(state = state, onNoteChange = {}, onSave = {})
        }
    }
}

@Preview(
    name = "Note sheet — edit",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun RecordNoteSheetEditPreview() {
    PreviewSheet(R.string.journal_edit_note, RecordNoteUi("Lunch with M. and Ana"))
}

@Preview(
    name = "Note sheet — add (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun RecordNoteSheetAddPreview() {
    PreviewSheet(R.string.journal_add_note, RecordNoteUi("", canSave = false), darkTheme = true)
}

@Preview(
    name = "Note sheet — not saved",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun RecordNoteSheetFailedPreview() {
    PreviewSheet(R.string.journal_edit_note, RecordNoteUi("Lunch with M. and Ana", saveFailed = true))
}

@Preview(
    name = "Note sheet — at the limit",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun RecordNoteSheetLimitPreview() {
    PreviewSheet(R.string.journal_edit_note, RecordNoteUi("a".repeat(NOTE_INPUT_MAX_LENGTH)))
}
