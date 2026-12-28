package com.arduia.expense.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.arduia.expense.data.StorageState
import com.arduia.expense.data.StorageStatus
import com.arduia.expense.ui.splash.SplashScreen
import com.arduia.expense.ui.splash.rememberIsUpdateShown
import com.arduia.expense.ui.splash.rememberSplashOver
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.koin.compose.koinInject

/**
 * Keeps everything that reads the database, the PIN lock included, away until it is open and updated
 * (REQ-SYNC-3 R35). [app] gets the same start screen to go on with, so its entrance does not play twice, and
 * whether its time is over, so a long update is not followed by a second start screen.
 */
@Composable
fun StartGate(
    storage: StorageStatus = koinInject(),
    app: @Composable (isSplashOver: Boolean, splash: @Composable () -> Unit) -> Unit,
) {
    val state by storage.state.collectAsState()
    val isSplashOver = rememberSplashOver()
    val isOverNow by rememberUpdatedState(isSplashOver)
    val splash =
        remember(storage) {
            movableContentOf {
                val shown by storage.state.collectAsState()
                SplashScreen(isUpdating = rememberIsUpdateShown(shown, isOverNow))
            }
        }
    // The chosen theme is in the database; the start screen looks nearly the same in both.
    if (state == StorageState.Ready) app(isSplashOver, splash) else ProExpenseTheme { splash() }
}
