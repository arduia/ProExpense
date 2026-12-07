package com.arduia.expense.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.ProWeekStepperHeader
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.design.proSelectableLongClickable
import com.arduia.expense.ui.preview.HomeDayPaceState
import com.arduia.expense.ui.preview.HomeWeekDay
import com.arduia.expense.ui.preview.HomeWeekState
import com.arduia.expense.ui.preview.HomeWhyState
import com.arduia.expense.ui.preview.previewHomeWeek
import com.arduia.expense.ui.preview.previewHomeWeekOldestEmpty
import com.arduia.expense.ui.preview.previewHomeWeekPast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import kotlinx.coroutines.delay
import kotlin.math.abs

// Bar geometry follows the canvas: 64dp bar track, bars 60% of the cell up to 22dp wide.
private val BarTrackHeight = 64.dp
private val BarMaxWidth = 22.dp
private val BarStubHeight = 4.dp
private val BarMinHeight = 6.dp
private val PaceBarHeight = 6.dp
private const val BAR_WIDTH_FRACTION = 0.6f
private const val BAR_REST_ALPHA = 0.45f
private const val DAYS_IN_WEEK = 7

// Q12: the value bubble waits this long, so a quick tap only selects.
private const val HOLD_LABEL_DELAY_MILLIS = 120L

/** The week card's actions beyond picking a day (REQ-HOME-2 R13–R17). Indexes are cells of the shown week. */
@Immutable
data class HomeWeekActions(
    val onStepDay: (direction: Int) -> Unit = {},
    val onShiftWeek: (delta: Int) -> Unit = {},
    val onBackToThisWeek: () -> Unit = {},
    val onAddForDay: (index: Int) -> Unit = {},
    val onOpenDay: (index: Int) -> Unit = {},
)

/** Home's hoisted week selection (REQ-HOME-2 R17): the selected cell of the shown week and the card's actions. */
@Immutable
data class HomeWeekControl(
    val selectedIndex: Int,
    val onSelectDay: (Int) -> Unit,
    val actions: HomeWeekActions,
)

/**
 * REQ-HOME-2 R5–R8, R13–R21: the shown week's bars with the selected day's value label, the week
 * stepper, the selected day's caption (a button into Journal), its pace line and, for a day over
 * pace, the "why" callout. Swipe on the bars moves the selection a day; a long-press adds for that
 * day. Days after today are shown but are inert.
 */
@Composable
internal fun HomeWeekCard(
    week: HomeWeekState,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit,
    whyExpanded: Boolean,
    onToggleWhy: () -> Unit,
    modifier: Modifier = Modifier,
    actions: HomeWeekActions = HomeWeekActions(),
    previewPressedIndex: Int? = null,
) {
    val dimens = ProExpenseTheme.dimensions
    val selected = week.days.getOrNull(selectedIndex) ?: return

    ProCard(modifier = modifier.fillMaxWidth(), padding = dimens.space12) {
        Column {
            HomeWeekHeader(
                week = week,
                actions = actions,
                modifier = Modifier.padding(horizontal = dimens.space2),
            )
            HomeWeekBars(
                week = week,
                selectedIndex = selectedIndex,
                onSelectDay = onSelectDay,
                actions = actions,
                previewPressedIndex = previewPressedIndex,
            )
            HorizontalDivider(
                color = ProExpenseTheme.colors.lineSoft,
                modifier = Modifier.padding(top = dimens.space8, start = dimens.space2, end = dimens.space2),
            )
            HomeDaySummary(
                day = selected,
                whyExpanded = whyExpanded,
                onToggleWhy = onToggleWhy,
                onOpenDay = { actions.onOpenDay(selectedIndex) },
                modifier = Modifier.padding(start = dimens.space2, end = dimens.space2),
            )
        }
    }
}

