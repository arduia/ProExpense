package com.arduia.expense.ui.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.SignOutState
import com.arduia.expense.data.UnsentEntries
import com.arduia.expense.feature.importexport.ui.inWords
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProGlyphTone
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProItemDivider
import com.arduia.expense.ui.design.ProLoadingBar
import com.arduia.expense.ui.design.ProQuestionSheet
import com.arduia.expense.ui.design.ProQuestionSheetHost
import com.arduia.expense.ui.design.ProRowAction
import com.arduia.expense.ui.design.ProRowSection
import com.arduia.expense.ui.design.ProRowTile
import com.arduia.expense.ui.design.ProSheetButton
import com.arduia.expense.ui.design.ProSheetButtons
import com.arduia.expense.ui.design.ProStatusRow
import com.arduia.expense.ui.design.ProSwitchItem
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.preview.previewUnsent
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** What the user chose in the sheet. It outlives the PIN lock, so removing never comes back on by itself. */
class SignOutChoice(
    val isRemoving: Boolean = true,
    val isAskedOnceMore: Boolean = false,
    val onRemove: (Boolean) -> Unit = {},
    val onAskOnceMore: (Boolean) -> Unit = {},
)

@Composable
fun rememberSignOutChoice(state: SignOutState): SignOutChoice {
    var isOff by rememberSaveable { mutableStateOf(false) }
    var isAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state) {
        when (state) {
            SignOutState.Closed -> {
                isOff = false
                isAsked = false
            }
            SignOutState.Checking -> isAsked = false
            SignOutState.Saved, SignOutState.Leaving, SignOutState.Removing -> Unit
            // Off because something was missing; that it is saved later does not turn it on (R13, R14).
            else -> isOff = true
        }
    }
    return SignOutChoice(
        isRemoving = state == SignOutState.Saved && !isOff,
        isAskedOnceMore = isAsked && state.mayRemoveAnyway,
        onRemove = { isOff = !it },
        onAskOnceMore = { isAsked = it },
    )
}

private val SignOutState.mayRemoveAnyway: Boolean
    get() = this is SignOutState.Unsaved || this is SignOutState.NotSaved || this == SignOutState.OnlyCopy

class SignOutActions(
    val onClose: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onBackup: () -> Unit = {},
    /** [anyway] after the user was told what cannot come back. */
    val onSignOut: (remove: Boolean, anyway: Boolean) -> Unit = { _, _ -> },
)

/** Signing out starts with what is saved, then asks (REQ-PRD-5 R12-R14). */
@Composable
fun SignOutSheet(
    state: SignOutState,
    choice: SignOutChoice,
    actions: SignOutActions,
) {
    val isOpen = state != SignOutState.Closed && state != SignOutState.Removing
    // Slides away with what it last said.
    val shown = rememberLast(state.takeIf { isOpen })
    val isAsked = choice.isAskedOnceMore
    ProQuestionSheetHost(
        visible = isOpen,
        onClose = { if (isAsked) choice.onAskOnceMore(false) else actions.onClose() },
    ) {
        when {
            isAsked && shown != null -> AskedOnceMore(shown, choice, actions)
            shown is SignOutState.Unsaved -> Unsaved(shown.unsent, null, false, choice, actions)
            shown is SignOutState.NotSaved -> Unsaved(shown.unsent, shown.need, true, choice, actions)
            shown is SignOutState.AccountNotSaved -> AccountUnsaved(shown.need, actions)
            shown == SignOutState.Saved -> Saved(choice, actions)
            shown == SignOutState.OnlyCopy -> OnlyCopy(choice, actions)
            shown == SignOutState.Leaving -> Working(R.string.signout_leaving, null)
            else -> Working(R.string.signout_checking, actions.onClose)
        }
    }
}

@Composable
private fun Working(
    line: Int,
    onCancel: (() -> Unit)?,
) {
    ProQuestionSheet(stringResource(R.string.signout_title), stringResource(line)) {
        ProLoadingBar()
        ProSheetButtons {
            ProSheetButton(stringResource(R.string.signout_action), {}, Modifier.testTag("sign-out"), enabled = false)
            CancelButton(onClick = onCancel ?: {}, isEnabled = onCancel != null)
        }
    }
}

@Composable
private fun CancelButton(
    onClick: () -> Unit,
    isEnabled: Boolean = true,
) = ProSheetButton(
    text = stringResource(R.string.signout_cancel),
    onClick = onClick,
    variant = ProButtonVariant.SecondaryAccent,
    enabled = isEnabled,
)

