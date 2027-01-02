package com.arduia.expense.domain

enum class AccountNameError { TOO_LONG, EMOJI }

/** Any name is fine and it may be left empty; two accounts may have the same one. */
object AccountNameRules {
    const val MAX = 30
    private val symbols = 0x2600..0x27BF
    private val pictures = 0x1F000..0x1FAFF
    private val stars = 0x2B00..0x2BFF
    private val tags = 0xE0020..0xE007F
    private const val PICTURE_STYLE = 0xFE0F
    private const val KEYCAP = 0x20E3

    fun check(text: String): AccountNameError? =
        when {
            hasEmoji(text) -> AccountNameError.EMOJI
            text.trim().length > MAX -> AccountNameError.TOO_LONG
            else -> null
        }

    private fun hasEmoji(text: String): Boolean = codePoints(text).any(::isEmoji)

    private fun isEmoji(code: Int): Boolean =
        code == PICTURE_STYLE || code == KEYCAP || listOf(symbols, pictures, stars, tags).any { code in it }

    private fun codePoints(text: String): Sequence<Int> =
        sequence {
            var i = 0
            while (i < text.length) {
                val isPair = text[i].isHighSurrogate() && i + 1 < text.length && text[i + 1].isLowSurrogate()
                yield(if (isPair) joined(text[i], text[i + 1]) else text[i].code)
                i += if (isPair) 2 else 1
            }
        }

    @Suppress("MagicNumber")
    private fun joined(
        high: Char,
        low: Char,
    ): Int = ((high.code - 0xD800) shl 10) + (low.code - 0xDC00) + 0x10000
}
