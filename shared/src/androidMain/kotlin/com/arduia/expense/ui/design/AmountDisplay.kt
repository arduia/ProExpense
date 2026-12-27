package com.arduia.expense.ui.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.arduia.expense.ui.theme.ProExpenseTheme

@Composable
fun AmountDisplay(
    amountText: String,
    modifier: Modifier = Modifier,
    currencySymbol: String = "$",
    currencyCode: String = "USD",
    isZero: Boolean = amountText.toDoubleOrNull()?.let { it <= 0.0 } ?: true,
    showZeroValidation: Boolean = false,
    zeroHelperMessage: String = "Amount must be greater than $0",
    eyebrowText: String? = null,
    // Renders next to the eyebrow label, right-aligned on the same row — e.g. a "USD ▾" currency
    // selector — instead of a separate row above/below, saving a full row of vertical space.
    eyebrowTrailing: (@Composable () -> Unit)? = null,
    // Sits at the far end of the eyebrow line, or on a line of its own when there is no room for both.
    eyebrowEnd: (@Composable () -> Unit)? = null,
    usePrimaryAmount: Boolean = false,
    // When present, the amount text no longer force-fills the available width — the row hugs
    // the digits instead, so this sits immediately after the amount rather than pinned to the
    // far edge of a full-width row. The auto-shrink-to-fit safety net still holds: the loose
    // incoming max-width constraint from ancestors still bounds/clips very long totals.
    trailing: (@Composable () -> Unit)? = null,
    // When present, tapping the amount itself acts exactly like tapping [trailing]'s edit
    // affordance — lets callers make the whole confirmed total re-editable, not just its icon.
    onAmountClick: (() -> Unit)? = null,
    // The largest size the digits take; a screen that only repeats a confirmed total uses a smaller rung.
    amountStyle: TextStyle = ProExpenseTheme.typography.displayAmount,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val motion = ProExpenseTheme.motion
    val shakeOffset = remember { Animatable(0f) }
    val fontScale = LocalDensity.current.fontScale
    val amountAutoSize =
        remember(amountStyle.fontSize, fontScale) {
            TextAutoSize.StepBased(
                // Large text may not push the last digits out of view, so the floor does not grow with it.
                minFontSize = 28.sp / fontScale.coerceAtLeast(1f),
                maxFontSize = amountStyle.fontSize,
                stepSize = 0.5.sp,
            )
        }

    LaunchedEffect(showZeroValidation) {
        if (showZeroValidation) {
            shakeOffset.snapTo(0f)
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec =
                    keyframes {
                        durationMillis = motion.shakeDurationMillis
                        0f at 0
                        4f at (motion.shakeDurationMillis * 0.2f).toInt()
                        (-4f) at (motion.shakeDurationMillis * 0.4f).toInt()
                        3f at (motion.shakeDurationMillis * 0.6f).toInt()
                        (-3f) at (motion.shakeDurationMillis * 0.8f).toInt()
                        0f at motion.shakeDurationMillis
                    },
            )
        }
    }

    Column(
        modifier = modifier.offset(x = shakeOffset.value.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        if (eyebrowEnd == null) {
            AmountEyebrow(eyebrowText ?: "AMOUNT · $currencyCode", eyebrowTrailing)
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                AmountEyebrow(eyebrowText ?: "AMOUNT · $currencyCode", eyebrowTrailing)
                eyebrowEnd()
            }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            BasicText(
                text =
                    buildAmountLine(
                        currencySymbol = currencySymbol,
                        amountText = amountText,
                        isZero = isZero,
                        amountColor =
                            when {
                                isZero -> colors.muted2
                                usePrimaryAmount -> colors.primary
                                else -> colors.onSurface
                            },
                    ),
                style = amountStyle,
                autoSize = amountAutoSize,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier =
                    Modifier
                        .then(if (trailing == null) Modifier.fillMaxWidth() else Modifier)
                        .then(
                            if (onAmountClick != null) {
                                Modifier.proRippleClickable(onClick = onAmountClick)
                            } else {
                                Modifier
                            },
                        ).padding(top = dimens.space8),
            )
            if (trailing != null) {
                // Centered on the row's cross-axis rather than inheriting the row's own
                // Bottom alignment — the amount's baseline sits low relative to its full glyph
                // height, so bottom-aligning trailing content next to it reads as off-center.
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.CenterVertically)
                            .padding(start = dimens.space8),
                ) {
                    trailing()
                }
            }
        }
        if (isZero && showZeroValidation) {
            Text(
                text = zeroHelperMessage,
                style = typography.caption.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                color = colors.primaryText,
                modifier = Modifier.padding(top = dimens.space8),
            )
        }
    }
}

@Composable
private fun AmountEyebrow(
    text: String,
    trailing: (@Composable () -> Unit)?,
) {
    val colors = ProExpenseTheme.colors
    val eyebrow = ProExpenseTheme.typography.eyebrow
    Row(
        horizontalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = eyebrow, color = colors.onSurfaceMuted)
        if (trailing != null) {
            Text(text = "•", style = eyebrow, color = colors.onSurfaceMuted)
            trailing()
        }
    }
}

// Canvas's Add Expense amount (VBAddAmount) renders the currency symbol at roughly 45% of the digit size
// (26sp symbol on a 58sp amount). Used in em, so the symbol shrinks with the digits.
private const val AMOUNT_SYMBOL_SCALE = 0.45

@Composable
private fun buildAmountLine(
    currencySymbol: String,
    amountText: String,
    isZero: Boolean,
    amountColor: Color,
) = buildAnnotatedString {
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    val amountFamily = typography.amountFamily
    withStyle(
        SpanStyle(
            color = colors.primary,
            fontFamily = amountFamily,
            fontSize = AMOUNT_SYMBOL_SCALE.em,
        ),
    ) {
        append(currencySymbol)
    }
    if (isZero) {
        withStyle(SpanStyle(color = amountColor, fontFamily = amountFamily)) {
            append(amountText)
        }
        return@buildAnnotatedString
    }
    val decimalIndex = amountText.indexOf('.')
    if (decimalIndex < 0) {
        withStyle(SpanStyle(color = amountColor, fontFamily = amountFamily)) {
            append(amountText)
        }
    } else {
        withStyle(SpanStyle(color = amountColor, fontFamily = amountFamily)) {
            append(amountText.substring(0, decimalIndex))
        }
        withStyle(SpanStyle(color = colors.onSurfaceMuted, fontFamily = amountFamily)) {
            append(amountText.substring(decimalIndex))
        }
    }
}
