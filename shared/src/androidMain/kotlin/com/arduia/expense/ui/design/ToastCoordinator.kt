package com.arduia.expense.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot

/**
 * Gives one [ProToastHost] at a time the turn, so only one toast is visible in the app (REQ-UI-5 R7),
 * and knows the bar at the bottom of the screen that a toast must stay above (R10).
 */
@Stable
class ProToastCoordinator {
    private var owner by mutableStateOf<Any?>(null)
    private val floors = mutableStateListOf<ProToastFloor>()

    /** Top of the bar shown last, in root pixels; null when the screen has none. */
    val floorTop: Float? get() = floors.lastOrNull { it.top != null }?.top

    fun take(host: Any) {
        owner = host
    }

    fun release(host: Any) {
        if (owner === host) owner = null
    }

    fun hasTurn(host: Any): Boolean = owner === host

    internal fun add(floor: ProToastFloor) {
        floors += floor
    }

    internal fun remove(floor: ProToastFloor) {
        floors -= floor
    }
}

@Stable
internal class ProToastFloor {
    var top by mutableStateOf<Float?>(null)
}

/** Provided by `ProExpenseTheme`; one per app. */
val LocalProToastCoordinator = compositionLocalOf<ProToastCoordinator?> { null }

/** Marks a bar, keypad or button pinned to the bottom, which a toast then sits above (REQ-UI-5 R10). */
@Composable
fun Modifier.proToastFloor(): Modifier {
    val coordinator = LocalProToastCoordinator.current ?: return this
    val floor = remember(coordinator) { ProToastFloor() }
    DisposableEffect(coordinator, floor) {
        coordinator.add(floor)
        onDispose { coordinator.remove(floor) }
    }
    return onGloballyPositioned { floor.top = it.positionInRoot().y }
}