@Composable
private fun Saved(
    choice: SignOutChoice,
    actions: SignOutActions,
) {
    ProQuestionSheet(stringResource(R.string.signout_title), stringResource(R.string.signout_saved_line)) {
        RemoveSwitch(choice.isRemoving, choice.onRemove)
        SignOutButtons(choice.isRemoving, actions)
    }
}

@Composable
private fun RemoveSwitch(
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
) {
    ProRowSection(label = null) {
        ProSwitchItem(
            title = stringResource(R.string.signout_remove),
            subtitle = stringResource(R.string.signout_remove_line),
            checked = isOn,
            onChange = onChange,
            modifier = Modifier.testTag("sign-out-remove"),
        )
    }
}

@Composable
private fun SignOutButtons(
    isRemoving: Boolean,
    actions: SignOutActions,
) {
    ProSheetButtons {
        ProSheetButton(
            text = stringResource(R.string.signout_action),
            onClick = { actions.onSignOut(isRemoving, false) },
            modifier = Modifier.testTag("sign-out"),
        )
        CancelButton(actions.onClose)
    }
}

@Composable
private fun Unsaved(
    unsent: UnsentEntries,
    need: CloudNeed?,
    hasTried: Boolean,
    choice: SignOutChoice,
    actions: SignOutActions,
) {
    val onlyHere = onlyHereText(unsent)
    val line = if (hasTried) stringResource(R.string.signout_failed_line, needText(need), onlyHere) else onlyHere
    ProQuestionSheet(stringResource(if (hasTried) R.string.signout_failed else R.string.signout_unsaved), line) {
        ProRowSection(label = null) {
            ProStatusRow(
                title = unsent.amounts.inWords() ?: stringResource(R.string.signout_latest),
                line = stringResource(R.string.signout_unsaved_row),
                tile = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Attention),
                action =
                    ProRowAction(
                        stringResource(if (hasTried) R.string.signout_try_again else R.string.signout_save_now),
                        actions.onSave,
                        Modifier.testTag("sign-out-save"),
                    ),
            )
        }
        RemoveSwitch(isOn = false) { choice.onAskOnceMore(true) }
        SignOutButtons(isRemoving = false, actions)
    }
}

/** Without a number only the proof is missing, which is not the same as nothing. */
@Composable
private fun onlyHereText(unsent: UnsentEntries): String =
    if (unsent.changes == 0) {
        stringResource(R.string.signout_unsure)
    } else {
        pluralStringResource(R.plurals.signout_changes, unsent.changes, unsent.changes)
    }

@Composable
internal fun needText(need: CloudNeed?): String =
    stringResource(
        when (need) {
            CloudNeed.CONNECTION, CloudNeed.ONLINE_MODE -> R.string.account_need_connection
            CloudNeed.ACCESS -> R.string.account_need_access
            CloudNeed.COPY_PIN -> R.string.account_need_pin
            CloudNeed.APP_UPDATE -> R.string.account_need_update
            CloudNeed.RECORDS, null -> R.string.account_need_other
        },
    )

@Composable
private fun OnlyCopy(
    choice: SignOutChoice,
    actions: SignOutActions,
) {
    ProQuestionSheet(stringResource(R.string.signout_only_copy), stringResource(R.string.signout_only_copy_line)) {
        ProRowSection(label = null) {
            ProStatusRow(
                title = stringResource(R.string.signout_backup_first),
                line = stringResource(R.string.signout_backup_line),
                modifier = Modifier.testTag("sign-out-backup"),
                tile = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Attention),
                onClick = actions.onBackup,
            )
        }
        RemoveSwitch(isOn = false) { choice.onAskOnceMore(true) }
        SignOutButtons(isRemoving = false, actions)
    }
}

/** Removing what is nowhere else is possible, but only after hearing what it is (REQ-PRD-5 R14). */
@Composable
private fun AskedOnceMore(
    state: SignOutState,
    choice: SignOutChoice,
    actions: SignOutActions,
) {
    val unsent = (state as? SignOutState.Unsaved)?.unsent ?: (state as? SignOutState.NotSaved)?.unsent
    val hasChanges = unsent != null && unsent.changes > 0
    val title =
        if (hasChanges) {
            pluralStringResource(R.plurals.signout_confirm, unsent.changes, unsent.changes)
        } else {
            stringResource(R.string.signout_confirm_all)
        }
    val line =
        if (hasChanges) {
            val what = unsent.amounts.inWords(isSentence = true) ?: stringResource(R.string.signout_latest)
            // "1 expense is", but "your latest changes are".
            val count = unsent.amounts.run { entries + paybacks }.takeIf { it > 0 } ?: unsent.changes
            pluralStringResource(R.plurals.signout_confirm_line, count, what)
        } else {
            stringResource(R.string.signout_confirm_all_line)
        }
    ProQuestionSheet(title, line) {
        ProSheetButtons {
            ProSheetButton(
                text = stringResource(R.string.signout_keep),
                onClick = { actions.onSignOut(false, false) },
                modifier = Modifier.testTag("sign-out-keep"),
            )
            ProSheetButton(
                text = stringResource(R.string.signout_remove_them),
                onClick = { actions.onSignOut(true, true) },
                modifier = Modifier.testTag("sign-out-remove-anyway"),
                variant = ProButtonVariant.Danger,
            )
            CancelButton(onClick = { choice.onAskOnceMore(false) })
        }
    }
}

