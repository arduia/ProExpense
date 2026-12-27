package com.arduia.expense.feature.logging

import com.arduia.expense.data.Result
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.data.TaxSettingsRepository
import com.arduia.expense.domain.FinanceRecord
import com.arduia.expense.domain.TaxPercent
import com.arduia.expense.shared.StatefulViewModel
import kotlinx.coroutines.launch

data class LoggingUiState(
    val tagOptions: List<TagOption> = emptyList(),
    /** True once the tag catalog's first emission has arrived — distinguishes "no tags exist"
     *  from "still loading", since [tagOptions] defaults to an empty list either way. */
    val tagOptionsLoaded: Boolean = false,
    val existingRecord: FinanceRecord? = null,
    /** Null until read, so a tax is never offered and then taken away (REQ-LOG-2). */
    val taxSettings: TaxSettings? = null,
)

/** Screen-level business logic for the quick-log / edit-expense flows (design plan §AddExpenseViewModel). */
class LoggingViewModel(
    observeTagOptions: ObserveTagOptionsUseCase,
    private val logExpense: LogExpenseUseCase,
    private val updateExpense: UpdateExpenseUseCase,
    private val loadExpenseForEdit: LoadExpenseForEditUseCase,
    private val taxSettings: TaxSettingsRepository,
) : StatefulViewModel<LoggingUiState>(LoggingUiState()) {
    init {
        viewModelScope.launch {
            observeTagOptions().collect { options ->
                setState { it.copy(tagOptions = options, tagOptionsLoaded = true) }
            }
        }
        viewModelScope.launch {
            taxSettings.observe().collect { settings -> setState { it.copy(taxSettings = settings) } }
        }
    }

    suspend fun save(input: SaveExpenseInput): SaveExpenseOutcome = logExpense(input)

    /** True when the next expenses are offered [percent] (REQ-LOG-2 R9). */
    suspend fun useAsUsualTax(percent: TaxPercent): Boolean = taxSettings.setUsualPercent(percent) is Result.Success

    suspend fun loadForEdit(recordId: String) {
        val record = loadExpenseForEdit(recordId)
        setState { it.copy(existingRecord = record) }
    }

    suspend fun update(input: SaveExpenseInput): SaveExpenseOutcome {
        val existing =
            currentState().existingRecord
                ?: return SaveExpenseOutcome.Failed("Record not found")
        return updateExpense(existing, input)
    }
}
