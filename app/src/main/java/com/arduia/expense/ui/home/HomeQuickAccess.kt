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
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProShortcut
import com.arduia.expense.ui.design.ProShortcutPills
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** How a shortcut looks on Home and on the Quick access screen. */
internal enum class ShortcutLook(
    val shortcut: HomeShortcut,
    val glyph: ProIconGlyph,
    @StringRes val label: Int,
    @StringRes val line: Int,
) {
    Reports(
        HomeShortcut.Reports,
        ProIconGlyph.FeatReports,
        R.string.quick_access_reports,
        R.string.shortcut_reports_line,
    ),
    Debt(HomeShortcut.Debt, ProIconGlyph.FeatDebt, R.string.quick_access_debt, R.string.shortcut_debt_line),
    Split(HomeShortcut.Split, ProIconGlyph.FeatSplit, R.string.quick_access_split, R.string.shortcut_split_line),
    Plans(HomeShortcut.Events, ProIconGlyph.FeatEvents, R.string.quick_access_events, R.string.shortcut_plans_line),
    RecordLoan(
        HomeShortcut.RecordLoan,
        ProIconGlyph.ArrowOut,
        R.string.shortcut_record_loan,
        R.string.shortcut_record_loan_line,
    ),
    Categories(
        HomeShortcut.Categories,
        ProIconGlyph.Tag,
        R.string.shortcut_categories,
        R.string.shortcut_categories_line,
    ),
    Search(
        HomeShortcut.SearchJournal,
        ProIconGlyph.Journal,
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
    showDebtDot: Boolean,
    actions: HomePageActions,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val debtAttention = stringResource(R.string.home_debt_attention)
    HomeSectionBlock(title = stringResource(R.string.quick_access_section), modifier = modifier) {
        ProShortcutPills(
            shortcuts =
                shortcuts.map {
                    val look = ShortcutLook.of(it)
                    ProShortcut(
                        id = it.name,
                        label = stringResource(look.label),
                        glyph = look.glyph,
                        attention = debtAttention.takeIf { _ -> showDebtDot && it == HomeShortcut.Debt },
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

@Preview(name = "Quick access, debt dot", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HomeQuickAccessPreview() {
    ProExpenseTheme { HomeQuickAccess(HomeLayout.standardShortcuts, true, object : HomePageActions {}) }
}