@Composable
private fun AccountUnsaved(
    need: CloudNeed?,
    actions: SignOutActions,
) {
    val title = stringResource(R.string.signout_account_unsaved)
    ProQuestionSheet(title, stringResource(R.string.signout_account_unsaved_line)) {
        ProRowSection(label = null) {
            ProStatusRow(
                title = stringResource(R.string.signout_account_save),
                line = need?.let { needText(it) } ?: stringResource(R.string.signout_account_save_line),
                tile = ProRowTile(ProIconGlyph.Exclaim, ProGlyphTone.Attention),
                action =
                    ProRowAction(
                        stringResource(R.string.signout_save_now),
                        actions.onSave,
                        Modifier.testTag("sign-out-save"),
                    ),
            )
            ProItemDivider()
            ProStatusRow(
                title = stringResource(R.string.signout_backup_password),
                line = stringResource(R.string.signout_backup_line),
                modifier = Modifier.testTag("sign-out-backup"),
                onClick = actions.onBackup,
            )
        }
        ProSheetButtons {
            ProSheetButton(stringResource(R.string.signout_action), {}, Modifier.testTag("sign-out"), enabled = false)
            ProSheetButton(
                text = stringResource(R.string.signout_without),
                onClick = { actions.onSignOut(false, true) },
                modifier = Modifier.testTag("sign-out-without"),
                variant = ProButtonVariant.Danger,
            )
            CancelButton(actions.onClose)
        }
    }
}

/** Over everything while records leave the phone, so no half-empty list is ever seen (REQ-PRD-5 R15). */
@Composable
fun SigningOutPage(modifier: Modifier = Modifier) {
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val muted = ProExpenseTheme.colors.onSurfaceMuted
    BackHandler {}
    Box(
        modifier = modifier.fillMaxSize().background(ProExpenseTheme.colors.paper).safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(dimens.space32),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            Text(
                text = stringResource(R.string.signout_removing),
                style = typography.sheetTitle,
                color = ProExpenseTheme.colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.signout_removing_line),
                style = typography.body,
                color = muted,
                textAlign = TextAlign.Center,
            )
            ProLoadingBar(Modifier.padding(vertical = dimens.space8))
            Text(
                text = stringResource(R.string.signout_removing_hint),
                style = typography.caption,
                color = muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SignOutPreview(
    state: SignOutState,
    isAskedOnceMore: Boolean = false,
) {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize()) {
            val choice = SignOutChoice(state == SignOutState.Saved, isAskedOnceMore)
            SignOutSheet(state, choice, SignOutActions())
        }
    }
}

@Preview(name = "Sign out — checking", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SignOutCheckingPreview() = SignOutPreview(SignOutState.Checking)

@Preview(name = "Sign out — saved", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SignOutSavedPreview() = SignOutPreview(SignOutState.Saved)

@Preview(name = "Sign out — unsaved", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SignOutUnsavedPreview() = SignOutPreview(SignOutState.Unsaved(previewUnsent))

@Preview(name = "Sign out — saving failed", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SignOutFailedPreview() = SignOutPreview(SignOutState.NotSaved(CloudNeed.CONNECTION, previewUnsent))

@Preview(name = "Sign out — only copy", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SignOutOnlyCopyPreview() = SignOutPreview(SignOutState.OnlyCopy)

@Preview(name = "Sign out — asked once more", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SignOutConfirmPreview() = SignOutPreview(SignOutState.Unsaved(previewUnsent), isAskedOnceMore = true)

@Preview(name = "Sign out — account not saved", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SignOutAccountPreview() = SignOutPreview(SignOutState.AccountNotSaved())

@Preview(name = "Sign out — removing", heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun SigningOutPreview() = ProExpenseTheme { SigningOutPage() }
