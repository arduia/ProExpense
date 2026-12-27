package com.arduia.expense.ui.more

import com.arduia.expense.data.Result
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.data.TaxSettingsRepository
import com.arduia.expense.domain.TaxPercent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull

/** [stored] stays null for a setting that has not been read yet. */
internal class FakeTaxSettingsRepository(
    initial: TaxSettings? = TaxSettings(),
    var isFailing: Boolean = false,
) : TaxSettingsRepository {
    val stored = MutableStateFlow(initial)

    /** A save waits for it. */
    var pause: CompletableDeferred<Unit>? = null

    override fun observe(): Flow<TaxSettings> = stored.filterNotNull()

    override suspend fun save(settings: TaxSettings): Result<Unit> {
        pause?.await()
        if (isFailing) return Result.Error("disk full")
        stored.value = settings
        return Result.Success(Unit)
    }

    override suspend fun setUsualPercent(percent: TaxPercent): Result<Unit> =
        save((stored.value ?: TaxSettings()).copy(usualPercent = percent))
}
