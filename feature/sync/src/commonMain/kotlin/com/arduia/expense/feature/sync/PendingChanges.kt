package com.arduia.expense.feature.sync

import com.arduia.expense.data.SyncRowRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow

/**
 * Asks again after each change and after each sync (REQ-SYNC-4 R2). Changes that come while it asks are answered
 * together, and those of a running sync once it has ended.
 */
internal fun pendingChanges(
    rows: SyncRowRepository,
    engine: SyncEngine,
): Flow<Pending> =
    flow {
        var answered: Int? = null
        combine(rows.observeChanges(), engine.ended) { _, run -> run }.conflate().collect { run ->
            if (run == answered && engine.phase.value != SyncPhase.Idle) return@collect
            emit(Pending(rows.isSomethingWaiting(), run))
            answered = run
        }
    }

/** Unreadable counts as waiting: "synced" is only said when it is known. */
private suspend fun SyncRowRepository.isSomethingWaiting(): Boolean =
    try {
        hasSomethingToSend()
    } catch (e: CancellationException) {
        throw e
    } catch (
        @Suppress("TooGenericExceptionCaught") _: Exception,
    ) {
        true
    }
