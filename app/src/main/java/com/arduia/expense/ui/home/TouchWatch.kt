package com.arduia.expense.ui.home

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Knows when the screen was last touched, so that an offer can wait for a quiet moment. */
@Stable
class TouchWatch {
    private var isTouched by mutableStateOf(false)
    private var changes by mutableIntStateOf(0)

    fun onTouch(isDown: Boolean) {
        if (isDown == isTouched) return
        isTouched = isDown
        changes++
    }

    /** Returns once nothing has touched the screen for [millis]; every touch starts the wait again. */
    suspend fun awaitQuiet(millis: Long) {
        while (true) {
            snapshotFlow { isTouched }.first { !it }
            // Counted, because a quick tap is down and up again between two looks.
            val before = changes
            withTimeoutOrNull(millis) { snapshotFlow { changes }.first { it != before } } ?: return
        }
    }
}

/** Only looks: every touch still reaches what is below it. */
fun Modifier.watchTouches(watch: TouchWatch): Modifier =
    pointerInput(watch) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                watch.onTouch(event.changes.any { it.pressed })
            }
        }
    }
