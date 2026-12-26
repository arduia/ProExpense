package com.arduia.expense.ui.shell

import androidx.compose.animation.EnterExitState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.ui.LocalNavAnimatedContentScope

/**
 * True once this route rests in place inside [ShellNavDisplay], and from then on. A screen with much to read or
 * draw waits for it, so the work never competes with the way in (REQ-UI-6 R12).
 */
@Composable
internal fun rememberRouteArrived(): Boolean {
    val transition = LocalNavAnimatedContentScope.current.transition
    var isArrived by remember { mutableStateOf(false) }
    if (transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible) {
        isArrived = true
    }
    return isArrived
}
