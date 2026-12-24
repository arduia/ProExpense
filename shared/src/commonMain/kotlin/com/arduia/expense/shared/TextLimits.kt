package com.arduia.expense.shared

/** Like [take], but never leaves half of an emoji at the end. */
fun String.takeWholeCharacters(max: Int): String {
    val cut = take(max.coerceAtLeast(0))
    val splitsPair = cut.length < length && cut.lastOrNull()?.isHighSurrogate() == true
    return if (splitsPair) cut.dropLast(1) else cut
}

/** A field's text and where its cursor stands. */
data class TypedText(
    val text: String,
    val cursor: Int,
)

/**
 * Fits what was just typed or pasted into [max] characters. Only the new text before the cursor is shortened: what was
 * already written after it is never pushed out.
 */
fun TypedText.limitedTo(max: Int): TypedText {
    if (text.length <= max) return this
    val tail = text.drop(cursor).takeWholeCharacters(max)
    val head = text.take(cursor).takeWholeCharacters(max - tail.length)
    return TypedText(head + tail, head.length)
}
