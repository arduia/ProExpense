package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.domain.HomeLayout
import com.arduia.expense.domain.HomeMainCardChoice
import com.arduia.expense.domain.HomeSection
import com.arduia.expense.domain.HomeShortcut
import com.arduia.expense.ui.design.FilterChip
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSelectRowModel
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.rememberReorderState
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Order and hide Home's sections, and choose what the main card opens on (REQ-HOME-4 R20–R24). */
@Composable
internal fun CustomizeHomeScreen(
    layout: HomeLayout,
    onChange: (HomeLayout) -> Unit,
    onEditShortcuts: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialResetVisible: Boolean = false,
) {
    val draft = rememberHomeLayoutDraft(layout, onChange)
    val reorderState = rememberReorderState()
    var resetVisible by rememberSaveable { mutableStateOf(initialResetVisible) }
    val toggle: (String) -> Unit = { onChange(layout.toggle(HomeSection.valueOf(it))) }
    val shown = draft.layout.sections
    val hidden = draft.layout.hiddenSections
    Box(modifier = modifier.fillMaxSize()) {
        HomeSettingsPage(stringResource(R.string.home_customize), onBack, reorderState) {
            MainCardChoice(layout.mainCard) { onChange(layout.copy(mainCard = it)) }
            HomeSectionBlock(
                title = stringResource(R.string.quick_access_on_home),
                trailing = stringResource(R.string.quick_access_count, shown.size, HomeSection.entries.size),
            ) {
                if (shown.isEmpty()) {
                    OnlyTheMainCard()
                } else {
                    HomeSelectedGroup(
                        rows = shown.map { sectionRow(it, layout.shortcuts, selected = true) },
                        state = reorderState,
                        onToggle = toggle,
                        onMove = { from, to -> draft.drag(draft.layout.moveSection(from, to)) },
                        onFinished = draft::finish,
                        onAction = { onEditShortcuts() },
                    )
                }
            }
            if (hidden.isNotEmpty()) {
                HomeSectionBlock(title = stringResource(R.string.customize_hidden)) {
                    HomeAvailableGroup(hidden.map { sectionRow(it, layout.shortcuts, selected = false) }, toggle)
                }
            }
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ProTextAction(
                    text = stringResource(R.string.customize_reset),
                    onClick = { resetVisible = true },
                    style = ProExpenseTheme.typography.bodySemiBold,
                    color = ProExpenseTheme.colors.primaryText,
                )
            }
        }
        ResetDialog(
            visible = resetVisible,
            onKeep = { resetVisible = false },
            onReset = {
                resetVisible = false
                onChange(HomeLayout())
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MainCardChoice(
    choice: HomeMainCardChoice,
    onChoose: (HomeMainCardChoice) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val line =
        when (choice) {
            HomeMainCardChoice.Automatic -> R.string.customize_card_automatic_line
            HomeMainCardChoice.MyMonth -> R.string.customize_card_month_line
            HomeMainCardChoice.CurrentPlan -> R.string.customize_card_plan_line
        }
    ProCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(stringResource(R.string.customize_card_title), style = typography.bodyMedium, color = colors.onSurface)
            Text(stringResource(line), style = typography.caption, color = colors.onSurfaceMuted)
            FlowRow(
                modifier = Modifier.padding(top = dimens.space10),
                horizontalArrangement = Arrangement.spacedBy(dimens.space8),
                verticalArrangement = Arrangement.spacedBy(dimens.space8),
            ) {
                HomeMainCardChoice.entries.forEach { option ->
                    FilterChip(
                        label = stringResource(option.label()),
                        selected = option == choice,
                        onClick = { onChoose(option) },
                        minHeight = dimens.chipButtonHeight,
                        selectedColor = colors.primary,
                        selectedContentColor = colors.onPrimary,
                    )
                }
            }
        }
    }
}

private fun HomeMainCardChoice.label(): Int =
    when (this) {
        HomeMainCardChoice.Automatic -> R.string.customize_card_automatic
        HomeMainCardChoice.MyMonth -> R.string.home_card_my_month
        HomeMainCardChoice.CurrentPlan -> R.string.customize_card_plan
    }

@Composable
private fun OnlyTheMainCard() {
    ProCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.customize_only_card),
            style = ProExpenseTheme.typography.body,
            color = ProExpenseTheme.colors.onSurfaceMuted,
        )
    }
}

@Composable
private fun sectionRow(
    section: HomeSection,
    shortcuts: List<HomeShortcut>,
    selected: Boolean,
): ProSelectRowModel {
    val (title, line, glyph) =
        when (section) {
            HomeSection.QuickAccess ->
                Triple(
                    stringResource(R.string.customize_quick_title),
                    shortcuts.map { stringResource(ShortcutLook.of(it).label) }.joinToString(", "),
                    ProIconGlyph.More,
                )
            HomeSection.Bills ->
                Triple(
                    stringResource(R.string.home_bills_title),
                    stringResource(
                        if (selected) R.string.customize_bills_line else R.string.customize_bills_hidden_line,
                    ),
                    ProIconGlyph.CatHome,
                )
            HomeSection.Capture ->
                Triple(
                    stringResource(R.string.customize_media_title),
                    stringResource(R.string.customize_media_line),
                    ProIconGlyph.Mic,
                )
            HomeSection.Today ->
                Triple(
                    stringResource(R.string.home_today_section),
                    stringResource(R.string.customize_today_line),
                    ProIconGlyph.Journal,
                )
            HomeSection.Week ->
                Triple(
                    stringResource(R.string.home_this_week),
                    stringResource(R.string.customize_week_line),
                    ProIconGlyph.FeatReports,
                )
        }
    val editLabel = stringResource(R.string.customize_quick_edit)
    return ProSelectRowModel(
        id = section.name,
        title = title,
        line = line,
        glyph = glyph,
        selected = selected,
        state = "",
        toggleLabel = "",
        actionLabel = editLabel.takeIf { selected && section == HomeSection.QuickAccess },
    ).named()
}

@Composable
private fun ResetDialog(
    visible: Boolean,
    onKeep: () -> Unit,
    onReset: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    ProAlertDialog(
        visible = visible,
        icon = ProIconGlyph.Undo,
        iconTint = colors.primary,
        iconBackground = colors.primaryTint,
        title = stringResource(R.string.customize_reset_title),
        body = AnnotatedString(stringResource(R.string.customize_reset_body)),
        confirmLabel = stringResource(R.string.customize_reset_confirm),
        onConfirm = onReset,
        dismissLabel = stringResource(R.string.customize_reset_keep),
        onDismiss = onKeep,
        dismissOnBack = true,
    )
}

/** Three sections on Home in another order, two hidden, and the current plan on the card. */
internal val previewChangedLayout =
    HomeLayout(
        sections = listOf(HomeSection.Today, HomeSection.QuickAccess, HomeSection.Week),
        shortcuts = listOf(HomeShortcut.Split, HomeShortcut.Reports),
        mainCard = HomeMainCardChoice.CurrentPlan,
    )

@Preview(
    name = "Customize Home",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CustomizeHomePreview() {
    ProExpenseTheme { CustomizeHomeScreen(HomeLayout(), {}, {}, {}) }
}

@Preview(
    name = "Customize Home, changed",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CustomizeHomeChangedPreview() {
    ProExpenseTheme { CustomizeHomeScreen(previewChangedLayout, {}, {}, {}) }
}

@Preview(
    name = "Customize Home, reset question",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CustomizeHomeResetPreview() {
    ProExpenseTheme { CustomizeHomeScreen(previewChangedLayout, {}, {}, {}, initialResetVisible = true) }
}
