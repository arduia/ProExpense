package com.arduia.expense.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.arduia.expense.ui.homeStartOfDay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.util.Calendar

/**
 * One thing Home reads. A null [value] is "not loaded yet"; a failed read keeps the last value
 * (REQ-HOME-4 R27, R28).
 */
internal data class ReadState<out T>(
    val value: T? = null,
    val failed: Boolean = false,
    val attempt: Int = 0,
)

/** The state of this flow for one [attempt]; an error ends it as failed instead of closing the app. */
internal fun <T> Flow<T>.asRead(
    attempt: Int,
    last: () -> T?,
): Flow<ReadState<T>> =
    map { ReadState(it, attempt = attempt) }
        .catch { emit(ReadState(last(), failed = true, attempt = attempt)) }

/** Reads [flow] again whenever [attempt] changes, and shows the last result until the new one arrives. */
@Composable
internal fun <T> rememberRead(
    attempt: Int,
    flow: () -> Flow<T>,
): ReadState<T> {
    var state by remember { mutableStateOf(ReadState<T>()) }
    LaunchedEffect(attempt) { flow().asRead(attempt) { state.value }.collect { state = it } }
    return state
}

/** Failed reads are being tried again once a newer attempt than theirs has started. */
internal fun isRetrying(
    attempt: Int,
    reads: List<ReadState<*>>,
): Boolean = reads.any { it.failed } && reads.filter { it.failed }.all { it.attempt != attempt }

/**
 * The time Home counts from, in weeks from [firstDayOfWeek] (ISO).
 * It moves on at midnight and whenever the app comes back.
 */
@Composable
internal fun rememberHomeNow(firstDayOfWeek: Int): Calendar {
    var millis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { millis = System.currentTimeMillis() }
    LaunchedEffect(millis) {
        delay(millisToNextDay(System.currentTimeMillis()))
        millis = System.currentTimeMillis()
    }
    return remember(millis, firstDayOfWeek) { homeCalendar(firstDayOfWeek).apply { timeInMillis = millis } }
}

/** Now, with its weeks starting on the ISO day [firstDayOfWeek]; `Calendar` counts from Sunday 1. */
internal fun homeCalendar(firstDayOfWeek: Int): Calendar =
    Calendar.getInstance().apply { this.firstDayOfWeek = firstDayOfWeek % DAYS_IN_WEEK + 1 }

private const val DAYS_IN_WEEK = 7

internal fun millisToNextDay(nowMillis: Long): Long {
    val tomorrow = Calendar.getInstance()
    tomorrow.timeInMillis = homeStartOfDay(nowMillis, tomorrow)
    tomorrow.add(Calendar.DAY_OF_YEAR, 1)
    return tomorrow.timeInMillis - nowMillis
}
