package com.arduia.expense.feature.plan.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/** A field value whose cursor starts after what is already there, so typing adds to the end. */
@Composable
internal fun rememberEndCursorValue(text: String): MutableState<TextFieldValue> {
    val state = remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    // A value set from outside (another currency, a cleared field) moves the cursor to its end too.
    if (state.value.text != text) state.value = TextFieldValue(text, TextRange(text.length))
    return state
}
