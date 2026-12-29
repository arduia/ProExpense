package com.arduia.expense.feature.importexport.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.ui.design.PasswordField
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProNoteBox
import com.arduia.expense.ui.design.ProSwitchItem
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** What was typed. It lives as long as the sheet and is never kept (REQ-MORE-5 R8). */
data class FilePassword(
    val isOn: Boolean = true,
    val first: String = "",
    val second: String = "",
    /** The second one was left, so a difference is a mistake and not half a word. */
    val isSecondLeft: Boolean = false,
) {
    val isReady: Boolean get() = !isOn || (first.isNotBlank() && first == second)
    val isDifferent: Boolean get() = isOn && isSecondLeft && second.isNotEmpty() && first != second
}

/** Before a file is saved, from Clear data and from Delete the Drive copy. */
@Composable
fun ProtectFileSheet(
    visible: Boolean,
    onChoosePlace: (password: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    initial: FilePassword? = null,
    texts: ProtectTexts = ProtectTexts.File,
) {
    ProBottomSheetHost(
        visible = visible,
        title = null,
        onClose = onClose,
        modifier = modifier,
        allowTall = true,
        contentPadding = ProExpenseTheme.dimensions.screenPadding,
        containerColor = ProExpenseTheme.colors.paper,
    ) {
        var password by remember { mutableStateOf(initial ?: FilePassword(isOn = texts.startsOn)) }
        SheetContent(
            password = password,
            onChange = { password = it },
            onChoosePlace = { onChoosePlace(if (password.isOn) password.first else "") },
            onClose = onClose,
            texts = texts,
        )
    }
}

/** One sheet for a file, and for a backup that may go to Google Drive as well (REQ-MORE-5 R25). */
enum class ProtectTexts(
    @StringRes val title: Int,
    @StringRes val line: Int,
    @StringRes val note: Int,
    @StringRes val action: Int,
    @StringRes val switchLine: Int = R.string.protect_switch_line,
    /** Where a password is only an extra, it is not suggested, and nothing about it is amber. */
    val startsOn: Boolean = true,
) {
    File(R.string.protect_title, R.string.protect_line, R.string.protect_note_line, R.string.protect_choose_place),
    BackupInFile(
        R.string.protect_backup_title,
        R.string.protect_backup_line,
        R.string.protect_backup_note_line,
        R.string.protect_choose_place,
    ),
    BackupInDrive(
        R.string.protect_backup_title,
        R.string.protect_backup_line,
        R.string.protect_backup_note_line,
        R.string.save_backup_drive_action,
    ),

    /** The app locks these itself (REQ-IE-2 R8, R11). */
    LockedFile(
        R.string.protect_backup_title,
        R.string.protect_locked_line,
        R.string.protect_backup_note_line,
        R.string.protect_choose_place,
        R.string.protect_locked_switch_line,
        startsOn = false,
    ),
    LockedInDrive(
        R.string.protect_backup_title,
        R.string.protect_locked_line,
        R.string.protect_backup_note_line,
        R.string.save_backup_drive_action,
        R.string.protect_locked_switch_line,
        startsOn = false,
    ),
}

@Composable
private fun SheetContent(
    password: FilePassword,
    onChange: (FilePassword) -> Unit,
    onChoosePlace: () -> Unit,
    onClose: () -> Unit,
    texts: ProtectTexts,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    // The buttons scroll along: with the keyboard up in a short window there is no room to pin them.
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).testTag("protect-file"),
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Text(
            text = stringResource(texts.title),
            style = typography.sheetTitle,
            color = colors.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(texts.line), style = typography.body, color = colors.onSurfaceMuted)
        ProCard(padding = 0.dp) {
            ProSwitchItem(
                title = stringResource(R.string.protect_switch),
                subtitle = stringResource(texts.switchLine),
                checked = password.isOn,
                onChange = { onChange(FilePassword(isOn = it)) },
            )
        }
        if (password.isOn) PasswordFields(password, onChange, texts)
        PageButton(
            text = stringResource(texts.action),
            onClick = onChoosePlace,
            enabled = password.isReady,
        )
        PageButton(
            text = stringResource(R.string.protect_cancel),
            onClick = onClose,
            variant = ProButtonVariant.Secondary,
        )
    }
}

@Composable
private fun PasswordFields(
    password: FilePassword,
    onChange: (FilePassword) -> Unit,
    texts: ProtectTexts,
) {
    val dimens = ProExpenseTheme.dimensions
    val focusManager = LocalFocusManager.current
    var wasInSecond by remember { mutableStateOf(false) }
    PasswordField(
        value = password.first,
        onValueChange = { onChange(password.copy(first = it)) },
        placeholder = stringResource(R.string.protect_password),
        imeAction = ImeAction.Next,
        modifier = Modifier.focusRequester(rememberAutoFocusRequester()).testTag("protect-first"),
    )
    PasswordField(
        value = password.second,
        onValueChange = { onChange(password.copy(second = it, isSecondLeft = false)) },
        placeholder = stringResource(R.string.protect_password_again),
        isError = password.isDifferent,
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        modifier =
            Modifier
                .onFocusChanged {
                    if (wasInSecond && !it.isFocused) onChange(password.copy(isSecondLeft = true))
                    wasInSecond = it.isFocused
                }.testTag("protect-second"),
    )
    if (password.isDifferent) {
        Text(
            text = stringResource(R.string.protect_different),
            style = ProExpenseTheme.typography.caption,
            color = ProExpenseTheme.colors.danger,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    Box {
        ProNoteBox(
            text = stringResource(texts.note),
            title = stringResource(R.string.protect_note),
            isCalm = !texts.startsOn,
        )
    }
}

@Composable
private fun ProtectPreview(
    password: FilePassword,
    texts: ProtectTexts = ProtectTexts.File,
) {
    ProExpenseTheme {
        ProtectFileSheet(visible = true, onChoosePlace = {}, onClose = {}, initial = password, texts = texts)
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ProtectBackupPreview() {
    ProtectPreview(FilePassword(first = "12345678", second = "12345678"), ProtectTexts.BackupInDrive)
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ProtectFilePreview() = ProtectPreview(FilePassword(first = "12345678", second = "12345678"))

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ProtectFileDifferentPreview() {
    ProtectPreview(FilePassword(first = "12345678", second = "12345", isSecondLeft = true))
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ProtectFileNonePreview() = ProtectPreview(FilePassword(isOn = false))

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ProtectLockedBackupPreview() = ProtectPreview(FilePassword(isOn = false), ProtectTexts.LockedInDrive)

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ProtectLockedFilePreview() = ProtectPreview(FilePassword(), ProtectTexts.LockedFile)
