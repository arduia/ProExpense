package com.arduia.expense.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** The last value that was there, for a page that is animating out after its data has gone. */
@Composable
fun <T : Any> rememberLast(value: T?): T? {
    val last = remember { arrayOf<Any?>(null) }
    if (value != null) last[0] = value
    @Suppress("UNCHECKED_CAST")
    return last[0] as T?
}
