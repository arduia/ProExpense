package com.arduia.expense.feature.loan.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.feature.loan.R
import com.arduia.expense.feature.loan.ui.preview.LOAN_NOTE_MAX
import com.arduia.expense.feature.loan.ui.preview.LOAN_PERSON_MAX
import com.arduia.expense.feature.loan.ui.preview.LoanAddFormState
import com.arduia.expense.feature.loan.ui.preview.LoanSide
import com.arduia.expense.feature.loan.ui.preview.previewLoanAddLent
import com.arduia.expense.feature.loan.ui.preview.previewLoanEditOwe
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.DetailNoteField
import com.arduia.expense.ui.design.FriendOption
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProFriendField
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proOptionRowPadding
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.design.rememberAutoFocusRequester
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The friend picker inside the loan form (REQ-PRD-3 R7). */
@Immutable
data class LoanFriendFieldState(
    val suggestions: List<FriendOption> = emptyList(),
    val addNewName: String? = null,
    val selected: FriendOption? = null,
    val selectedIsNew: Boolean = false,
    val onPick: (FriendOption) -> Unit = {},
    val onAddNew: () -> Unit = {},
    val onClear: () -> Unit = {},
    /** Asks which friend is meant when several have the typed name; saving waits for the answer. */
    val sameName: String? = null,
)

/** What the loan form can do; every action defaults to nothing for previews. */
@Immutable
data class LoanFormActions(
    val onBack: () -> Unit = {},
    val onSideSelected: (LoanSide) -> Unit = {},
    val onPersonChange: (String) -> Unit = {},
    val onAmountChange: (String) -> Unit = {},
    val onPickDue: () -> Unit = {},
    val onNoteChange: (String) -> Unit = {},
    val onRecordAsTransactionChange: (Boolean) -> Unit = {},
    val onSave: () -> Unit = {},
    val onSamePersonAnswer: (Boolean) -> Unit = {},
)

/** New loan and Edit, as a full screen (REQ-LOAN-1 R12): the fields scroll, Save stays in view. */
@Composable
fun LoanFormScreen(
    form: LoanAddFormState,
    actions: LoanFormActions,
    modifier: Modifier = Modifier,
    similarPerson: String? = null,
    samePersonAnswer: Boolean? = null,
    friendField: LoanFriendFieldState = LoanFriendFieldState(),
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val editing = form.editingId != null
    val sideLabel = stringResource(if (form.side == LoanSide.Lent) R.string.loan_tab_lent else R.string.loan_tab_owe)

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .testTag(LOAN_FORM_TAG)
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
    ) {
        ProFlatHeader(
            title = stringResource(if (editing) R.string.loan_edit_record else R.string.loan_add_title),
            // The side is fixed once a loan is saved, so editing names it instead of offering it.
            eyebrow = if (editing) sideLabel else stringResource(R.string.loan_eyebrow),
            onBack = actions.onBack,
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = dimens.screenPadding, vertical = dimens.space16),
            verticalArrangement = Arrangement.spacedBy(dimens.space16),
        ) {
            if (!editing) LoanSideToggle(side = form.side, onSideSelected = actions.onSideSelected)
            LoanFormFields(form, actions, similarPerson, samePersonAnswer, friendField)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
        ProButton(
            text = stringResource(R.string.loan_save_record),
            onClick = actions.onSave,
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            fillMaxWidth = true,
            enabled = form.canSave && friendField.sameName == null,
            modifier = Modifier.padding(horizontal = dimens.screenPadding, vertical = dimens.space16),
        )
    }
}

