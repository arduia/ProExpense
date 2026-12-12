package com.arduia.expense.ui.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** Where a swipe row rests: closed, or with its start (swiped right) or end (swiped left) actions shown. */
enum class ProSwipeRowValue { Closed, StartRevealed, EndRevealed }

enum class ProSwipeActionTone { Primary, Neutral, Danger, Warning }

/** One action a swipe reveals; it is also the row's TalkBack custom action. */
class ProSwipeAction(
    val label: String,
    val glyph: ProIconGlyph,
    val tone: ProSwipeActionTone,
    val onClick: () -> Unit,
)

/** Shared by every swipe row of one screen so only one row is open at a time (REQ-PRD-1 R3a). */
@Stable
class ProSwipeGroupState(
    initialOpenKey: Any? = null,
    initialOpenValue: ProSwipeRowValue = ProSwipeRowValue.Closed,
) {
    var openKey: Any? by mutableStateOf(initialOpenKey)
        private set
    internal var openValue: ProSwipeRowValue by mutableStateOf(initialOpenValue)
        private set

    val isAnyOpen: Boolean get() = openKey != null

    fun closeAll() {
        openKey = null
    }

    internal fun markOpen(
        key: Any,
        value: ProSwipeRowValue,
    ) {
        openKey = key
        openValue = value
    }

    internal fun markClosed(key: Any) {
        if (openKey == key) openKey = null
    }
}

@Composable
fun rememberProSwipeGroupState(): ProSwipeGroupState = remember { ProSwipeGroupState() }
