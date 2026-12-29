package com.arduia.expense.feature.importexport.ui

import androidx.annotation.PluralsRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.BackupComparison
import com.arduia.expense.data.BackupContents
import com.arduia.expense.feature.importexport.BackupSource
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.RestoreState
import com.arduia.expense.feature.importexport.RestoreStep
import com.arduia.expense.feature.importexport.ui.components.AddedAmounts
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.InfoRow
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.PageLabel
import com.arduia.expense.feature.importexport.ui.components.ProblemReason
import com.arduia.expense.feature.importexport.ui.preview.previewReview
import com.arduia.expense.ui.design.PasswordField
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMark
import com.arduia.expense.ui.design.ProMarkTile
import com.arduia.expense.ui.design.ProMessageState
import com.arduia.expense.ui.design.ProNoteBox
import com.arduia.expense.ui.design.ProSwitchItem
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

class RestoreActions(
    val onBack: () -> Unit = {},
    val onPassword: (String) -> Unit = {},
    val onUnlock: () -> Unit = {},
    val onWithSettings: (Boolean) -> Unit = {},
    val onRestore: () -> Unit = {},
    val onStop: () -> Unit = {},
    /** Back to where a backup is chosen. */
    val onChooseAnother: () -> Unit = {},
    /** Restored, and everything is done here. */
    val onDone: () -> Unit = {},
)

/** One backup, from opening it until it is restored (REQ-IE-2 R13 to R18). */
@Composable
fun RestoreReviewScreen(
    state: RestoreState,
    actions: RestoreActions,
    modifier: Modifier = Modifier,
) {
    val isRestoring = state.step == RestoreStep.RESTORING
    DataPage(
        modifier = modifier,
        header = {
            ProFlatHeader(
                title = stringResource(R.string.restore_title),
                eyebrow = stringResource(R.string.backup_title),
                onBack = actions.onBack,
                backEnabled = !isRestoring,
                hasBack = !isRestoring,
            )
        },
        footer =
            when (state.step) {
                RestoreStep.REVIEW -> {
                    { ReviewButton(state, actions) }
                }
                RestoreStep.RESTORING -> {
                    {
                        PageButton(
                            text = stringResource(R.string.restore_stop),
                            onClick = actions.onStop,
                            variant = ProButtonVariant.Secondary,
                            size = ProButtonSize.Md,
                        )
                    }
                }
                else -> null
            },
    ) {
        SourceCard(state)
        when (state.step) {
            RestoreStep.PASSWORD -> Password(state, actions)
            RestoreStep.READING ->
                ProMessageState(
                    glyph = ProIconGlyph.Note,
                    title = stringResource(R.string.restore_reading),
                    body = stringResource(R.string.restore_reading_line),
                )
            RestoreStep.UNREADABLE -> Unreadable(actions.onChooseAnother)
            RestoreStep.REVIEW -> state.comparison?.let { Review(it, state, actions) }
            RestoreStep.RESTORING -> Restoring(state)
            else -> Unit
        }
    }
}

/** Nothing of it is read, so nothing is said about what is in it. */
@Composable
fun NewerBackupDialog(
    visible: Boolean,
    onChooseAnother: () -> Unit,
    onClose: () -> Unit,
) {
    ProAlertDialog(
        visible = visible,
        icon = ProIconGlyph.Warning,
        iconTint = ProExpenseTheme.colors.warning,
        iconBackground = ProExpenseTheme.colors.warningTint,
        title = stringResource(R.string.restore_newer),
        body = AnnotatedString(stringResource(R.string.restore_newer_line)),
        confirmLabel = stringResource(R.string.restore_choose_another),
        onConfirm = onChooseAnother,
        dismissLabel = stringResource(R.string.clear_close),
        onDismiss = onClose,
        dismissOnBack = true,
        areButtonsStacked = true,
    )
}

@Composable
private fun ReviewButton(
    state: RestoreState,
    actions: RestoreActions,
) {
    val new = state.comparison?.new?.entries ?: 0
    PageButton(
        text =
            when {
                state.hasNew -> amountOf(R.plurals.restore_action, new)
                state.canRestore -> stringResource(R.string.restore_action_settings)
                else -> stringResource(R.string.clear_done_action)
            },
        onClick = if (state.canRestore) actions.onRestore else actions.onBack,
        modifier = Modifier.testTag("restore-start"),
    )
}

@Composable
private fun SourceCard(state: RestoreState) {
    val source = state.source ?: return
    val isFile = source is BackupSource.ChosenFile
    val typography = ProExpenseTheme.typography
    val line =
        when (state.step) {
            RestoreStep.PASSWORD -> R.string.restore_source_protected
            RestoreStep.READING -> R.string.restore_source_opening
            RestoreStep.UNREADABLE, RestoreStep.NEWER_APP -> R.string.restore_source_not_opened
            else ->
                when {
                    state.isUnlocked -> R.string.restore_source_unlocked
                    isFile -> R.string.import_file
                    else -> R.string.clear_from_drive
                }
        }
    ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        InfoRow(
            title = if (source is BackupSource.Fetched) timeText(source.savedAtEpochMillis) else source.name,
            line = stringResource(line),
            titleStyle = if (isFile) typography.monoFigure else typography.bodySemiBold,
            leading = { if (isFile) ProGlyphTile(ProIconGlyph.Note) else ProMarkTile(ProMark.GoogleDrive) },
        )
    }
}

