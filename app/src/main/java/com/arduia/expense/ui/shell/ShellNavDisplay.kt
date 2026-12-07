package com.arduia.expense.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.popTransition
import com.arduia.expense.ui.theme.pushTransition
import com.arduia.expense.ui.theme.rememberProReduceMotion

/**
 * The app shell's Navigation 3 display (TD-UI-2): one back stack, one push/pop motion for every
 * screen (REQ-UI-2 R4), predictive back included, a fade when the system turns animations off
 * (R6), and an opaque paper backdrop under each entry (R9). Back at the root is left to the root
 * entry's own handler (tabs → Home → exit).
 */
@Composable
fun ShellNavDisplay(
    backStack: ShellBackStack,
    modifier: Modifier = Modifier,
    content: @Composable (ShellRoute) -> Unit,
) {
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    NavDisplay(
        backStack = backStack.entries,
        modifier = modifier,
        onBack = { backStack.pop() },
        transitionSpec = { motion.pushTransition(reduceMotion, rtl) },
        popTransitionSpec = { motion.popTransition(reduceMotion, rtl) },
        predictivePopTransitionSpec = { motion.popTransition(reduceMotion, rtl) },
        entryProvider = { route ->
            NavEntry(key = route, contentKey = route.id) {
                // R9 backstop: every entry is opaque, so a transition never shows the window behind.
                Box(Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper)) { content(it) }
            }
        },
    )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ShellNavDisplayRootPreview() {
    ProExpenseTheme {
        ShellNavDisplay(backStack = remember { ShellBackStack() }) { route -> PreviewRouteContent(route) }
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ShellNavDisplayPushedPreview() {
    ProExpenseTheme {
        ShellNavDisplay(backStack = remember { ShellBackStack(listOf(ShellRoute.Reports)) }) { route ->
            PreviewRouteContent(route)
        }
    }
}

@Composable
private fun PreviewRouteContent(route: ShellRoute) {
    Box(
        modifier = Modifier.fillMaxSize().background(ProExpenseTheme.colors.paper),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = route.id, style = ProExpenseTheme.typography.navAction, color = ProExpenseTheme.colors.onSurface)
    }
}
