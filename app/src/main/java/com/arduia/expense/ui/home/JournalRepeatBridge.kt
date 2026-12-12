package com.arduia.expense.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.arduia.expense.data.FinanceRecordRepository
import com.arduia.expense.data.RepeatRuleRepository
import com.arduia.expense.data.Result
import com.arduia.expense.domain.RecordId
import com.arduia.expense.domain.RepeatFrequency
import com.arduia.expense.feature.history.ui.JournalRepeatControl
import com.arduia.expense.feature.history.ui.JournalRepeatUi
import com.arduia.expense.feature.logging.SetRepeatUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject

/** Lets Journal (feature:history) show and change an expense's Repeats without depending on feature:logging. */
class JournalRepeatBridge(
    private val repeatRules: RepeatRuleRepository,
    private val records: FinanceRecordRepository,
    private val setRepeat: SetRepeatUseCase,
    private val dayLabel: (Long) -> String = ::dueDayLabel,
) : JournalRepeatControl {
    override fun observe(recordId: String): Flow<JournalRepeatUi> =
        repeatRules
            .observeActive()
            .map { rules ->
                val rule = rules.firstOrNull { it.sourceRecordId?.value == recordId }
                JournalRepeatUi(rule?.frequency, rule?.let { dayLabel(it.nextDueEpochDay) })
            }.distinctUntilChanged()

    override suspend fun set(
        recordId: String,
        frequency: RepeatFrequency?,
    ) {
        val record = (records.getById(RecordId(recordId)) as? Result.Success)?.data ?: return
        setRepeat(record, frequency)
    }
}

@Composable
fun rememberJournalRepeatBridge(
    repeatRules: RepeatRuleRepository = koinInject(),
    records: FinanceRecordRepository = koinInject(),
    setRepeat: SetRepeatUseCase = koinInject(),
): JournalRepeatControl = remember { JournalRepeatBridge(repeatRules, records, setRepeat) }
