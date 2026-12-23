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
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/**
 * One expense on its own screen, in Journal or opened from a plan (REQ-PLN-5 R13): the same detail
 * for any record, including those Journal does not list. Back returns to wherever it was opened from.
 */
@Composable
internal fun RecordDetailFlow(
    state: JournalDetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    repeatControl: JournalRepeatControl? = null,
    partOfSlot: (@Composable () -> Unit)? = null,
    onLinkedTagClick: () -> Unit = {},
    backContentDescription: String? = null,
) {
    val colors = ProExpenseTheme.colors
    val scope = rememberCoroutineScope()
    var showActions by rememberSaveable { mutableStateOf(false) }
    var showRepeats by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val repeat by remember(state.id, repeatControl) {
        if (state.isExpense && repeatControl != null) repeatControl.observe(state.id) else flowOf(null)
    }.collectAsState(initial = null)

    Box(modifier = modifier.fillMaxSize()) {
        JournalDetailScreen(
            state = state,
            onBack = onBack,
            onActions = { showActions = true },
            onLinkedTagClick = onLinkedTagClick,
            onEdit = onEdit,
            onDelete = { confirmDelete = true },
            partOfSlot = partOfSlot,
            backContentDescription = backContentDescription,
        )
        ProBottomSheetHost(
            visible = showRepeats && repeat != null,
            title = stringResource(R.string.journal_repeats_label),
            onClose = { showRepeats = false },
        ) {
            val current = repeat
            if (current != null && repeatControl != null) {
                JournalRepeatsSheetContent(
                    repeat = current,
                    onSelect = { frequency -> scope.launch { repeatControl.set(state.id, frequency) } },
                    onStop = {
                        showRepeats = false
                        scope.launch { repeatControl.set(state.id, null) }
                    },
                )
            }
        }
        ProBottomSheetHost(visible = showActions, title = null, onClose = { showActions = false }) {
            JournalActionsSheetContent(
                onEdit = {
                    showActions = false
                    onEdit()
                },
                onDelete = {
                    showActions = false
                    confirmDelete = true
                },
                onCancel = { showActions = false },
                repeat = repeat,
                onRepeats = {
                    showActions = false
                    showRepeats = true
                },
            )
        }
        ProAlertDialog(
            visible = confirmDelete,
            icon = ProIconGlyph.Close,
            iconTint = colors.danger,
            iconBackground = colors.dangerTint,
            title = stringResource(R.string.journal_delete_title),
            body =
                AnnotatedString(
                    stringResource(
                        if (repeat?.frequency != null) {
                            R.string.journal_delete_body_repeat
                        } else {
                            R.string.journal_delete_body
                        },
                    ),
                ),
            confirmLabel = stringResource(R.string.journal_delete_action),
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
            dismissLabel = stringResource(R.string.journal_action_cancel),
            onDismiss = { confirmDelete = false },
            confirmVariant = ProButtonVariant.Danger,
        )
    }
}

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
            listOf(dimens.planTile, dimens.space32, dimens.space18).forEach { height ->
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
            state = JournalDetailUiState("1", "food", "FOOD", "$850", "Jun 4", "Catering", isExpense = true),
            onBack = {},
            onEdit = {},
            onDelete = {},
        )
    }
}