/** R14: ‹ label › on the start; on past weeks a This week pill, then the week total, at the end. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeWeekHeader(
    week: HomeWeekState,
    actions: HomeWeekActions,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val isPastWeek = week.weekOffset < 0
    val thisWeek = stringResource(R.string.home_this_week)
    // FlowRow: at large text or on a narrow phone the pill and total wrap under the stepper.
    FlowRow(modifier = modifier.fillMaxWidth()) {
        ProWeekStepperHeader(
            label = if (isPastWeek) week.rangeLabel else thisWeek,
            previousContentDescription = stringResource(R.string.home_week_previous),
            nextContentDescription = stringResource(R.string.home_week_next),
            onPrevious = { actions.onShiftWeek(-1) },
            onNext = { actions.onShiftWeek(1) },
            canGoPrevious = week.canGoPrevious,
            canGoNext = isPastWeek,
            fillLabel = false,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
        Row(
            modifier = Modifier.weight(1f).heightIn(min = dimens.touchTargetMin).align(Alignment.CenterVertically),
            horizontalArrangement = Arrangement.spacedBy(dimens.space8, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isPastWeek) {
                Text(
                    text = thisWeek,
                    style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                    modifier =
                        Modifier
                            // 48dp touch target around the pill; the pill and its ripple keep their size.
                            .minimumInteractiveComponentSize()
                            .clip(ProExpenseTheme.shapes.chip)
                            .background(colors.primaryTint)
                            .proClickable(
                                onClick = actions.onBackToThisWeek,
                                shape = ProExpenseTheme.shapes.chip,
                                role = Role.Button,
                            ).padding(horizontal = dimens.space12, vertical = dimens.space8),
                )
            }
            Text(text = week.weekTotalLabel, style = typography.caption, color = colors.onSurfaceMuted)
        }
    }
}

/** R13, R16, R18–R21: the seven day cells, the value label above them and the swipe between days. */
@Composable
private fun HomeWeekBars(
    week: HomeWeekState,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit,
    actions: HomeWeekActions,
    previewPressedIndex: Int?,
) {
    val dimens = ProExpenseTheme.dimensions
    val motion = ProExpenseTheme.motion
    val haptics = LocalHapticFeedback.current
    val reduceMotion = rememberProReduceMotion()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var heldIndex by remember(week.weekOffset) { mutableStateOf(previewPressedIndex) }
    // R19: bars grow from the baseline when the card appears and whenever the shown week changes.
    val growth = remember(week.weekOffset) { Animatable(initialBarGrowth(reduceMotion)) }
    LaunchedEffect(growth) {
        growth.animateTo(1f, tween(motion.screenDurationMillis, easing = motion.standardEasing))
    }
    val step: (Int) -> Unit = { direction ->
        if (week.canStep(selectedIndex, direction)) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            actions.onStepDay(direction)
        }
    }
    val stepActions = rememberStepActions(week, selectedIndex, step)

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = dimens.space6)
                .daySwipe(isRtl = isRtl, threshold = dimens.space24, onStep = step),
    ) {
        val label = heldIndex?.let { week.days.getOrNull(it) }
        HomeWeekValueLabel(
            labels = (label ?: week.days[selectedIndex]).valueLabels,
            index = heldIndex ?: selectedIndex,
            bubble = label?.let { stringResource(R.string.home_week_hold_to_add, it.totalLabel) },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimens.space4),
        ) {
            week.days.forEachIndexed { index, day ->
                HomeWeekBar(
                    day = day,
                    selected = index == selectedIndex,
                    highlighted = index == selectedIndex || index == heldIndex,
                    growth = growth.value,
                    reduceMotion = reduceMotion,
                    onClick = {
                        if (index != selectedIndex) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectDay(index)
                    },
                    onLongClick = {
                        heldIndex = null
                        actions.onAddForDay(index)
                    },
                    onHeld = { held -> heldIndex = if (held) index else heldIndex.takeUnless { it == index } },
                    stepActions = stepActions,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** R13: one day step per horizontal drag past [threshold]; a drag toward the start side steps back. */
@Composable
private fun Modifier.daySwipe(
    isRtl: Boolean,
    threshold: Dp,
    onStep: (Int) -> Unit,
): Modifier {
    val currentStep by rememberUpdatedState(onStep)
    val thresholdPx = with(LocalDensity.current) { threshold.toPx() }
    return pointerInput(isRtl) {
        var travelled = 0f
        var stepped = false
        detectHorizontalDragGestures(
            onDragStart = {
                travelled = 0f
                stepped = false
            },
        ) { change, dragAmount ->
            travelled += dragAmount
            if (!stepped && abs(travelled) > thresholdPx) {
                stepped = true
                val towardStart = if (isRtl) travelled > 0f else travelled < 0f
                currentStep(if (towardStart) -1 else 1)
            }
            change.consume()
        }
    }
}

/** R21: "Previous day" / "Next day" accessibility actions, offered only where a step can land. */
@Composable
private fun rememberStepActions(
    week: HomeWeekState,
    selectedIndex: Int,
    step: (Int) -> Unit,
): List<CustomAccessibilityAction> {
    val previous = stringResource(R.string.home_week_previous_day)
    val next = stringResource(R.string.home_week_next_day)
    return listOfNotNull(
        CustomAccessibilityAction(previous) { step(-1).let { true } }.takeIf { week.canStep(selectedIndex, -1) },
        CustomAccessibilityAction(next) { step(1).let { true } }.takeIf { week.canStep(selectedIndex, 1) },
    )
}

/**
 * R18: one label above the bars — the selected day's value, or the held day's bubble. It is centred
 * over its cell, moved inward to stay inside the card, and shortened (full → whole units → short
 * form) when it is wider than the cell. The row is as tall as the label, so it grows with the font.
 */
@Composable
private fun HomeWeekValueLabel(
    labels: List<String>,
    index: Int,
    bubble: String?,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val style = ProExpenseTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold)
    val measurer = rememberTextMeasurer()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gapPx = with(LocalDensity.current) { dimens.space4.roundToPx() }
        val widthPx = constraints.maxWidth
        val cellPx = (widthPx - gapPx * (DAYS_IN_WEEK - 1)) / DAYS_IN_WEEK
        val value =
            remember(labels, cellPx, style) {
                labels.firstOrNull { measurer.measure(it, style).size.width <= cellPx } ?: labels.lastOrNull()
            }
        Layout(
            content = {
                // The selected bar already announces its value; read it once.
                Text(
                    text = value ?: " ",
                    style = style,
                    color = colors.primaryText,
                    maxLines = 1,
                    modifier = Modifier.clearAndSetSemantics {},
                )
                if (bubble != null) {
                    Text(
                        text = bubble,
                        style = style,
                        color = colors.surface,
                        modifier =
                            Modifier
                                .background(colors.onSurface, ProExpenseTheme.shapes.card)
                                .padding(horizontal = dimens.space8, vertical = dimens.space4),
                    )
                }
            },
        ) { measurables, constraints ->
            val labelPlaceable = measurables[0].measure(constraints.copy(minWidth = 0))
            val bubblePlaceable = measurables.getOrNull(1)?.measure(constraints.copy(minWidth = 0))
            val start = index * (cellPx + gapPx) + cellPx / 2
            val center = if (isRtl) widthPx - start else start

            fun xFor(width: Int) = (center - width / 2).coerceIn(0, (widthPx - width).coerceAtLeast(0))
            layout(widthPx, labelPlaceable.height) {
                if (bubblePlaceable != null) {
                    // Drawn over the header while a finger is down — transient, by design (F3).
                    bubblePlaceable.place(xFor(bubblePlaceable.width), labelPlaceable.height - bubblePlaceable.height)
                } else if (value != null) {
                    labelPlaceable.place(xFor(labelPlaceable.width), 0)
                }
            }
        }
    }
}

@Composable
private fun HomeWeekBar(
    day: HomeWeekDay,
    selected: Boolean,
    highlighted: Boolean,
    growth: Float,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onHeld: (Boolean) -> Unit,
    stepActions: List<CustomAccessibilityAction>,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val cellShape = ProExpenseTheme.shapes.chip
    val selectedLetterStyle = typography.captionMedium.copy(fontWeight = FontWeight.SemiBold)
    val description =
        if (day.isFuture) {
            day.caption
        } else {
            stringResource(R.string.home_week_bar_description, day.caption, day.totalLabel)
        }
    val interactionSource = remember { MutableInteractionSource() }
    ReportHold(interactionSource, onHeld)
    val tintSpec = tween<Color>(if (reduceMotion) 0 else ProExpenseTheme.motion.fadeDurationMillis)
    val cellColor by animateColorAsState(if (selected) colors.primaryTint else colors.surface, tintSpec)
    val hasSpend = day.totalCents > 0L
    val barColor by animateColorAsState(
        when {
            !hasSpend -> colors.lineStrong
            highlighted -> colors.primary
            else -> colors.primarySoft.copy(alpha = BAR_REST_ALPHA)
        },
        tintSpec,
    )

    Column(
        modifier =
            modifier
                .clip(cellShape)
                .background(cellColor)
                .proSelectableLongClickable(
                    selected = selected,
                    onClick = onClick,
                    onLongClick = onLongClick,
                    onLongClickLabel = stringResource(R.string.home_week_add_on_day, day.caption),
                    interactionSource = interactionSource,
                    enabled = !day.isFuture,
                ).clearAndSetSemantics {
                    contentDescription = description
                    if (!day.isFuture) customActions = stepActions
                }.padding(top = dimens.space6, bottom = dimens.space4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        val barHeight =
            if (hasSpend) (BarTrackHeight * day.barFraction * growth).coerceAtLeast(BarMinHeight) else BarStubHeight
        HomeWeekBarTrack(height = barHeight, color = barColor)
        Text(
            text = day.letter,
            style = if (selected) selectedLetterStyle else typography.caption,
            color = if (selected) colors.onPrimaryTint else colors.onSurfaceMuted,
        )
    }
}

/** R18: reports a hold after [HOLD_LABEL_DELAY_MILLIS] of pressing, and its release. */
@Composable
private fun ReportHold(
    interactionSource: MutableInteractionSource,
    onHeld: (Boolean) -> Unit,
) {
    val pressed by interactionSource.collectIsPressedAsState()
    // Only a bar that reported a hold reports its release, so its first run cannot clear another
    // day's label.
    var reportedHeld by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (pressed) {
            delay(HOLD_LABEL_DELAY_MILLIS)
            reportedHeld = true
            onHeld(true)
        } else if (reportedHeld) {
            reportedHeld = false
            onHeld(false)
        }
    }
}

/** The bar inside its 64dp track, bottom-aligned, 60% of the cell up to [BarMaxWidth] wide. */
@Composable
private fun HomeWeekBarTrack(
    height: Dp,
    color: Color,
) {
    val shape = ProExpenseTheme.shapes.chip
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().height(BarTrackHeight),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier =
                Modifier
                    .width(minOf(maxWidth * BAR_WIDTH_FRACTION, BarMaxWidth))
                    .height(height)
                    .clip(shape)
                    .background(color),
        )
    }
}

