package com.arduia.expense.domain

data class FinanceRecord(
    val id: RecordId,
    val money: Money,
    val homeCurrencyMoney: Money,
    val categoryId: CategoryId,
    val type: RecordType,
    val note: String?,
    val recordedAtEpochMillis: Long,
    val link: RecordLink = RecordLink.None,
    /**
     * Tamper/corruption-detection checksum over the record's content. Stamped by the data layer on
     * write and re-derived on read; `null` for records that predate integrity stamping.
     */
    val integrity: RecordChecksum? = null,
    /** Reserved for future multi-wallet support; `null` until wallets exist. No wallet feature yet. */
    val walletId: WalletId? = null,
    /** The tax inside [money], kept for the user's own records; totals never read it (REQ-LOG-2 R13). */
    val tax: IncludedTax? = null,
) {
    init {
        note?.let {
            require(it.length <= MAX_NOTE_LENGTH) { "Note must be at most $MAX_NOTE_LENGTH characters" }
        }
    }

    companion object {
        const val MAX_NOTE_LENGTH = 500
    }
}
