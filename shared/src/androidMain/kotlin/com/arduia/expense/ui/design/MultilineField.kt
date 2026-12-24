package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.TypedText
import com.arduia.expense.shared.limitedTo
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private const val MIN_LINES = 3
private const val PREVIEW_MAX = 500

/**
 * A box for a few lines of free text (REQ-PLN-6): it starts [MIN_LINES] lines high, grows with the text and takes at
 * most [maxLength] characters. Enter adds a line.
 */
@Composable
fun ProMultilineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    counter: String,
    maxLength: Int,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.searchField
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    if (field.text != value) field = TextFieldValue(value, TextRange(value.length))

    BasicTextField(
        value = field,
        onValueChange = {
            field = it.limitedTo(maxLength)
            onValueChange(field.text)
        },
        modifier = modifier.fillMaxWidth(),
        textStyle = typography.body.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        minLines = MIN_LINES,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { inner ->
            // The box is drawn inside the field, so a tap anywhere in it starts typing.
            Row(
                modifier =
                    Modifier
                        .clip(shape)
                        .border(BorderStroke(1.dp, colors.lineStrong), shape)
                        .background(colors.surface)
                        .proOptionRowPadding(),
                verticalAlignment = Alignment.Top,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(text = placeholder, style = typography.body, color = colors.muted)
                    inner()
                }
                Text(
                    text = counter,
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                    modifier = Modifier.padding(start = ProExpenseTheme.dimensions.space8),
                )
            }
        },
    )
}

private fun TextFieldValue.limitedTo(max: Int): TextFieldValue {
    if (text.length <= max) return this
    val fitted = TypedText(text, selection.end).limitedTo(max)
    return TextFieldValue(fitted.text, TextRange(fitted.cursor))
}

@Preview(name = "Multiline field — empty, filled", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProMultilineFieldPreview() {
    ProExpenseTheme {
        Column(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space16),
        ) {
            val text = "Riverside Hall, 12 Lake Road.\nCeremony at 3 pm, dinner at 6 pm.\nAsk for Nina.\nGate code 20B."
            ProMultilineField("", {}, "Place, times, booking number…", "0/$PREVIEW_MAX", PREVIEW_MAX)
            ProMultilineField(text, {}, "Place, times, booking number…", "${text.length}/$PREVIEW_MAX", PREVIEW_MAX)
        }
    }
}