@Composable
private fun LoanFormFields(
    form: LoanAddFormState,
    actions: LoanFormActions,
    similarPerson: String?,
    samePersonAnswer: Boolean?,
    friendField: LoanFriendFieldState,
) {
    val dimens = ProExpenseTheme.dimensions
    LoanFieldGroup(label = stringResource(R.string.loan_person_label)) {
        ProFriendField(
            text = form.person,
            onTextChange = { actions.onPersonChange(it.take(LOAN_PERSON_MAX)) },
            placeholder = stringResource(R.string.loan_person_placeholder),
            suggestions = friendField.suggestions,
            addNewName = friendField.addNewName,
            onPick = friendField.onPick,
            onAddNew = friendField.onAddNew,
            selected = friendField.selected,
            selectedIsNew = friendField.selectedIsNew,
            onClear = friendField.onClear,
            helper = friendField.sameName,
            focusRequester = rememberAutoFocusRequester(),
        )
        if (similarPerson != null) {
            SamePersonPrompt(
                existingName = similarPerson,
                answer = samePersonAnswer,
                onAnswer = actions.onSamePersonAnswer,
            )
        }
    }

    LoanFieldGroup(label = stringResource(R.string.loan_amount_label)) {
        LoanAmountField(rawValue = form.amountRaw, onValueChange = actions.onAmountChange)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
        // A label that wraps keeps the two dates on one line.
        verticalAlignment = Alignment.Bottom,
    ) {
        LoanFieldGroup(label = stringResource(R.string.loan_date_label), modifier = Modifier.weight(1f)) {
            LoanDatePill(label = form.dateLabel, isPlaceholder = false, onClick = null)
        }
        LoanFieldGroup(label = stringResource(R.string.loan_due_optional), modifier = Modifier.weight(1f)) {
            LoanDatePill(
                label = form.dueLabel ?: stringResource(R.string.loan_due_none),
                isPlaceholder = form.dueLabel == null,
                onClick = actions.onPickDue,
            )
        }
    }

    LoanFieldGroup(label = stringResource(R.string.loan_note_label)) {
        DetailNoteField(
            value = form.note,
            onValueChange = actions.onNoteChange,
            maxLength = LOAN_NOTE_MAX,
            placeholder = stringResource(R.string.loan_note_placeholder),
            atLimit = form.note.length >= LOAN_NOTE_MAX,
            errorMessage = null,
        )
    }

    LoanRecordAsTransactionRow(
        checked = form.recordAsTransaction,
        onCheckedChange = actions.onRecordAsTransactionChange,
    )
}

