package com.arduia.expense.feature.sync

/** Platform seam for the automatic sync (REQ-SYNC-1 R13): schedules or cancels the background work. */
interface AutoSyncControl {
    fun apply(
        autoEnabled: Boolean,
        wifiOnly: Boolean,
    )

    /** Queues one automatic sync after a short delay; a newer request replaces a pending one. */
    fun scheduleSoon(wifiOnly: Boolean)
}
