package com.arduia.expense.ui.design

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion

private val ChartMinDayWidth = 44.dp
private val ChartStubHeight = 2.dp
private val ChartMinBarHeight = 6.dp
internal const val CHART_DAYS = 7
private const val MAX_LABEL_FONT_SCALE = 1.5f

/** One day of the week chart; [amountLabels] longest first, the chart shows the first that fits. */
@Immutable
data class ProWeekBar(
    val letter: String,
    val amountLabels: List<String>,
    val fraction: Float,
    val isFuture: Boolean,
    val description: String,
)

/** REQ-HOME-5 R19: the light tick for a change of day, category or week. */
fun HapticFeedback.proSelectionTick() {
    val type =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackType.SegmentTick
        } else {
            HapticFeedbackType.TextHandleMove
        }
    performHapticFeedback(type)
}

/**
 * REQ-HOME-5 R3, R4, R8–R11, R19–R21: seven thin bars with their amounts. One gesture area: a sideways
 * slide reports the day under the finger through [onActive], lifting or tapping selects through [onSelect],
 * a vertical movement is left to the page, and holding still calls [onHold] where given.
 */
@Composable
fun ProWeekChart(
    bars: List<ProWeekBar>,
    selectedIndex: Int,
    activeIndex: Int?,
    /** [isHeld] is true while the finger rests where it landed, so a hold would add. */
    onActive: (index: Int?, isHeld: Boolean) -> Unit,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    growthKey: Any? = null,
    onHold: ((Int) -> Unit)? = null,
    stepActions: List<CustomAccessibilityAction> = emptyList(),
    holdActionLabel: ((Int) -> String)? = null,
    /** The card padding the chart may use on each side, only as far as 44dp days need. */
    maxBleed: Dp = 0.dp,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val motion = ProExpenseTheme.motion
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val reduceMotion = rememberProReduceMotion()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shown = activeIndex ?: selectedIndex
    val latestBars by rememberUpdatedState(bars)
    val latestShown by rememberUpdatedState(shown)
    val active by rememberUpdatedState(onActive)
    val select by rememberUpdatedState(onSelect)
    val hold by rememberUpdatedState(onHold)
    // R20: bars grow from the baseline when a week appears.
    val growth = remember(growthKey) { Animatable(initialBarGrowth(reduceMotion)) }
    LaunchedEffect(growth) {
        growth.animateTo(1f, tween(motion.screenDurationMillis, easing = motion.standardEasing))
    }

    val pick: (Int) -> Unit = { index ->
        if (index != selectedIndex) haptics.proSelectionTick()
        onSelect(index)
    }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .bleedForTouch(maxBleed)
                .testTag(WEEK_CHART_TAG)
                .pointerInput(isRtl) {
                    awaitEachGesture {
                        readWeekSlide(
                            WeekSlideDays({ latestBars.getOrNull(it)?.isFuture == false }, isRtl, latestShown),
                            WeekSlideCallbacks(
                                onTick = { haptics.proSelectionTick() },
                                onLongPress = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                                onActive = { index, held -> active(index, held) },
                                onSelect = { select(it) },
                                onHold = hold,
                            ),
                        )
                    }
                },
    ) {
        // The baseline sits under the bars, above the weekday letters.
        Column {
            Row(modifier = Modifier.fillMaxWidth()) {
                bars.forEachIndexed { index, bar ->
                    val state =
                        WeekDayState(index == selectedIndex, index == shown, activeIndex != null, growth.value)
                    val custom = dayActions(index, holdActionLabel, onHold) + stepActions
                    val actions = WeekDayActions(onClick = { pick(index) }, custom = custom)
                    WeekDay(bar, state, actions, reduceMotion, Modifier.weight(1f))
                }
            }
            WeekLetters(bars, shown)
        }
    }
}

private class WeekDayState(
    val selected: Boolean,
    val shown: Boolean,
    val sliding: Boolean,
    val growth: Float,
)

private class WeekDayActions(
    val onClick: () -> Unit,
    val custom: List<CustomAccessibilityAction>,
)

private fun dayActions(
    index: Int,
    holdActionLabel: ((Int) -> String)?,
    onHold: ((Int) -> Unit)?,
): List<CustomAccessibilityAction> {
    val label = holdActionLabel?.invoke(index) ?: return emptyList()
    return listOf(
        CustomAccessibilityAction(label) {
            onHold?.invoke(index)
            true
        },
    )
}

