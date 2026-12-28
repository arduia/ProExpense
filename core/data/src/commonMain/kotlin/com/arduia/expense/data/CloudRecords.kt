package com.arduia.expense.data

/**
 * The copy of the records outside this phone, as the parts of the app see it that delete data here. It has to be
 * off before anything is cleared, or the next sync would bring it back or delete it everywhere (REQ-SYNC-3 R18, R19).
 */
interface CloudRecords {
    /** The records are kept in the cloud too. */
    suspend fun isOn(): Boolean

    suspend fun hasAccount(): Boolean

    /** Returns once no sync runs and none can start. The copy itself stays. */
    suspend fun turnOff()

    /** Forgets the account and everything needed to open the copy. The copy itself stays. */
    suspend fun removeAccount()
}
