package com.arduia.expense.ui.design

/** US-LOG-6: the note character cap applies everywhere a note is entered (Quick Log, Journal). */
const val NOTE_INPUT_MAX_LENGTH = 200

/** A note over the cap, such as an imported one, can still be shortened; it can never grow (REQ-HIS-3 R7). */
fun acceptsNoteChange(
    current: String,
    next: String,
): Boolean = next.length <= NOTE_INPUT_MAX_LENGTH || next.length < current.length