@Composable
private fun Password(
    state: RestoreState,
    actions: RestoreActions,
) {
    PasswordField(
        value = state.password,
        onValueChange = actions.onPassword,
        placeholder = stringResource(R.string.protect_password),
        isError = state.isPasswordWrong,
        keyboardActions = KeyboardActions(onDone = { actions.onUnlock() }),
        modifier = Modifier.focusRequester(rememberAutoFocusRequester()).testTag("restore-password"),
    )
    if (state.isPasswordWrong) ProblemReason(stringResource(R.string.restore_password_wrong))
    PageButton(
        text = stringResource(R.string.restore_open),
        onClick = actions.onUnlock,
        enabled = state.password.isNotBlank(),
    )
}

@Composable
private fun Unreadable(onChooseAnother: () -> Unit) {
    ProNoteBox(
        text = stringResource(R.string.restore_unreadable_line),
        title = stringResource(R.string.restore_unreadable),
        isProblem = true,
    )
    PageButton(
        text = stringResource(R.string.restore_choose_another),
        onClick = onChooseAnother,
        variant = ProButtonVariant.Secondary,
        size = ProButtonSize.Md,
    )
}

@Composable
private fun Review(
    comparison: BackupComparison,
    state: RestoreState,
    actions: RestoreActions,
) {
    val here = comparison.alreadyHere.entries
    if (state.hasNew) {
        PageLabel(stringResource(R.string.restore_new))
        AddedAmounts(comparison.new)
    } else if (here > 0) {
        ProMessageState(
            glyph = ProIconGlyph.Check,
            title = stringResource(R.string.restore_nothing_new),
            body = amountOf(R.plurals.restore_nothing_new_line, here),
        )
        MessageGap()
    }
    UnreadableNote(comparison.unreadable)
    if (state.hasNew && here > 0) {
        ProNoteBox(
            text = stringResource(R.string.restore_here_line),
            title = amountOf(R.plurals.restore_here, here),
            isCalm = true,
        )
    }
    if (comparison.hasSettings) SettingsCard(state.withSettings, actions.onWithSettings)
}

private fun BackupContents.byKind(): List<Pair<Int, Int>> =
    listOf(
        R.plurals.amount_expenses to expenses,
        R.plurals.amount_repeating_bills to repeatingBills,
        R.plurals.amount_plans to plans,
        R.plurals.amount_loans to loans,
        R.plurals.amount_shared_costs to sharedCosts,
        R.plurals.amount_friends to friends,
        R.plurals.amount_categories to categories,
    )

/** Named before anything is written, one line for each kind (R18). */
@Composable
private fun UnreadableNote(unreadable: BackupContents) {
    val kinds = unreadable.byKind().filter { (_, amount) -> amount > 0 }
    if (kinds.isEmpty()) return
    val lines = kinds.map { (text, amount) -> cannotBeRead(text, amount) }
    ProNoteBox(
        text = stringResource(R.string.restore_damaged_line),
        title = lines.joinToString("\n"),
    )
}

@Composable
private fun cannotBeRead(
    @PluralsRes text: Int,
    amount: Int,
): String = stringResource(R.string.restore_damaged, amountOf(text, amount))

@Composable
private fun SettingsCard(
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
) {
    ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        ProSwitchItem(
            title = stringResource(R.string.backup_settings),
            subtitle = stringResource(if (isOn) R.string.restore_settings_on else R.string.restore_settings_off),
            checked = isOn,
            onChange = onChange,
            modifier = Modifier.testTag("restore-settings"),
        )
    }
}

@Composable
private fun Restoring(state: RestoreState) {
    val new = state.comparison?.new?.entries ?: 0
    ProMessageState(
        glyph = ProIconGlyph.Download,
        title =
            if (new > 0) {
                amountOf(R.plurals.restore_working, new)
            } else {
                stringResource(R.string.restore_working_settings)
            },
        body = stringResource(R.string.restore_working_line),
    )
}

private class RestoreReviewPreviews : PreviewParameterProvider<RestoreState> {
    private val state = previewReview
    override val values =
        sequenceOf(
            state,
            state.copy(step = RestoreStep.PASSWORD),
            state.copy(step = RestoreStep.PASSWORD, password = "12345678", isPasswordWrong = true),
            state.copy(step = RestoreStep.READING),
            state.copy(step = RestoreStep.UNREADABLE),
            state.copy(step = RestoreStep.NEWER_APP),
            state.copy(comparison = state.comparison?.copy(unreadable = BackupContents(expenses = 2, loans = 1))),
            state.copy(comparison = state.comparison?.copy(new = BackupContents(hasSettings = true))),
            state.copy(step = RestoreStep.RESTORING),
        )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun RestoreReviewPreview(
    @PreviewParameter(RestoreReviewPreviews::class) state: RestoreState,
) {
    ProExpenseTheme {
        Box {
            RestoreReviewScreen(state, RestoreActions())
            NewerBackupDialog(state.step == RestoreStep.NEWER_APP, onChooseAnother = {}, onClose = {})
        }
    }
}