/** R19: bars start at the baseline and grow; with reduce motion they start at full height. */
internal fun initialBarGrowth(reduceMotion: Boolean): Float = if (reduceMotion) 1f else 0f

/** Whether a step of [direction] from [index] lands on a selectable day (R13, R14). */
private fun HomeWeekState.canStep(
    index: Int,
    direction: Int,
): Boolean {
    val target = index + direction
    return when {
        target < 0 -> canGoPrevious
        target >= days.size -> weekOffset < 0
        else -> !days[target].isFuture
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeDaySummary(
    day: HomeWeekDay,
    whyExpanded: Boolean,
    onToggleWhy: () -> Unit,
    onOpenDay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val count = day.entries.size
    val openLabel = stringResource(R.string.home_week_open_in_journal, day.caption)

    Column(modifier = modifier.fillMaxWidth()) {
        // FlowRow: at large text the total moves under the date instead of colliding with it.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // R17: the date is a button into Journal on that day.
            Row(
                modifier =
                    Modifier
                        .padding(end = dimens.space8)
                        .heightIn(min = dimens.touchTargetMin)
                        .proClickable(onClick = onOpenDay, shape = ProExpenseTheme.shapes.chip, role = Role.Button)
                        .clearAndSetSemantics { contentDescription = openLabel },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space2),
            ) {
                Text(
                    text = day.caption,
                    style = typography.captionMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryText,
                )
                ProIcon(
                    glyph = ProIconGlyph.ChevronRight,
                    contentDescription = null,
                    tint = colors.primaryText,
                    size = dimens.iconInline,
                )
            }
            Text(
                text =
                    stringResource(
                        R.string.home_day_total_entries,
                        day.totalLabel,
                        pluralStringResource(R.plurals.home_entries, count, count),
                    ),
                style = typography.caption,
                color = colors.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
        day.pace?.let { pace ->
            HomePaceLine(
                pace = pace,
                why = day.why,
                whyExpanded = whyExpanded,
                onToggleWhy = onToggleWhy,
            )
        }
    }
}

@Composable
private fun HomePaceLine(
    pace: HomeDayPaceState,
    why: HomeWhyState?,
    whyExpanded: Boolean,
    onToggleWhy: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val ink = if (pace.isOver) colors.warning else colors.success
    val fill = if (pace.isOver) colors.highlight else colors.success
    val track = if (pace.isOver) colors.highlightTint else colors.successTint

    PaceBar(fraction = pace.barFraction, fill = fill, track = track)
    // The 48dp "Why?" target already spaces the line from the bar; without it, add the gap.
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = if (why == null) dimens.space8 else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space6),
    ) {
        ProIcon(
            glyph = if (pace.isOver) ProIconGlyph.Warning else ProIconGlyph.Check,
            contentDescription = null,
            tint = ink,
            size = dimens.iconTag,
        )
        Text(
            text =
                if (pace.isOver) {
                    stringResource(R.string.home_pace_over, pace.overLabel.orEmpty(), pace.safeLabel)
                } else {
                    stringResource(R.string.home_pace_on, pace.safeLabel)
                },
            style = typography.caption,
            color = ink,
            modifier = Modifier.weight(1f),
        )
        if (why != null) {
            ProTextAction(
                text = stringResource(if (whyExpanded) R.string.home_why_hide else R.string.home_why_show),
                onClick = onToggleWhy,
                style = typography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primaryText,
            )
        }
    }
    if (why != null && whyExpanded) {
        Text(
            text = whyText(why),
            style = typography.caption,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun PaceBar(
    fraction: Float,
    fill: Color,
    track: Color,
) {
    val dimens = ProExpenseTheme.dimensions
    Box(
        modifier =
            Modifier
                .padding(top = dimens.space8)
                .fillMaxWidth()
                .height(PaceBarHeight)
                .clip(ProExpenseTheme.shapes.chip)
                .background(track),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(fill),
        )
    }
}

@Composable
private fun whyText(why: HomeWhyState) =
    buildAnnotatedString {
        val template =
            stringResource(
                if (why.isToday) R.string.home_why_callout_today else R.string.home_why_callout_day,
                why.name,
                AMOUNT_TOKEN,
                why.percent,
            )
        val at = template.indexOf(AMOUNT_TOKEN)
        if (at < 0) {
            append(template)
        } else {
            append(template.substring(0, at))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(why.amountLabel) }
            append(template.substring(at + AMOUNT_TOKEN.length))
        }
    }

private const val AMOUNT_TOKEN = "\u0000"

@Composable
private fun HomeWeekCardPreviewHost(
    week: HomeWeekState,
    selectedIndex: Int,
    whyExpanded: Boolean = false,
    pressedIndex: Int? = null,
) {
    ProExpenseTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            HomeWeekCard(
                week = week,
                selectedIndex = selectedIndex,
                onSelectDay = {},
                whyExpanded = whyExpanded,
                onToggleWhy = {},
                previewPressedIndex = pressedIndex,
            )
        }
    }
}

