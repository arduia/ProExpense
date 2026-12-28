package com.arduia.expense.domain

import com.arduia.expense.shared.platformDigestHex

/** An ID made from what a row says, so two phones that say the same write the same row (REQ-SYNC-3 R4). */
object ContentId {
    const val LENGTH = 32

    /** Changing this formula would duplicate every row already in Drive. */
    fun of(vararg parts: String): String =
        platformDigestHex(
            "SHA-256",
            parts.joinToString("") { "${it.length}:$it" },
        ).take(LENGTH)
}
