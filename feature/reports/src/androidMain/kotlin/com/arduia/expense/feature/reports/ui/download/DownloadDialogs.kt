package com.arduia.expense.feature.reports.ui.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.reports.MIN_FILE_PASSWORD
import com.arduia.expense.feature.reports.R
import com.arduia.expense.feature.reports.ReportFileName
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProLabeledField
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
internal fun NameDialog(
    visible: Boolean,
    name: String,
    ending: String,
    onUse: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var typed by remember(visible, name) { mutableStateOf(TextFieldValue(name, TextRange(name.length))) }
    ProAlertDialog(
        visible = visible,
        icon = ProIconGlyph.Edit,
        iconTint = ProExpenseTheme.colors.primaryText,
        iconBackground = ProExpenseTheme.colors.primaryTint,
        title = stringResource(R.string.reports_name_title),
        body = AnnotatedString(stringResource(R.string.reports_name_body, ending)),
        confirmLabel = stringResource(R.string.reports_name_use),
        onConfirm = { onUse(typed.text) },
        dismissLabel = stringResource(R.string.reports_cancel),
        onDismiss = onDismiss,
        dismissOnBack = true,
    ) {
        ProLabeledField(
            label = stringResource(R.string.reports_file_name),
            value = typed,
            onValueChange = { typed = it.copy(text = ReportFileName.typed(it.text)) },
            focus = rememberAutoFocusRequester(),
            onDone = { onUse(typed.text) },
        )
    }
}

/** The words typed here are only ever kept in memory (R17). */
@Composable
internal fun PasswordDialog(
    visible: Boolean,
    password: String?,
    onSet: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var first by remember(visible) { mutableStateOf(password.orEmpty()) }
    var again by remember(visible) { mutableStateOf(password.orEmpty()) }
    val isRemoving = password != null && first.isEmpty() && again.isEmpty()
    val isReady = isRemoving || (first == again && first.length >= MIN_FILE_PASSWORD)
    val confirm = if (isRemoving) R.string.reports_password_remove else R.string.reports_password_use
    val error =
        when {
            again.isEmpty() || isReady -> null
            first != again -> stringResource(R.string.reports_password_different)
            else -> stringResource(R.string.reports_password_short, "$MIN_FILE_PASSWORD")
        }
    ProAlertDialog(
        visible = visible,
        icon = ProIconGlyph.Lock,
        iconTint = ProExpenseTheme.colors.primaryText,
        iconBackground = ProExpenseTheme.colors.primaryTint,
        title = stringResource(R.string.reports_password_title),
        body = AnnotatedString(stringResource(R.string.reports_password_body)),
        confirmLabel = stringResource(confirm),
        onConfirm = { onSet(first) },
        dismissLabel = stringResource(R.string.reports_cancel),
        onDismiss = onDismiss,
        confirmEnabled = isReady,
        errorMessage = error,
        dismissOnBack = true,
    ) {
        PasswordFields(first, again, { first = it }, { again = it }, onDone = { if (isReady) onSet(first) })
    }
}

@Composable
private fun PasswordFields(
    first: String,
    again: String,
    onFirst: (String) -> Unit,
    onAgain: (String) -> Unit,
    onDone: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)) {
        ProLabeledField(
            label = stringResource(R.string.reports_password),
            value = first,
            onValueChange = onFirst,
            focus = rememberAutoFocusRequester(),
            isPassword = true,
            imeAction = ImeAction.Next,
        )
        ProLabeledField(
            label = stringResource(R.string.reports_password_again),
            value = again,
            onValueChange = onAgain,
            isPassword = true,
            onDone = onDone,
        )
    }
}

@Preview(name = "Builder dialog — name", widthDp = 360, heightDp = 640)
@Composable
private fun NameDialogPreview() {
    ProExpenseTheme { NameDialog(true, "May 2026 report", "pdf", {}, {}) }
}

@Preview(name = "Builder dialog — password", widthDp = 360, heightDp = 640)
@Composable
private fun PasswordDialogPreview() {
    ProExpenseTheme { PasswordDialog(true, null, {}, {}) }
}