@Composable
private fun LoanSideToggle(
    side: LoanSide,
    onSideSelected: (LoanSide) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val containerShape = ProExpenseTheme.shapes.chip

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(containerShape)
                .background(colors.paperAlt)
                .padding(dimens.space4),
        horizontalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        LoanToggleSegment(
            label = stringResource(R.string.loan_tab_lent),
            selected = side == LoanSide.Lent,
            accent = colors.success,
            onClick = { onSideSelected(LoanSide.Lent) },
            modifier = Modifier.weight(1f),
        )
        LoanToggleSegment(
            label = stringResource(R.string.loan_tab_owe),
            selected = side == LoanSide.Owe,
            accent = colors.danger,
            onClick = { onSideSelected(LoanSide.Owe) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LoanToggleSegment(
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val containerShape = ProExpenseTheme.shapes.chip

    // Text has no built-in vertical centering, so a bare Text with a minHeight taller than its
    // own line height (from the touch-target padding below) renders top-anchored — wrap in a
    // Box so the label centers within the enlarged touch target instead of sitting "up" a bit.
    Box(
        modifier =
            modifier
                .defaultMinSize(minHeight = dimens.touchTargetMin)
                .minimumInteractiveComponentSize()
                .clip(containerShape)
                .background(if (selected) colors.surface else colors.paperAlt)
                .then(
                    if (selected) {
                        Modifier.border(BorderStroke(1.dp, colors.line), containerShape)
                    } else {
                        Modifier
                    },
                ).proClickable(onClick = onClick, shape = containerShape)
                .padding(vertical = dimens.space8),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = if (selected) typography.bodySemiBold else typography.bodyMedium,
            color = if (selected) accent else colors.onSurfaceMuted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun LoanRecordAsTransactionRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .proSwitchRow(checked = checked, onCheckedChange = onCheckedChange)
                .heightIn(min = dimens.touchTargetMin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space4)) {
            Text(
                text = stringResource(R.string.loan_record_as_transaction_label),
                style = typography.bodyMedium,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(R.string.loan_record_as_transaction_caption),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
        ProSwitch(
            checked = checked,
        )
    }
}

@Composable
private fun LoanFieldGroup(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        LoanFieldLabel(label)
        content()
    }
}

@Composable
private fun LoanFieldLabel(label: String) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    Text(text = label, style = typography.eyebrow, color = colors.onSurfaceVariant)
}

@Composable
private fun LoanAmountField(
    rawValue: String,
    onValueChange: (String) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField

    BasicTextField(
        value = rawValue,
        // Digits plus a single decimal point, capped like AmountInput (7-digit whole part,
        // 2-digit fraction) — this used to strip the decimal entirely, silently rounding every
        // loan amount to whole dollars on both entry and edit-reload.
        onValueChange = { input -> onValueChange(normalizeLoanAmountInput(input)) },
        modifier = Modifier.fillMaxWidth(),
        textStyle = typography.detailsAmount.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        visualTransformation = LoanCurrencyTransformation,
        singleLine = true,
        decorationBox = { inner ->
            Row(modifier = Modifier.loanFieldBox(), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    if (rawValue.isEmpty()) {
                        Text(text = "$0", style = typography.detailsAmount, color = colors.muted)
                    }
                    inner()
                }
                Text(
                    text = stringResource(R.string.loan_currency_usd),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        },
    )
}

/** The box every field of the form is drawn in; drawn inside a text field, so all of it can be tapped. */
@Composable
private fun Modifier.loanFieldBox(): Modifier {
    val colors = ProExpenseTheme.colors
    val shape = ProExpenseTheme.shapes.searchField
    return this
        .fillMaxWidth()
        .defaultMinSize(minHeight = ProExpenseTheme.dimensions.touchTargetMin)
        .clip(shape)
        .border(BorderStroke(1.dp, colors.lineStrong), shape)
        .background(colors.surface)
        .proOptionRowPadding()
}

/** Without [onClick] the date is only shown: no box and no ripple that would promise a picker. */
@Composable
internal fun LoanDatePill(
    label: String,
    isPlaceholder: Boolean,
    onClick: (() -> Unit)?,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    val box =
        if (onClick != null) {
            Modifier.clip(shape).proClickable(onClick = onClick, shape = shape).loanFieldBox()
        } else {
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = dimens.touchTargetMin)
                .padding(vertical = dimens.space12)
        }

    Row(
        modifier = box,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        ProIcon(
            glyph = ProIconGlyph.Calendar,
            contentDescription = null,
            tint = colors.muted,
            size = dimens.iconInline,
        )
        Text(
            text = label,
            style = typography.bodyMedium,
            color = if (isPlaceholder) colors.muted else colors.onSurface,
        )
    }
}

const val LOAN_FORM_TAG = "loan_form"
private const val LOAN_AMOUNT_MAX_WHOLE_DIGITS = 7
private const val LOAN_AMOUNT_MAX_FRACTION_DIGITS = 2

/** Caps free-text amount input to a single decimal point, 7-digit whole part, 2-digit fraction. */
private fun normalizeLoanAmountInput(raw: String): String {
    val filtered = raw.filter { it.isDigit() || it == '.' }
    val firstDot = filtered.indexOf('.')
    val singleDot =
        if (firstDot == -1) {
            filtered
        } else {
            filtered.substring(0, firstDot + 1) + filtered.substring(firstDot + 1).replace(".", "")
        }
    val parts = singleDot.split(".")
    return if (parts.size == 2) {
        parts[0].take(LOAN_AMOUNT_MAX_WHOLE_DIGITS) + "." + parts[1].take(LOAN_AMOUNT_MAX_FRACTION_DIGITS)
    } else {
        singleDot.take(LOAN_AMOUNT_MAX_WHOLE_DIGITS)
    }
}

/** Renders the raw "$" amount grouped by thousands; cursor pinned to the field end. */
private object LoanCurrencyTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val grouped = if (raw.isEmpty()) "" else AmountInput.formatDisplay(raw)
        val display = "$$grouped"
        val mapping =
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = if (offset <= 0) 1 else display.length

                override fun transformedToOriginal(offset: Int): Int = if (offset <= 1) 0 else raw.length
            }
        return TransformedText(AnnotatedString(display), mapping)
    }
}

@Preview(
    name = "Loan form — new loan",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanFormNewPreview() {
    ProExpenseTheme { LoanFormScreen(previewLoanAddLent, LoanFormActions()) }
}

@Preview(
    name = "Loan form — edit",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanFormEditPreview() {
    ProExpenseTheme { LoanFormScreen(previewLoanEditOwe, LoanFormActions()) }
}

@Preview(
    name = "Loan form — two friends of one name",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun LoanFormSameNamePreview() {
    val friends =
        listOf(
            FriendOption("k1", "Ken", "K", 3, caption = "Connected Jan 5"),
            FriendOption("k2", "Ken", "K", caption = "Connected Jan 9"),
        )
    ProExpenseTheme {
        LoanFormScreen(
            form = previewLoanAddLent.copy(person = "Ken"),
            actions = LoanFormActions(),
            friendField = LoanFriendFieldState(friends, sameName = "Two friends are called Ken. Choose one."),
        )
    }
}
