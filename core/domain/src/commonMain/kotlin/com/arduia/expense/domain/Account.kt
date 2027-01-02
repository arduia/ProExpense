package com.arduia.expense.domain

enum class PhotoVisibility { PRIVATE, PUBLIC }

/** Who the user of this app is, with or without a login. It is made on the phone and nobody can change it. */
data class Account(
    val id: String,
    /** A plain label for the user; it takes no part in recognising anyone. */
    val accountName: String? = null,
    val photoVisibility: PhotoVisibility = PhotoVisibility.PRIVATE,
    val isEmailVisible: Boolean = false,
    /** The profile the records on this phone came from, when they were kept at sign-out. */
    val keptFrom: String? = null,
    /** How much that was, to tell what came later from it. */
    val keptAmounts: String? = null,
    val keys: List<AccountKey> = emptyList(),
    val changedAtEpochMillis: Long = 0,
    /** When the cloud last had all of this; null while it never had. */
    val savedAtEpochMillis: Long? = null,
) {
    /** Nothing was changed since the cloud had it. */
    val isSaved: Boolean get() = savedAtEpochMillis != null && savedAtEpochMillis >= changedAtEpochMillis

    /** To compare by hand; only shown in Account details. */
    val checkCode: String
        get() =
            id
                .take(CHECK_CHARS)
                .uppercase()
                .chunked(CHECK_GROUP)
                .joinToString(" ")

    private companion object {
        const val CHECK_CHARS = 16
        const val CHECK_GROUP = 4
    }
}

/** One phone's public key. Every key after the first was added by merging and carries the [proof] of both keys. */
data class AccountKey(
    val publicKey: String,
    val isFirst: Boolean,
    val addedAtEpochMillis: Long,
    val addedSummary: String? = null,
    val proof: String? = null,
)
