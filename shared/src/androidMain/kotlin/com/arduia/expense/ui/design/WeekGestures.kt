package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.delay
import kotlin.math.abs

// The hold bubble waits this long, so a quick tap only selects (REQ-HOME-2 Q12).
private const val HOLD_LABEL_DELAY_MILLIS = 120L

/** REQ-UI-3 R1: one step per horizontal drag past [threshold]; a drag toward the start side steps back. */
@Composable
fun Modifier.weekSwipe(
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

/** REQ-UI-3 R2: the "This week" pill; the tap area and its ripple are 48dp tall, the pill keeps its size. */
@Composable
fun ProThisWeekPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Text(
        text = text,
        style = ProExpenseTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
        color = colors.primaryText,
        maxLines = 1,
        softWrap = false,
        modifier =
            modifier
                .heightIn(min = dimens.touchTargetMin)
                .clip(ProExpenseTheme.shapes.chip)
                .proClickable(onClick = onClick, shape = ProExpenseTheme.shapes.chip, role = Role.Button)
                .wrapContentHeight()
                .background(colors.primaryTint, ProExpenseTheme.shapes.chip)
                .padding(horizontal = dimens.space12, vertical = dimens.space8),
    )
}

/** REQ-UI-3 R3: the dark bubble shown over a day while it is held. */
@Composable
fun ProHoldBubble(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Text(
        text = text,
        style = ProExpenseTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
        color = colors.surface,
        modifier =
            modifier
                .background(colors.onSurface, ProExpenseTheme.shapes.card)
                .padding(horizontal = dimens.space8, vertical = dimens.space4),
    )
}

/** REQ-UI-3 R5: the selected day's date as a button ("Thu · May 21 ›"); [openLabel] is its spoken label. */
@Composable
fun ProDayCaptionRow(
    caption: String,
    openLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            modifier
                .heightIn(min = dimens.touchTargetMin)
                .proClickable(onClick = onClick, shape = ProExpenseTheme.shapes.chip, role = Role.Button)
                .clearAndSetSemantics { contentDescription = openLabel },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space2),
    ) {
        Text(
            text = caption,
            style = ProExpenseTheme.typography.captionMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.primaryText,
        )
        ProIcon(
            glyph = ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = colors.primaryText,
            size = dimens.iconInline,
        )
    }
}

/** Reports a hold after a short press and its release through [onHeld]; only a reported hold reports release. */
@Composable
fun ProHoldReporter(
    interactionSource: MutableInteractionSource,
    onHeld: (Boolean) -> Unit,
) {
    val pressed by interactionSource.collectIsPressedAsState()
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

@Preview(name = "Week gestures — pill, bubble, caption row", showBackground = true)
@Composable
private fun WeekGesturesPreview() {
    ProExpenseTheme {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProThisWeekPill(text = "This week", onClick = {})
            ProHoldBubble(text = "Hold to add · Wed, May 20")
            ProDayCaptionRow(caption = "Thu · May 21", openLabel = "Open May 21", onClick = {})
        }
    }
}
