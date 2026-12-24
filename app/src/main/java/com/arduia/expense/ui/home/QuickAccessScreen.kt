package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.ui.design.ProSelectRowModel
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastHost
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.rememberReorderState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Choose and sort up to four shortcuts (REQ-HOME-4 R23); every change is saved at once. */
@Composable
internal fun QuickAccessScreen(
    layout: HomeLayout,
    onChange: (HomeLayout) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialMessage: String? = null,
) {
    val draft = rememberHomeLayoutDraft(layout, onChange)
    val reorderState = rememberReorderState()
    val full = stringResource(R.string.shortcut_full)
    var toast by remember { mutableStateOf(initialMessage?.let(::note)) }
    val shown = draft.layout.shortcuts
    val toggle: (String) -> Unit = { id ->
        val shortcut = HomeShortcut.valueOf(id)
        val isFull = shortcut !in layout.shortcuts && !layout.canAddShortcut
        if (isFull) toast = note(full) else onChange(layout.toggle(shortcut))
    }
    Box(modifier = modifier.fillMaxSize()) {
        HomeSettingsPage(stringResource(R.string.customize_quick_title), onBack, reorderState) {
            HomeSectionBlock(
                title = stringResource(R.string.quick_access_on_home),
                trailing = stringResource(R.string.quick_access_count, shown.size, HomeShortcut.entries.size),
            ) {
                HomeSelectedGroup(
                    rows = shown.map { shortcutRow(it, isLast = shown.size == 1, selected = true) },
                    state = reorderState,
                    onToggle = toggle,
                    onMove = { from, to -> draft.drag(draft.layout.moveShortcut(from, to)) },
                    onFinished = draft::finish,
                )
            }
            HomeSectionBlock(title = stringResource(R.string.quick_access_available)) {
                HomeAvailableGroup(
                    rows = draft.layout.availableShortcuts.map { shortcutRow(it, isLast = false, selected = false) },
                    onToggle = toggle,
                )
            }
        }
        ProToastHost(toast = toast, onDismiss = { toast = null })
    }
}

private fun note(text: String) = ProToastData(ProToastKind.Note, text)

/** The last shortcut stays: its check is pale and does nothing, and the line says why. */
@Composable
internal fun shortcutRow(
    shortcut: HomeShortcut,
    isLast: Boolean,
    selected: Boolean,
): ProSelectRowModel {
    val look = ShortcutLook.of(shortcut)
    return ProSelectRowModel(
        id = shortcut.name,
        title = stringResource(look.label),
        line = stringResource(if (isLast) R.string.quick_access_keep_one else look.line),
        glyph = look.glyph,
        selected = selected,
        state = "",
        toggleLabel = "",
        toggleEnabled = !isLast,
    ).named()
}

@Preview(
    name = "Quick access",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun QuickAccessScreenPreview() {
    ProExpenseTheme { QuickAccessScreen(HomeLayout(), onChange = {}, onBack = {}) }
}

@Preview(
    name = "Quick access, a fifth tapped",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun QuickAccessScreenFullPreview() {
    ProExpenseTheme {
        QuickAccessScreen(HomeLayout(), {}, {}, initialMessage = stringResource(R.string.shortcut_full))
    }
}

@Preview(
    name = "Quick access, one left",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun QuickAccessScreenOnePreview() {
    ProExpenseTheme {
        QuickAccessScreen(HomeLayout(shortcuts = listOf(HomeShortcut.Reports)), onChange = {}, onBack = {})
    }
}
