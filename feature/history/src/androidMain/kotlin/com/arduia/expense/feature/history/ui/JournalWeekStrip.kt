package com.arduia.expense.feature.history.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.arduia.expense.feature.history.JournalWeek
import com.arduia.expense.feature.history.R
import com.arduia.expense.ui.design.ProHoldBubble
import com.arduia.expense.ui.design.ProHoldReporter
import com.arduia.expense.ui.design.proCardShadow
import com.arduia.expense.ui.design.proSelectableLongClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import java.text.DateFormatSymbols
import java.util.Calendar
import kotlin.math.abs

/**
 * The Journal's date picker card (REQ-HIS-2 R14–R18, US-HIS-8): days spin sideways under a fixed pill and the
 * one in the middle is the date. The dates above follow the spinner at once; the total says "–" until that week
 * has been read. [flat] drops the card's own corners and shadow for the bar that stays at the top.
 */
@Composable
fun JournalWeekStrip(
    week: JournalWeekUi,
    actions: JournalListActions,
    modifier: Modifier = Modifier,
    flat: Boolean = false,
    previewHeldDay: LocalDate? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.weekCard
    val spinner = rememberJournalDaySpinnerState(week.centre)
    var heldDay by remember { mutableStateOf(previewHeldDay) }
    val isDayChosen = spinner.isResting && spinner.centre == week.selectedDay

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .then(
                        if (flat) Modifier else Modifier.proCardShadow(shape).background(colors.surface, shape),
                    ).padding(horizontal = dimens.space8, vertical = dimens.space8),
        ) {
            JournalWeekHeader(week = week, spinner = spinner, actions = actions)
            JournalDaySpinner(
                state = spinner,
                target = week.centre,
                today = week.today,
                pillColor = if (isDayChosen) colors.primary else colors.primaryTint,
                onStop = actions.onDay,
                returns = week.centreReturns,
            ) { day, cellModifier ->
                JournalSpinnerDay(
                    day = day,
                    today = week.today,
                    spinner = spinner,
                    isChosen = isDayChosen && day == week.selectedDay,
                    hasEntries = day in week.daysWithEntries,
                    onClick = { if (day == spinner.centre) actions.onToggleWeek() else actions.onDay(day) },
                    onLongClick = {
                        heldDay = null
                        actions.onHoldDay(day)
                    },
                    onHeld = { held -> heldDay = if (held) day else heldDay.takeUnless { it == day } },
                    modifier = cellModifier,
                )
            }
        }
        heldDay?.let { held ->
            ProHoldBubble(
                text = stringResource(R.string.journal_week_hold_to_add, JournalLabels.date(held, week.today)),
                modifier =
                    Modifier.holdBubblePosition(
                        index = spinner.firstDay.daysUntil(held),
                        isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl,
                        inset = dimens.space8,
                    ),
            )
        }
    }
}

/** Centres the bubble over day cell [index] of the seven in the card, kept inside the card's width. */
private fun Modifier.holdBubblePosition(
    index: Int,
    isRtl: Boolean,
    inset: Dp,
): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minWidth = 0))
        val insetPx = inset.roundToPx()
        val cell = (constraints.maxWidth - 2 * insetPx) / JournalWeek.DAYS_IN_WEEK
        val start = insetPx + index * cell + cell / 2
        val center = if (isRtl) constraints.maxWidth - start else start
        val x = (center - placeable.width / 2).coerceIn(0, (constraints.maxWidth - placeable.width).coerceAtLeast(0))
        layout(constraints.maxWidth, placeable.height) { placeable.place(x, insetPx) }
    }

