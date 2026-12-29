package com.arduia.expense.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

@Composable
fun rememberProReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { isReduceMotionOn(context) }
}

fun isReduceMotionOn(context: Context): Boolean =
    runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }.getOrDefault(false)

/** True in a right-to-left layout, so horizontal screen motion mirrors (REQ-UI-2 R4). */
@Composable
fun rememberProRtl(): Boolean = LocalLayoutDirection.current == LayoutDirection.Rtl
