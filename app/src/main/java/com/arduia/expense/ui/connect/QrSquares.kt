package com.arduia.expense.ui.connect

import com.arduia.expense.ui.design.ProQrSquares
import io.nayuki.qrcodegen.QrCode

/** With the least correction that fits, so the squares stay large; the seal of the card finds every mistake. */
internal fun qrSquares(text: String): ProQrSquares {
    val code = QrCode.encodeText(text, QrCode.Ecc.LOW)
    return ProQrSquares(code.size, BooleanArray(code.size * code.size) { code.getModule(it % code.size, it / code.size) })
}
