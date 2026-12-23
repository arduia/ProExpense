package com.arduia.expense.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProReorderLabels
import com.arduia.expense.ui.design.ProSelectRow
import com.arduia.expense.ui.design.ProSelectRowModel
import com.arduia.expense.ui.design.ProSelectRowOrder
import com.arduia.expense.ui.design.ReorderState
import com.arduia.expense.ui.design.rememberReorderState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** The page shape Customize Home and Quick access share. */
@Composable
internal fun HomeSettingsPage(
    title: String,
    onBack: () -> Unit,
    reorderState: ReorderState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(ProExpenseTheme.colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProFlatHeader(title = title, onBack = onBack)
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState(), enabled = !reorderState.isDragging)
                    .padding(horizontal = dimens.screenPadding)
                    .padding(top = dimens.space14, bottom = dimens.space24),
            verticalArrangement = Arrangement.spacedBy(dimens.space14),
        ) { content() }
    }
}

/**
 * The layout being edited. A drag changes only this draft; letting go saves it, and leaving before that
 * keeps what was saved (REQ-HOME-4 R21).
 */
internal class HomeLayoutDraft(
    private val saved: HomeLayout,
    private val onChange: (HomeLayout) -> Unit,
) {
    var layout by mutableStateOf(saved)
        private set

    fun drag(next: HomeLayout) {
        layout = next
    }

    fun finish(committed: Boolean) {
        if (committed) onChange(layout) else layout = saved
    }
}

@Composable
internal fun rememberHomeLayoutDraft(
    layout: HomeLayout,
    onChange: (HomeLayout) -> Unit,
): HomeLayoutDraft = remember(layout) { HomeLayoutDraft(layout, onChange) }

/** Rows that are on Home, in one card, sorted by dragging or by TalkBack's Move actions. */
@Composable
internal fun HomeSelectedGroup(
    rows: List<ProSelectRowModel>,
    state: ReorderState,
    onToggle: (String) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onFinished: (committed: Boolean) -> Unit,
    onAction: (String) -> Unit = {},
) {
    val labels =
        ProReorderLabels(
            up = stringResource(R.string.quick_access_move_up),
            down = stringResource(R.string.quick_access_move_down),
            top = stringResource(R.string.quick_access_move_top),
        )
    val onHome = stringResource(R.string.quick_access_state_on)
    ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp, clipContent = !state.isDragging) {
        Column {
            rows.forEachIndexed { index, row ->
                val place = stringResource(R.string.quick_access_position, onHome, index + 1, rows.size)
                key(row.id) {
                    ProSelectRow(
                        model = row.copy(state = place),
                        onToggle = { onToggle(row.id) },
                        showDivider = index < rows.lastIndex,
                        order = ProSelectRowOrder(state, index, rows.size, labels, onMove, onFinished),
                        onAction = { onAction(row.id) },
                    )
                }
            }
        }
    }
}

/** Rows that can be added back; they have no order. */
@Composable
internal fun HomeAvailableGroup(
    rows: List<ProSelectRowModel>,
    onToggle: (String) -> Unit,
) {
    ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        Column {
            rows.forEachIndexed { index, row ->
                key(row.id) {
                    ProSelectRow(row, onToggle = { onToggle(row.id) }, showDivider = index < rows.lastIndex)
                }
            }
        }
    }
}

/** Spoken state and toggle name are the same on both screens. */
@Composable
internal fun ProSelectRowModel.named(): ProSelectRowModel {
    val action = if (selected) R.string.quick_access_hide_action else R.string.quick_access_add_action
    return copy(
        state = stringResource(if (selected) R.string.quick_access_state_on else R.string.quick_access_state_off),
        toggleLabel = stringResource(action, title),
    )
}

@Preview(name = "Select groups", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HomeSelectGroupsPreview() {
    val rows = HomeShortcut.entries.map { shortcutRow(it, isLast = false, selected = true) }
    ProExpenseTheme {
        Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space14)) {
            HomeSelectedGroup(rows.take(2), rememberReorderState(), {}, { _, _ -> }, {})
            HomeAvailableGroup(rows.drop(2).map { it.copy(selected = false) }, {})
        }
    }
}
