package com.arduia.expense.ui.home

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.ui.design.ProDuoGlyph
import com.arduia.expense.ui.design.ProShortcut
import com.arduia.expense.ui.design.ProShortcutTiles
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** How a shortcut looks on Home and on the Quick access screen. */
internal enum class ShortcutLook(
    val shortcut: HomeShortcut,
    val glyph: ProDuoGlyph,
    @StringRes val label: Int,
    @StringRes val line: Int,
) {
    Reports(
        HomeShortcut.Reports,
        ProDuoGlyph.Reports,
        R.string.quick_access_reports,
        R.string.shortcut_reports_line,
    ),
    Loan(HomeShortcut.Debt, ProDuoGlyph.Loans, R.string.quick_access_loan, R.string.shortcut_loan_line),
    Split(HomeShortcut.Split, ProDuoGlyph.Split, R.string.quick_access_split, R.string.shortcut_split_line),
    Friends(HomeShortcut.Friends, ProDuoGlyph.Friends, R.string.shortcut_friends, R.string.shortcut_friends_line),
    RecordLoan(
        HomeShortcut.RecordLoan,
        ProDuoGlyph.RecordLoan,
        R.string.shortcut_record_loan,
        R.string.shortcut_record_loan_line,
    ),
    Categories(
        HomeShortcut.Categories,
        ProDuoGlyph.Categories,
        R.string.shortcut_categories,
        R.string.shortcut_categories_line,
    ),
    Search(
        HomeShortcut.SearchJournal,
        ProDuoGlyph.SearchJournal,
        R.string.shortcut_search,
        R.string.shortcut_search_line,
    ),
    ;

    companion object {
        fun of(shortcut: HomeShortcut): ShortcutLook = entries.first { it.shortcut == shortcut }
    }
}

/** Up to four shortcuts; holding one opens Customize Home (REQ-HOME-4 R22, R23). */
@Composable
internal fun HomeQuickAccess(
    shortcuts: List<HomeShortcut>,
    showLoanDot: Boolean,
    actions: HomePageActions,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val loanAttention = stringResource(R.string.home_loan_attention)
    HomeSectionBlock(title = stringResource(R.string.quick_access_section), modifier = modifier) {
        ProShortcutTiles(
            shortcuts =
                shortcuts.map {
                    val look = ShortcutLook.of(it)
                    ProShortcut(
                        id = it.name,
                        label = stringResource(look.label),
                        glyph = look.glyph,
                        attention = loanAttention.takeIf { _ -> showLoanDot && it == HomeShortcut.Debt },
                    )
                },
            onClick = { id -> actions.onShortcut(HomeShortcut.valueOf(id)) },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                actions.onCustomize()
            },
            onLongClickLabel = stringResource(R.string.home_customize),
        )
    }
}

@Preview(name = "Quick access, loan dot", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HomeQuickAccessPreview() {
    ProExpenseTheme { HomeQuickAccess(HomeLayout.standardShortcuts, true, object : HomePageActions {}) }
}
