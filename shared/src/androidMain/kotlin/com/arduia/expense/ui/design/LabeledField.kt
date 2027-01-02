package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

/** [ProLabeledField] for text whose cursor place does not matter. */
@Composable
fun ProLabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    focus: FocusRequester? = null,
    isPassword: Boolean = false,
    imeAction: ImeAction = ImeAction.Done,
    onDone: (() -> Unit)? = null,
) {
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = if (field.text == value) field else TextFieldValue(value, TextRange(value.length))
    ProLabeledField(
        label = label,
        value = shown,
        onValueChange = {
            field = it
            if (it.text != value) onValueChange(it.text)
        },
        modifier = modifier,
        focus = focus,
        isPassword = isPassword,
        imeAction = imeAction,
        onDone = onDone,
    )
}

/** One line of text in a box that carries its own small label, blue while it is typed in. */
@Composable
fun ProLabeledField(
    label: String,
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier,
    focus: FocusRequester? = null,
    isPassword: Boolean = false,
    imeAction: ImeAction = ImeAction.Done,
    onDone: (() -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    var isFocused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (focus != null) Modifier.focusRequester(focus) else Modifier)
                .onFocusChanged { isFocused = it.isFocused }
                .semantics { contentDescription = label },
        textStyle = typography.bodySemiBold.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        singleLine = true,
        keyboardOptions =
            KeyboardOptions(
                keyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Text,
                imeAction = imeAction,
            ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        decorationBox = { inner ->
            // Drawn inside the field, so a tap anywhere in the box starts typing.
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(colors.surface)
                        .border(
                            width = if (isFocused) dimens.space2 else 1.dp,
                            color = if (isFocused) colors.primaryText else colors.lineStrong,
                            shape = shape,
                        ).padding(horizontal = dimens.space14, vertical = dimens.space8),
            ) {
                Text(label.uppercase(), style = typography.eyebrow, color = colors.onSurfaceMuted)
                inner()
            }
        },
    )
}

/** One line of text with its label above and a line below it, which turns into the [error]. */
@Composable
fun ProCaptionedField(
    /** Null under a title that says the same; then [description] names the field. */
    label: String?,
    value: String,
    onValueChange: (String) -> Unit,
    caption: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    enabled: Boolean = true,
    focus: FocusRequester? = null,
    onDone: (() -> Unit)? = null,
    placeholder: String = "",
    description: String = label.orEmpty(),
    isCaptionAtEnd: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    var isFocused by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        label?.let { Text(it, style = typography.captionSemiBold, color = colors.onSurface) }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(if (focus != null) Modifier.focusRequester(focus) else Modifier)
                    .onFocusChanged { isFocused = it.isFocused }
                    .semantics {
                        contentDescription = description
                        error?.let { error(it) }
                    },
            enabled = enabled,
            textStyle = typography.body.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            decorationBox = { inner ->
                // Drawn inside the field, so a tap anywhere in the box starts typing.
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = dimens.touchTargetMin)
                            .clip(shape)
                            .background(colors.surface)
                            .border(
                                width = if (isFocused || error != null) dimens.space2 else 1.dp,
                                color =
                                    when {
                                        error != null -> colors.danger
                                        isFocused -> colors.primaryText
                                        else -> colors.lineStrong
                                    },
                                shape = shape,
                            ).padding(horizontal = dimens.space14, vertical = dimens.space12),
                ) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(placeholder, style = typography.body, color = colors.muted)
                    }
                    inner()
                }
            },
        )
        Text(
            text = error ?: caption,
            style = if (error == null) typography.caption else typography.captionSemiBold,
            color = if (error == null) colors.onSurfaceMuted else colors.danger,
            textAlign = if (isCaptionAtEnd && error == null) TextAlign.End else TextAlign.Start,
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Preview(name = "Labeled field — text and password", widthDp = 320, showBackground = true)
@Composable
private fun ProLabeledFieldPreview() {
    ProExpenseTheme {
        Column(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.space16),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8),
        ) {
            ProLabeledField(label = "Name", value = "May 2026 report", onValueChange = {})
            ProLabeledField(label = "Password", value = "secret", onValueChange = {}, isPassword = true)
            ProCaptionedField("Hint", "Old school locker", {}, caption = "Optional · up to 60 characters")
            ProCaptionedField("Hint", "My PIN is 482913", {}, caption = "", error = "The hint contains the PIN.")
        }
    }
}
