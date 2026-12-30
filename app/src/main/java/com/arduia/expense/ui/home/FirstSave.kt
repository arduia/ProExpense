package com.arduia.expense.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** How much the notebook holds; null until it is read. */
data class NotebookCount(
    val entries: Int?,
    val loans: Int?,
) {
    /** Null until both are read. */
    val isEmpty: Boolean? get() = if (entries == null || loans == null) null else entries == 0 && loans == 0
}

/**
 * Tells whether a save is the first one (REQ-HOME-6 R6–R8). The new entry may or may not be in the list when
 * the save reports back, so it counts when the notebook was empty while the entry was written, and holds at
 * most this one now.
 */
@Stable
class FirstSave(
    startedEmpty: Boolean? = null,
) {
    private var startedEmpty by mutableStateOf(startedEmpty)

    /** Call when the entry form opens or closes, and when the notebook changes. */
    fun onChange(
        isWriting: Boolean,
        notebook: NotebookCount,
    ) {
        startedEmpty = if (isWriting) startedEmpty ?: notebook.isEmpty else null
    }

    fun isFirst(notebook: NotebookCount): Boolean {
        val holdsNothingElse = notebook.loans == 0 && (notebook.entries ?: 0) <= 1
        return startedEmpty == true && holdsNothingElse
    }

    companion object {
        val Saver = Saver<FirstSave, Boolean>(save = { it.startedEmpty }, restore = { FirstSave(it) })
    }
}

@Composable
fun rememberFirstSave(
    isWriting: Boolean,
    notebook: NotebookCount,
): FirstSave {
    val firstSave = rememberSaveable(saver = FirstSave.Saver) { FirstSave() }
    LaunchedEffect(isWriting, notebook) { firstSave.onChange(isWriting, notebook) }
    return firstSave
}
