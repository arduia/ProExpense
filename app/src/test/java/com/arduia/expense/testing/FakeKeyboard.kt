package com.arduia.expense.testing

import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.ComposeView
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat

const val FAKE_KEYBOARD_DP = 320

/** Tells the Compose content of this activity that a keyboard of [FAKE_KEYBOARD_DP] is open. */
fun ComponentActivity.openFakeKeyboard() {
    val root = window.decorView
    val px = (FAKE_KEYBOARD_DP * resources.displayMetrics.density).toInt()
    val insets =
        WindowInsetsCompat
            .Builder()
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, px))
            .setVisible(WindowInsetsCompat.Type.ime(), true)
            .build()
    composeViewIn(root)?.let { ViewCompat.dispatchApplyWindowInsets(it, insets) }
}

fun ComponentActivity.drawBehindSystemBars() = WindowCompat.setDecorFitsSystemWindows(window, false)

private fun composeViewIn(view: View): View? =
    when (view) {
        is ComposeView -> view
        is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { composeViewIn(view.getChildAt(it)) }
        else -> null
    }

const val FAKE_STATUS_BAR_DP = 48
const val FAKE_NAVIGATION_BAR_DP = 40

/** Tells the Compose content of this activity how tall the bars of the phone are. */
fun ComponentActivity.showFakeSystemBars() {
    val density = resources.displayMetrics.density
    val top = (FAKE_STATUS_BAR_DP * density).toInt()
    val bottom = (FAKE_NAVIGATION_BAR_DP * density).toInt()
    val insets =
        WindowInsetsCompat
            .Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, top, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, bottom))
            .build()
    composeViewIn(window.decorView)?.let { ViewCompat.dispatchApplyWindowInsets(it, insets) }
}