@Composable
internal fun JournalSpinnerDay(
    day: LocalDate,
    today: LocalDate,
    spinner: JournalDaySpinnerState,
    isChosen: Boolean,
    hasEntries: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onHeld: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val isFuture = day > today
    // Whole steps only: a cell is drawn again when a day passes the middle, not on every frame.
    val stepsAway by remember(day, spinner) {
        derivedStateOf { abs(spinner.centre.daysUntil(day)) }
    }
    val isCentre = stepsAway == 0
    val centreColor = if (isChosen) colors.onPrimary else colors.primaryText
    val description = remember(day, today) { JournalLabels.date(day, today) }
    val entriesLabel = stringResource(R.string.journal_day_has_entries)
    val interactionSource = remember { MutableInteractionSource() }
    ProHoldReporter(interactionSource, onHeld)
    Column(
        modifier =
            modifier
                .padding(horizontal = dimens.space2)
                .heightIn(min = dimens.touchTargetMin)
                .clip(ProExpenseTheme.shapes.chip)
                .proSelectableLongClickable(
                    selected = isChosen,
                    onClick = onClick,
                    onLongClick = onLongClick,
                    onLongClickLabel = stringResource(R.string.journal_week_add_on_day, description),
                    interactionSource = interactionSource,
                    enabled = !isFuture,
                ).semantics {
                    contentDescription = description
                    if (hasEntries) stateDescription = entriesLabel
                }.graphicsLayer {
                    val away = spinner.distanceOf(day).coerceAtMost(JournalWeek.DAYS_BESIDE_CENTRE.toFloat())
                    scaleX = 1f - SHRINK_PER_DAY * away
                    scaleY = scaleX
                }.padding(vertical = dimens.space6)
                .alpha(if (isFuture) FUTURE_ALPHA else 1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = remember(day) { weekdayLetter(day) },
            style = typography.caption,
            color = if (isCentre) centreColor else colors.onSurfaceMuted,
            maxLines = 1,
            softWrap = false,
        )
        SpinnerDayNumber(
            day = day,
            color =
                when {
                    isCentre -> centreColor
                    isFuture || stepsAway >= JournalWeek.DAYS_BESIDE_CENTRE -> colors.onSurfaceMuted
                    else -> colors.onSurface
                },
            distance = { spinner.distanceOf(day) },
        )
        Box(
            Modifier
                .padding(top = dimens.space2)
                .size(EntryDotSize)
                .clip(CircleShape)
                .background(
                    when {
                        !hasEntries -> Color.Transparent
                        isCentre -> centreColor
                        else -> colors.primaryText
                    },
                ),
        )
    }
}

/** Grows toward the middle; [distance] is read while drawing, on every frame of a spin. */
@Composable
private fun SpinnerDayNumber(
    day: LocalDate,
    color: Color,
    distance: () -> Float,
) {
    Text(
        text = day.dayOfMonth.toString(),
        style = ProExpenseTheme.typography.bodySemiBold,
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier =
            Modifier.graphicsLayer {
                scaleX = lerp(CENTRE_DAY_SCALE, 1f, distance().coerceAtMost(1f))
                scaleY = scaleX
            },
    )
}

private val EntryDotSize = 5.dp
private const val SHRINK_PER_DAY = 0.05f
private const val FUTURE_ALPHA = 0.5f

/** The day in the middle is drawn at 18sp, in the room of the 14sp days, so it adds no height. */
private const val CENTRE_DAY_SCALE = 18f / 14f

// DateFormatSymbols is indexed by Calendar.SUNDAY (1) .. Calendar.SATURDAY (7).
private fun weekdayLetter(day: LocalDate): String =
    DateFormatSymbols
        .getInstance()
        .shortWeekdays[day.dayOfWeek.isoDayNumber % JournalWeek.DAYS_IN_WEEK + Calendar.SUNDAY]
        .take(1)
        .uppercase()

private val previewWeek =
    JournalWeekUi(
        weekStart = LocalDate(2026, 5, 18),
        centre = LocalDate(2026, 5, 21),
        today = LocalDate(2026, 5, 21),
        total = "$127.50",
        daysWithEntries = setOf(LocalDate(2026, 5, 19), LocalDate(2026, 5, 21)),
    )

@Composable
private fun PreviewStrip(
    week: JournalWeekUi,
    held: LocalDate? = null,
) {
    ProExpenseTheme {
        JournalWeekStrip(week, JournalListActions(), Modifier.padding(16.dp), previewHeldDay = held)
    }
}

@Preview(name = "Journal week card — whole week", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun JournalWeekStripPreview() = PreviewStrip(previewWeek)

@Preview(name = "Journal week card — one day", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun JournalWeekStripSelectedPreview() =
    PreviewStrip(previewWeek.copy(centre = LocalDate(2026, 5, 19), selectedDay = LocalDate(2026, 5, 19)))

@Preview(name = "Journal week card — being read", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun JournalWeekStripWaitingPreview() = PreviewStrip(previewWeek.copy(centre = LocalDate(2025, 12, 17)))

@Preview(name = "Journal week card — holding a day", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun JournalWeekStripHeldPreview() = PreviewStrip(previewWeek, held = LocalDate(2026, 5, 20))

@Preview(
    name = "Journal week card — one day, 200% font",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    showBackground = true,
    fontScale = 2f,
)
@Composable
private fun JournalWeekStripLargeFontPreview() =
    PreviewStrip(previewWeek.copy(centre = LocalDate(2026, 5, 19), selectedDay = LocalDate(2026, 5, 19)))
