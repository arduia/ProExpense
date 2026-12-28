package com.arduia.expense.feature.sync

import com.arduia.expense.data.CategoryRepository
import com.arduia.expense.data.DuplicateCheckRepository
import com.arduia.expense.data.DuplicateEntry
import com.arduia.expense.data.DuplicatePair
import com.arduia.expense.data.RemovedDuplicate
import com.arduia.expense.data.Result
import com.arduia.expense.domain.Category
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface DuplicateUiState {
    /** Not read yet, so "nothing to check" may not be shown. */
    data object Loading : DuplicateUiState

    data class Asking(
        val pair: DuplicatePair,
        /** This pair included. */
        val left: Int,
        val isAnswering: Boolean = false,
        val categories: Map<String, Category> = emptyMap(),
    ) : DuplicateUiState {
        fun categoryOf(entry: DuplicateEntry): Category? = categories[entry.record.categoryId.value]
    }

    data object Nothing : DuplicateUiState
}

sealed interface DuplicateAnswered {
    data class Removed(
        val removed: RemovedDuplicate,
    ) : DuplicateAnswered

    /** Nothing was changed. */
    data object Failed : DuplicateAnswered
}

/** "Same expense?" (REQ-SYNC-3 R17): one pair at a time, each with an answer of the user. */
class DuplicateController(
    private val scope: CoroutineScope,
    private val duplicates: DuplicateCheckRepository,
    categories: CategoryRepository,
) {
    /** The pair with an answer that is being stored. */
    private val answering = MutableStateFlow<String?>(null)

    val state: Flow<DuplicateUiState> =
        combine(duplicates.observePairs(), categories.observeAll(), answering) { pairs, all, answered ->
            val pair = pairs.firstOrNull() ?: return@combine DuplicateUiState.Nothing
            DuplicateUiState.Asking(pair, pairs.size, answered == pair.id, all.associateBy { it.id.value })
        }

    private val mutableAnswered = MutableSharedFlow<DuplicateAnswered>(extraBufferCapacity = 1)
    val answered: SharedFlow<DuplicateAnswered> = mutableAnswered.asSharedFlow()

    fun keepBoth(pair: DuplicatePair) =
        answer(pair) {
            duplicates.keepBoth(pair).also { if (it is Result.Error) mutableAnswered.tryEmit(DuplicateAnswered.Failed) }
        }

    fun keepOne(pair: DuplicatePair) =
        answer(pair) {
            duplicates.keepOne(pair).also {
                mutableAnswered.tryEmit(
                    when (it) {
                        is Result.Success -> DuplicateAnswered.Removed(it.data)
                        is Result.Error -> DuplicateAnswered.Failed
                    },
                )
            }
        }

    fun undo(removed: RemovedDuplicate) {
        scope.launch {
            if (duplicates.undo(removed) is Result.Error) mutableAnswered.tryEmit(DuplicateAnswered.Failed)
        }
    }

    private fun answer(
        pair: DuplicatePair,
        store: suspend () -> Result<*>,
    ) {
        if (!answering.compareAndSet(null, pair.id)) return
        scope.launch {
            try {
                // The buttons come back with the next pair, not for a moment with the answered one.
                if (store() is Result.Success) {
                    duplicates.observePairs().first { pairs ->
                        pairs.none { it.id == pair.id }
                    }
                }
            } finally {
                answering.value = null
            }
        }
    }
}
