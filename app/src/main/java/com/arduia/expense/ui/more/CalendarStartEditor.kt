package com.arduia.expense.ui.more

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import com.arduia.expense.data.CalendarStartChoice
import com.arduia.expense.data.CalendarStartRepository
import com.arduia.expense.data.Result
import com.arduia.expense.data.WeekStart
import com.arduia.expense.date.CalendarStart
import com.arduia.expense.feature.notifications.RemindersController
import com.arduia.expense.reminders.ReminderFactsBuilder
import com.arduia.expense.ui.design.regionFirstDayOfWeek
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import java.util.Calendar

enum class CalendarStartSheet { Week, Month }

/**
 * Where the week and the month start, and the two sheets that change it (REQ-MORE-4). It outlives the screens the
 * sheets open from, and the PIN lock, so a day picked but not saved is still there after unlocking.
 */
@Stable
class CalendarStartEditor internal constructor(
    private val repository: CalendarStartRepository,
    private val reminders: RemindersController,
    private val scope: CoroutineScope,
    openSheet: MutableState<CalendarStartSheet?>,
    pickedDay: MutableState<Int>,
) {
    /** Null until read. */
    var choice by mutableStateOf<CalendarStartChoice?>(null)
        internal set
    internal var regionDay by mutableStateOf(regionFirstDayOfWeek())
    var sheet by openSheet
        private set
    var picked by pickedDay
        private set
    var isSaving by mutableStateOf(false)
        private set

    /** Counts the saves that failed; each one is told once. */
    var failures by mutableStateOf(0)
        private set

    val current: CalendarStart? get() = choice?.resolve(regionDay)
    val canSave: Boolean get() = !isSaving && choice.let { it != null && it.monthDay != picked }

    fun openWeek() {
        if (choice != null) sheet = CalendarStartSheet.Week
    }

    fun openMonth() {
        picked = choice?.monthDay ?: return
        sheet = CalendarStartSheet.Month
    }

    fun close() {
        sheet = null
    }

    fun pick(day: Int) {
        if (!isSaving) picked = day
    }

    fun chooseWeek(week: WeekStart) = save(CalendarStartSheet.Week) { repository.setWeekStart(week) }

    fun saveMonth() {
        if (!canSave) return
        val day = picked
        save(CalendarStartSheet.Month) {
            repository.setMonthDay(day).also { if (it is Result.Success) monthMoved(day) }
        }
    }

    private fun monthMoved(day: Int) {
        val moved = CalendarStart(regionDay, day)
        reminders.monthStartChanged(ReminderFactsBuilder.endedMonth(Calendar.getInstance(), moved))
    }

    private fun save(
        from: CalendarStartSheet,
        write: suspend () -> Result<Unit>,
    ) {
        if (isSaving) return
        isSaving = true
        scope.launch {
            when (write()) {
                is Result.Success -> if (sheet == from) close()
                is Result.Error -> failures++
            }
            isSaving = false
        }
    }
}

@Composable
fun rememberCalendarStartEditor(): CalendarStartEditor {
    val repository: CalendarStartRepository = koinInject()
    val reminders: RemindersController = koinInject()
    val scope = rememberCoroutineScope()
    val sheet = rememberSaveable { mutableStateOf<CalendarStartSheet?>(null) }
    val picked = rememberSaveable { mutableStateOf(CalendarStart.FIRST_DAY) }
    val editor =
        remember(repository, reminders) { CalendarStartEditor(repository, reminders, scope, sheet, picked) }
    LaunchedEffect(editor) { repository.observe().collect { editor.choice = it } }
    // A phone moved to another region is followed without a restart.
    val configuration = LocalConfiguration.current
    LaunchedEffect(editor, configuration) { editor.regionDay = regionFirstDayOfWeek() }
    return editor
}
