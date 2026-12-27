package com.arduia.expense.data

import com.arduia.expense.domain.TaxPercent
import kotlinx.coroutines.flow.Flow

/** Whether an expense may carry the tax inside its amount, and where that is offered (REQ-LOG-2). */
data class TaxSettings(
    val enabled: Boolean = false,
    val usualPercent: TaxPercent? = null,
    val categoryIds: Set<String> = setOf(DEFAULT_CATEGORY_ID),
) {
    /** The one rule for offering a tax on an expense that has none. */
    fun offersTax(categoryId: String): Boolean = enabled && usualPercent != null && categoryId in categoryIds

    companion object {
        const val DEFAULT_CATEGORY_ID = "shopping"
    }
}

interface TaxSettingsRepository {
    /** The setting and its changes. Settings that cannot be read count as off. */
    fun observe(): Flow<TaxSettings>

    suspend fun save(settings: TaxSettings): Result<Unit>

    suspend fun setUsualPercent(percent: TaxPercent): Result<Unit>
}
