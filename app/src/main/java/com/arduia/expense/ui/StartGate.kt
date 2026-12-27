package com.arduia.expense.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import com.arduia.expense.data.StorageState
import com.arduia.expense.data.StorageStatus
import com.arduia.expense.ui.splash.SplashScreen
import com.arduia.expense.ui.splash.rememberSplashStatus
import com.arduia.expense.ui.theme.ProExpenseTheme
import org.koin.compose.koinInject

/**
 * Keeps everything that reads the database, the PIN lock included, away until it is open and updated
 * (REQ-SYNC-3 R35). [app] gets the same start screen to go on with, so its entrance does not play twice.
 */
@Composable
fun StartGate(
    storage: StorageStatus = koinInject(),
    app: @Composable (splash: @Composable () -> Unit) -> Unit,
) {
    val state by storage.state.collectAsState()
    val splash =
        remember(storage) {
            movableContentOf {
                val shown by storage.state.collectAsState()
                SplashScreen(status = rememberSplashStatus(shown), onRetry = storage::retry)
            }
        }
    // The chosen theme is in the database; the start screen looks nearly the same in both.
    if (state == StorageState.Ready) app(splash) else ProExpenseTheme { splash() }
}
