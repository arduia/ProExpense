package com.arduia.expense.ui.home

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.ProAnchoredCard
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proSelectionTick
import com.arduia.expense.ui.preview.HomeWeekOption
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.theme.ProExpenseTheme

internal val MenuWidth = 300.dp
private val MenuMaxHeight = 280.dp
private val MenuFadeHeight = 24.dp

@Composable
private fun weekTitle(
    offset: Int,
    range: String,
): Pair<String, String?> =
    when (offset) {
        0 -> stringResource(R.string.home_this_week) to range
        -1 -> stringResource(R.string.home_week_last) to range
        else -> range to null
    }

/** R16–R18: the week's name is the button that opens the list of weeks. */
@Composable
internal fun HomeWeekName(
    week: HomeWeekState,
    actions: HomeWeekActions,
    isMenuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Box {
        WeekNameButton(week) { onMenuOpenChange(true) }
        if (isMenuOpen) {
            HomeWeekMenu(
                week = week,
                onPick = { offset ->
                    if (offset != week.weekOffset) haptics.proSelectionTick()
                    onMenuOpenChange(false)
                    actions.onShowWeek(offset)
                },
                onDismiss = { onMenuOpenChange(false) },
            )
        }
    }
}

@Composable
private fun WeekNameButton(
    week: HomeWeekState,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val (title, range) = weekTitle(week.weekOffset, week.rangeLabel)
    val description = stringResource(R.string.home_week_choose, listOfNotNull(title, range).joinToString(", "))
    Row(
        modifier =
            Modifier
                .testTag(WEEK_NAME_TAG)
                .heightIn(min = dimens.touchTargetMin)
                .clip(ProExpenseTheme.shapes.chip)
                .proClickable(onClick = onClick, shape = ProExpenseTheme.shapes.chip)
                .clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Button
                    onClick {
                        onClick()
                        true
                    }
                }.padding(horizontal = dimens.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        TitleAndRange(title, range, ProExpenseTheme.typography.bodySemiBold, Modifier.weight(1f, fill = false))
        ProIcon(
            glyph = ProIconGlyph.ChevronDown,
            contentDescription = null,
            tint = colors.primaryText,
            size = dimens.iconInline,
        )
    }
}

/** A week's name with its dates on the same baseline, where it has both. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TitleAndRange(
    title: String,
    range: String?,
    titleStyle: TextStyle,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space6),
    ) {
        Text(text = title, style = titleStyle, color = colors.onSurface, modifier = Modifier.alignByBaseline())
        if (range != null) {
            Text(
                text = range,
                style = ProExpenseTheme.typography.caption,
                color = colors.onSurfaceMuted,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

@Composable
private fun HomeWeekMenu(
    week: HomeWeekState,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    // Opens with the shown week in view.
    val scroll = rememberScrollState()
    ProAnchoredCard(onDismiss = onDismiss, width = MenuWidth) {
        HomeWeekMenuRows(week, onPick, scroll, Modifier.padding(vertical = dimens.space2))
    }
}

/** The rows of the menu; a long list scrolls and fades at the edge it continues past. */
@Composable
internal fun HomeWeekMenuRows(
    week: HomeWeekState,
    onPick: (Int) -> Unit,
    scroll: ScrollState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .testTag(WEEK_MENU_TAG)
                .heightIn(max = MenuMaxHeight)
                .fadeWhileMore(scroll)
                .verticalScroll(scroll),
    ) {
        week.weeks.forEach { option ->
            WeekMenuRow(option, isShown = option.offset == week.weekOffset) { onPick(option.offset) }
        }
    }
}

private fun Modifier.fadeWhileMore(scroll: ScrollState) =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (scroll.value < scroll.maxValue) {
                drawRect(
                    brush =
                        Brush.verticalGradient(
                            listOf(Color.Black, Color.Transparent),
                            startY = size.height - MenuFadeHeight.toPx(),
                            endY = size.height,
                        ),
                    blendMode = BlendMode.DstIn,
                )
            }
        }

@Composable
private fun WeekMenuRow(
    option: HomeWeekOption,
    isShown: Boolean,
    onClick: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val (title, range) = weekTitle(option.offset, option.rangeLabel)
    val description = listOfNotNull(title, range, option.totalLabel).joinToString(", ")
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = dimens.touchTargetMin)
                .clip(ProExpenseTheme.shapes.buttonSm)
                .background(if (isShown) colors.primaryTint else colors.surface)
                .proClickable(onClick = onClick, shape = ProExpenseTheme.shapes.buttonSm)
                .clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Button
                    onClick {
                        onClick()
                        true
                    }
                }.padding(horizontal = dimens.space10, vertical = dimens.space4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        val titleStyle = if (isShown) typography.bodySemiBold else typography.bodyMedium
        TitleAndRange(title, range, titleStyle, Modifier.weight(1f))
        Text(text = option.totalLabel, style = typography.caption, color = colors.onSurfaceMuted, maxLines = 1)
    }
}