/** One day: a button for the screen reader, its amount and its bar. */
@Composable
private fun WeekDay(
    bar: ProWeekBar,
    state: WeekDayState,
    actions: WeekDayActions,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val motion = ProExpenseTheme.motion
    val description = bar.description
    val target = bar.fraction.coerceAtLeast(0f)
    val fraction by animateFloatAsState(
        target,
        if (reduceMotion) snap() else tween(motion.screenDurationMillis, easing = motion.standardEasing),
        label = "weekBar",
    )
    val trackHeight = ProExpenseTheme.dimensions.weekChartHeight
    val height =
        when {
            bar.isFuture -> 0.dp
            target == 0f -> ChartStubHeight
            else -> (trackHeight * fraction * state.growth).coerceAtLeast(ChartMinBarHeight)
        }
    val color =
        when {
            target == 0f -> colors.lineSoft
            state.shown -> colors.chartBarSelected
            state.sliding -> colors.chartBarPale
            else -> colors.chartBar
        }
    Column(
        modifier =
            modifier.clearAndSetSemantics {
                contentDescription = description
                if (!bar.isFuture) {
                    role = Role.Button
                    selected = state.selected
                    onClick {
                        actions.onClick()
                        true
                    }
                    customActions = actions.custom
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WeekBarColumn(bar = bar, selected = state.shown, height = height, color = color)
    }
}

@Composable
private fun WeekLetters(
    bars: List<ProWeekBar>,
    shown: Int,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(modifier = Modifier.fillMaxWidth().padding(top = dimens.space6)) {
        bars.forEachIndexed { index, bar ->
            Box(Modifier.weight(1f).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
                val isShown = index == shown
                Text(
                    text = bar.letter,
                    style =
                        ProExpenseTheme.typography.caption.copy(
                            fontWeight = if (isShown) FontWeight.Bold else FontWeight.Normal,
                        ),
                    color = if (isShown) colors.primaryText else colors.onSurfaceMuted,
                )
            }
        }
    }
}

private fun Modifier.bleedForTouch(maxBleed: Dp) =
    layout { measurable, constraints ->
        val width = constraints.maxWidth
        val missing = (ChartMinDayWidth * CHART_DAYS).roundToPx() - width
        val side = ((missing + 1) / 2).coerceIn(0, maxBleed.roundToPx())
        val wide = width + side * 2
        val placeable = measurable.measure(constraints.copy(minWidth = wide, maxWidth = wide))
        layout(width, placeable.height) { placeable.place(-side, 0) }
    }

/** The amount above its bar, in a 88dp track with the baseline under it. */
@Composable
private fun WeekBarColumn(
    bar: ProWeekBar,
    selected: Boolean,
    height: Dp,
    color: androidx.compose.ui.graphics.Color,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val density = LocalDensity.current
    // R22: the amounts grow to 150% only; the exact figure is above in the headline at full size.
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(MAX_LABEL_FONT_SCALE)),
    ) {
        val style =
            ProExpenseTheme.typography.caption.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        val labelHeight = with(LocalDensity.current) { style.lineHeight.toDp() }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().height(dimens.weekChartHeight + labelHeight + dimens.space4),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val measurer = rememberTextMeasurer()
                val widthPx = constraints.maxWidth
                val label =
                    remember(bar.amountLabels, widthPx, style) {
                        bar.amountLabels.firstOrNull { measurer.measure(it, style).size.width <= widthPx }
                            ?: bar.amountLabels.lastOrNull()
                    }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (label != null && !bar.isFuture) {
                        Text(
                            text = label,
                            style = style,
                            color = if (selected) colors.primaryText else colors.onSurfaceMuted,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(bottom = dimens.space4).heightIn(min = labelHeight),
                        )
                    }
                    Box(
                        Modifier
                            .width(dimens.weekChartBarWidth)
                            .height(height)
                            .clip(ProExpenseTheme.shapes.chip)
                            .background(color),
                    )
                }
            }
            HorizontalDivider(color = colors.lineSoft)
        }
    }
}

const val WEEK_CHART_TAG = "weekChart"

/** R20: bars start at the baseline and grow; with reduce motion they start at full height. */
fun initialBarGrowth(reduceMotion: Boolean): Float = if (reduceMotion) 1f else 0f

@Preview(name = "Week chart — rest and sliding", showBackground = true, widthDp = 380)
@Composable
private fun ProWeekChartPreview() {
    ProExpenseTheme {
        val bars =
            listOf(0.55f, 0.45f, 0.75f, 0.45f, 1f, 0f, 0f).mapIndexed { index, fraction ->
                ProWeekBar("MTWTFSS".substring(index, index + 1), listOf("$22"), fraction, index == 6, "")
            }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ProWeekChart(bars, selectedIndex = 4, activeIndex = null, onActive = { _, _ -> }, onSelect = {})
            ProWeekChart(bars, selectedIndex = 4, activeIndex = 2, onActive = { _, _ -> }, onSelect = {})
        }
    }
}