@Preview(
    name = "Week card — this week, over pace, why open",
    showBackground = true,
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
)
@Composable
private fun HomeWeekCardPreview() {
    HomeWeekCardPreviewHost(previewHomeWeek, previewHomeWeek.todayIndex, whyExpanded = true)
}

@Preview(name = "Week card — this week, on pace", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeWeekCardOnPacePreview() {
    HomeWeekCardPreviewHost(previewHomeWeek, selectedIndex = 1)
}

@Preview(name = "Week card — holding a day", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeWeekCardHeldPreview() {
    HomeWeekCardPreviewHost(previewHomeWeek, previewHomeWeek.todayIndex, pressedIndex = 1)
}

@Preview(name = "Week card — past week", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeWeekCardPastPreview() {
    HomeWeekCardPreviewHost(previewHomeWeekPast, selectedIndex = 2)
}

@Preview(name = "Week card — oldest week, empty", showBackground = true, widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeWeekCardOldestEmptyPreview() {
    HomeWeekCardPreviewHost(previewHomeWeekOldestEmpty, selectedIndex = 6)
}

@Preview(
    name = "Week card — past week, 200% font",
    showBackground = true,
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    fontScale = 2f,
)
@Composable
private fun HomeWeekCardLargeFontPreview() {
    HomeWeekCardPreviewHost(previewHomeWeekPast, selectedIndex = 2)
}
