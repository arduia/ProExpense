package com.arduia.expense.feature.logging

import com.arduia.expense.data.Result
import com.arduia.expense.data.TaxSettings
import com.arduia.expense.data.TaxSettingsRepository
import com.arduia.expense.domain.TaxPercent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class HeldBackTaxSettings : TaxSettingsRepository {
    val read = MutableStateFlow<TaxSettings?>(null)
    var isFailing = false

    override fun observe(): Flow<TaxSettings> = read.filterNotNull()

    override suspend fun save(settings: TaxSettings): Result<Unit> = Result.Success(Unit)

    override suspend fun setUsualPercent(percent: TaxPercent): Result<Unit> {
        if (isFailing) return Result.Error("disk full")
        read.value = read.value?.copy(usualPercent = percent)
        return Result.Success(Unit)
    }
}

/** REQ-LOG-2 R1, R9 and the "setting not read" row of the state matrix. */
class LoggingViewModelTest {
    private val settings = HeldBackTaxSettings()
    private val viewModel =
        LoggingViewModel(
            observeTagOptions = ObserveTagOptionsUseCase(FakePlanRepository(), FakeLoanRepository()),
            logExpense = LogExpenseUseCase(LogExpenseUseCaseTest.FakeLoggingRepository()),
            updateExpense = UpdateExpenseUseCase(UpdateExpenseUseCaseTest.FakeFinanceRecordRepository()),
            loadExpenseForEdit =
                LoadExpenseForEditUseCase(UpdateExpenseUseCaseTest.FakeFinanceRecordRepository()),
            taxSettings = settings,
        )

    private suspend fun awaitState(isReached: (LoggingUiState) -> Boolean) =
        withContext(Dispatchers.Default) { viewModel.uiState.first(isReached) }

    @Test
    fun untilTheSettingIsRead_itIsUnknown_neverOff() =
        runTest {
            val seen = mutableListOf<TaxSettings?>()
            val job =
                launch(Dispatchers.Unconfined) {
                    viewModel.uiState.first {
                        seen += it.taxSettings
                        it.taxSettings != null
                    }
                }
            awaitState { it.tagOptionsLoaded }
            val on = TaxSettings(enabled = true, usualPercent = TaxPercent(800))
            settings.read.value = on
            job.join()
            viewModel.onCleared()
            assertEquals(listOf(null, on), seen.distinct())
        }

    // C20
    @Test
    fun aNewUsualPercent_isOfferedNext_andAFailureIsReported() =
        runTest {
            settings.read.value = TaxSettings(enabled = true, usualPercent = TaxPercent(800))
            assertTrue(viewModel.useAsUsualTax(TaxPercent(500)))
            awaitState { it.taxSettings?.usualPercent == TaxPercent(500) }
            settings.isFailing = true
            assertFalse(viewModel.useAsUsualTax(TaxPercent(600)))
            viewModel.onCleared()
        }
}
