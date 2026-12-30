package com.arduia.expense.ui.splash

import android.view.Window
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat

private data class BarIcons(
    val isStatusDark: Boolean,
    val isNavigationDark: Boolean,
)

private var Window.barIcons: BarIcons
    get() =
        WindowCompat.getInsetsController(this, decorView).run {
            BarIcons(isAppearanceLightStatusBars, isAppearanceLightNavigationBars)
        }
    set(value) {
        WindowCompat.getInsetsController(this, decorView).run {
            isAppearanceLightStatusBars = value.isStatusDark
            isAppearanceLightNavigationBars = value.isNavigationDark
        }
    }

/** Runs [change] and puts the icons of both bars back to what they were before it. */
internal fun Window.keepingBarIcons(change: () -> Unit) {
    val before = barIcons
    change()
    barIcons = before
}

/** White icons in both bars for as long as this is shown, then the earlier ones (REQ-ONB-1 R60). */
@Composable
internal fun WhiteBarIcons() {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window) {
        val before = window.barIcons
        window.barIcons = BarIcons(isStatusDark = false, isNavigationDark = false)
        onDispose { window.barIcons = before }
    }
}
