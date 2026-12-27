package com.arduia.expense.storage.repository

import com.arduia.expense.data.Result
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.data.TaxSettingsRepository
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.storage.catchingResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class AppMetaTaxSettingsRepository(
    private val store: AppMetaLocalStore,
) : TaxSettingsRepository {
    override fun observe(): Flow<TaxSettings> =
        store
            .observe()
            .map { it.toTaxSettings() }
            .catch { emit(TaxSettings()) }
            .distinctUntilChanged()

    override suspend fun save(settings: TaxSettings): Result<Unit> =
        catchingResult {
            store.update {
                it.copy(
                    taxEnabled = settings.enabled,
                    taxBasisPoints = settings.usualPercent?.basisPoints?.toLong(),
                    taxCategoryIds = settings.categoryIds.sorted().joinToString(SEPARATOR),
                )
            }
            Unit
        }

    override suspend fun setUsualPercent(percent: TaxPercent): Result<Unit> =
        catchingResult {
            store.update { it.copy(taxBasisPoints = percent.basisPoints.toLong()) }
            Unit
        }

    private fun AppMetaSnapshot.toTaxSettings(): TaxSettings =
        TaxSettings(
            enabled = taxEnabled,
            usualPercent = TaxPercent.ofOrNull(taxBasisPoints),
            categoryIds = taxCategoryIds.split(SEPARATOR).filter { it.isNotBlank() }.toSet(),
        )

    private companion object {
        const val SEPARATOR = ","
    }
}
