package com.arduia.expense.feature.sync

import com.arduia.expense.data.Result
import com.arduia.expense.data.SyncFailureKind

/** Ends a sync with the reason the user sees; what was already merged or sent stays. */
internal class SyncStopped(
    val kind: SyncFailureKind,
) : Exception(kind.name)

internal fun <T> Result<T>.orStop(): T =
    when (this) {
        is Result.Success -> data
        is Result.Error -> throw SyncStopped(kind())
    }

private fun Result.Error.kind(): SyncFailureKind =
    when (cause) {
        is DriveOfflineException -> SyncFailureKind.OFFLINE
        is DriveAccessNeededException -> SyncFailureKind.ACCESS_NEEDED
        else -> SyncFailureKind.DRIVE_ERROR
    }
