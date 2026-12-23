package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.history.R
import com.arduia.expense.feature.history.ui.preview.JournalDetailUiState
import com.arduia.expense.feature.history.ui.preview.previewJournalDetail
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/** What the page asks of its host. A save or a delete reports back whether it worked. */
internal class RecordDetailActions(
    val onBack: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onLogAgain: () -> Unit = {},
    val onSaveNote: (note: String, onResult: (Boolean) -> Unit) -> Unit = { _, onResult -> onResult(true) },
    val onDelete: (onResult: (Boolean) -> Unit) -> Unit = { onResult -> onResult(true) },
    val onLinkedTag: () -> Unit = {},
)

/**
 * One expense on its own screen, in Journal or opened from a plan (REQ-PLN-5 R13): the same detail
 * for any record, including those Journal does not list. Back returns to wherever it was opened from.
 */
@Composable
internal fun RecordDetailFlow(
    state: JournalDetailUiState,
    actions: RecordDetailActions,
    modifier: Modifier = Modifier,
    // False when the note belongs to a plan item (REQ-HIS-3 R8).
    noteEditable: Boolean = true,
    repeatControl: JournalRepeatControl? = null,
    partOfSlot: (@Composable () -> Unit)? = null,
    backContentDescription: String? = null,
) {
    var showActions by rememberSaveable { mutableStateOf(false) }
    var showRepeats by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var showNote by rememberSaveable { mutableStateOf(false) }
    var toast by remember { mutableStateOf<ProToastData?>(null) }
    val deleteFailedMessage = deleteFailedMessage(state)
    // Shown from the moment a note is saved until the entry itself is read again.
    val savedNote = remember(state.note) { mutableStateOf<String?>(null) }
    val shown = savedNote.value?.let { state.copy(note = it) } ?: state
    val repeat by remember(state.id, repeatControl) {
        if (state.isExpense && repeatControl != null) repeatControl.observe(state.id) else flowOf(null)
    }.collectAsState(initial = null)

    Box(modifier = modifier.fillMaxSize()) {
        JournalDetailScreen(
            state = shown,
            actions =
                JournalDetailActions(
                    onBack = actions.onBack,
                    onMenu = { showActions = true },
                    onEdit = actions.onEdit,
                    onEditNote = if (noteEditable) ({ showNote = true }) else null,
                    onLinkedTag = actions.onLinkedTag,
                    onMessageShown = { toast = null },
                ),
            repeatLabel = repeat?.takeIf { it.frequency != null }?.let { repeatSummary(it) },
            toast = toast,
            partOfSlot = partOfSlot,
            backContentDescription = backContentDescription,
        )
        RecordRepeatsSheet(
            recordId = state.id,
            repeat = repeat,
            repeatControl = repeatControl,
            visible = showRepeats,
            onClose = { showRepeats = false },
        )
        RecordNoteSheet(
            visible = showNote,
            note = shown.note,
            onSave = actions.onSaveNote,
            onSaved = { savedNote.value = it },
            onClose = { showNote = false },
        )
        ProBottomSheetHost(visible = showActions, title = null, onClose = { showActions = false }) {
            JournalActionsSheetContent(
                onLogAgain = {
                    showActions = false
                    actions.onLogAgain()
                },
                onDelete = {
                    showActions = false
                    confirmDelete = true
                },
                onCancel = { showActions = false },
                isIncome = state.isIncome,
                repeat = repeat,
                onRepeats = {
                    showActions = false
                    showRepeats = true
                },
            )
        }
        RecordDeleteDialog(
            state = shown,
            visible = confirmDelete,
            consequences =
                listOfNotNull(
                    R.string.journal_delete_repeat_stops.takeIf { repeat?.frequency != null },
                    R.string.journal_delete_plan_stays.takeIf { partOfSlot != null },
                ),
            onDelete = actions.onDelete,
            onResult = { deleted ->
                confirmDelete = false
                if (deleted) {
                    actions.onBack()
                } else {
                    toast = ProToastData(ProToastKind.Problem, deleteFailedMessage)
                }
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun deleteFailedMessage(state: JournalDetailUiState) =
    stringResource(
        if (state.isIncome) R.string.journal_delete_income_failed else R.string.journal_delete_expense_failed,
    )

@Composable
private fun RecordRepeatsSheet(
    recordId: String,
    repeat: JournalRepeatUi?,
    repeatControl: JournalRepeatControl?,
    visible: Boolean,
    onClose: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    ProBottomSheetHost(
        visible = visible && repeat != null,
        title = stringResource(R.string.journal_repeats_label),
        onClose = onClose,
    ) {
        if (repeat != null && repeatControl != null) {
            JournalRepeatsSheetContent(
                repeat = repeat,
                onSelect = { frequency -> scope.launch { repeatControl.set(recordId, frequency) } },
                onStop = {
                    onClose()
                    scope.launch { repeatControl.set(recordId, null) }
                },
            )
        }
    }
}

/** Keeps the typed text until it is saved or the sheet is closed; it closes only after a save that worked. */
@Composable
private fun RecordNoteSheet(
    visible: Boolean,
    note: String,
    onSave: (String, (Boolean) -> Unit) -> Unit,
    onSaved: (String) -> Unit,
    onClose: () -> Unit,
) {
    // Fixed when the sheet opens, so nothing on it changes while it slides away after a save.
    var original by rememberSaveable { mutableStateOf("") }
    var draft by rememberSaveable { mutableStateOf("") }
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by rememberSaveable { mutableStateOf(false) }
    if (visible != isOpen) {
        isOpen = visible
        if (visible) {
            original = note
            draft = note
            saveFailed = false
        }
    }
    ProBottomSheetHost(
        visible = visible,
        title = stringResource(if (original.isBlank()) R.string.journal_add_note else R.string.journal_edit_note),
        onClose = { if (!saving) onClose() },
    ) {
        RecordNoteSheetContent(
            state =
                RecordNoteUi(
                    note = draft,
                    canSave = visible && !saving && draft.trim() != original,
                    saveFailed = saveFailed,
                ),
            onNoteChange = { if (!saving) draft = it },
            onSave = {
                val text = draft.trim()
                saving = true
                saveFailed = false
                onSave(text) { saved ->
                    saving = false
                    saveFailed = !saved
                    if (saved) {
                        onSaved(text)
                        onClose()
                    }
                }
            },
        )
    }
}

@Composable
private fun RecordDeleteDialog(
    state: JournalDetailUiState,
    visible: Boolean,
    consequences: List<Int>,
    onDelete: ((Boolean) -> Unit) -> Unit,
    onResult: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var deleting by remember { mutableStateOf(false) }
    val name =
        state.note
            .ifBlank { state.categoryLabel }
            .lineSequence()
            .first()
    val shortName = if (name.length > DIALOG_NAME_MAX) name.take(DIALOG_NAME_MAX).trimEnd() + "…" else name
    val sentences =
        (listOf(R.string.journal_delete_body) + consequences).map { stringResource(it) }.joinToString(" ")
    ProAlertDialog(
        visible = visible,
        icon = ProIconGlyph.Trash,
        iconTint = ProExpenseTheme.colors.danger,
        iconBackground = ProExpenseTheme.colors.dangerTint,
        title =
            stringResource(if (state.isIncome) R.string.journal_delete_income_title else R.string.journal_delete_title),
        body = AnnotatedString("$shortName · ${state.amountLabel}\n$sentences"),
        confirmLabel = stringResource(R.string.journal_delete_action),
        onConfirm = {
            deleting = true
            onDelete { deleted ->
                deleting = false
                onResult(deleted)
            }
        },
        dismissLabel = stringResource(R.string.journal_action_cancel),
        onDismiss = { if (!deleting) onDismiss() },
        confirmVariant = ProButtonVariant.Danger,
        dismissOnBack = true,
        busy = deleting,
    )
}

/** Enough to recognise the entry; the consequence below it stays in view. */
private const val DIALOG_NAME_MAX = 60

/** The expense page before its record has arrived: the same header, and a quiet placeholder. */
@Composable
fun RecordDetailLoading(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val description = stringResource(R.string.journal_record_loading_cd)
    Column(
        modifier = modifier.fillMaxSize().background(colors.paper).statusBarsPadding(),
    ) {
        ProFlatHeader(title = "", onBack = onBack)
        Column(
            modifier =
                Modifier
                    .padding(horizontal = dimens.screenPadding, vertical = dimens.space12)
                    .semantics { contentDescription = description },
            verticalArrangement = Arrangement.spacedBy(dimens.space14),
        ) {
            listOf(
                dimens.space44 + dimens.space8,
                dimens.space44 + dimens.space14,
                dimens.avatarSlot * 2 + dimens.space32,
            ).forEach { height ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(height)
                        .clip(ProExpenseTheme.shapes.buttonSm)
                        .background(colors.line),
                )
            }
        }
    }
}

@Preview(
    name = "Expense — loading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun RecordDetailLoadingPreview() {
    ProExpenseTheme { RecordDetailLoading(onBack = {}) }
}

@Preview(
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun RecordDetailFlowPreview() {
    ProExpenseTheme {
        RecordDetailFlow(
            state = previewJournalDetail,
            actions = RecordDetailActions(),
        )
    }
}
