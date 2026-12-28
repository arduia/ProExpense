package com.arduia.expense.ui.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProExpenseTheme

private val keypadKeys =
    listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf(".", "0", "backspace"),
    )

@Composable
fun NumericKeypad(
    actionsEnabled: Boolean,
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    onSave: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    saveLabel: String = "Save",
    nextLabel: String = "Next",
    // Some flows (e.g. shared-cost split entry) have only one action — showing "Save"/"Next"
    // as two identical or one dead button reads as a bug, not a choice.
    showSaveAction: Boolean = true,
    showDecimalKey: Boolean = true,
    isSaving: Boolean = false,
    // Give the keypad a weight in a bounded Column: keys then shrink (48–64dp) so Save/Next always fit.
    fitHeight: Boolean = false,
    // Off when the amount is fixed (an expense recorded for a plan item): digits dim and ignore taps.
    digitsEnabled: Boolean = true,
) {
    val dimens = ProExpenseTheme.dimensions
    val motion = ProExpenseTheme.motion
    val actionAlpha = if (actionsEnabled) 1f else motion.keypadDisabledOpacity

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                // Vertical breathing room only — horizontal must stay flush with the screen's
                // content padding so the keys/actions align with the amount and category chips above.
                .padding(vertical = dimens.space16),
        verticalArrangement = Arrangement.spacedBy(dimens.space8, Alignment.Bottom),
    ) {
        DigitKeypadGrid(
            onKey = onKey,
            onBackspace = onBackspace,
            showDecimalKey = showDecimalKey,
            fitHeight = fitHeight,
            modifier =
                (if (fitHeight) Modifier.weight(1f, fill = false) else Modifier)
                    .alpha(if (digitsEnabled) 1f else motion.keypadDisabledOpacity),
            enabled = digitsEnabled,
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = dimens.space8)
                    .alpha(actionAlpha),
            horizontalArrangement = Arrangement.spacedBy(dimens.space8),
        ) {
            if (showSaveAction) {
                ProButton(
                    text = saveLabel,
                    onClick = onSave,
                    modifier = Modifier.weight(1f),
                    variant = ProButtonVariant.Secondary,
                    size = ProButtonSize.Lg,
                    enabled = actionsEnabled,
                    loading = isSaving,
                )
            }
            ProButton(
                text = nextLabel,
                onClick = onNext,
                modifier = Modifier.weight(1f),
                size = ProButtonSize.Lg,
                enabled = actionsEnabled,
                fillMaxWidth = true,
            )
        }
    }
}

/** The bare 4x3 digit grid (1-9, ., 0, backspace) with no Save/Next action row — reused by
 *  [NumericKeypad] and by flows that host their own action footer (e.g. the shared-cost edit
 *  person sheet). */
@Composable
fun DigitKeypadGrid(
    onKey: (String) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    // Currencies without a minor unit (JPY, KRW, VND) take whole amounts only.
    showDecimalKey: Boolean = true,
    fitHeight: Boolean = false,
    enabled: Boolean = true,
) {
    val dimens = ProExpenseTheme.dimensions

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
    ) {
        keypadKeys.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().then(if (fitHeight) Modifier.weight(1f, fill = false) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(dimens.space8),
            ) {
                row.forEach { key ->
                    if (key == "." && !showDecimalKey) {
                        Spacer(modifier = Modifier.weight(1f))
                        return@forEach
                    }
                    KeypadKey(
                        label = key,
                        onClick = {
                            if (!enabled) {
                                Unit
                            } else if (key == "backspace") {
                                onBackspace()
                            } else {
                                onKey(key)
                            }
                        },
                        fitHeight = fitHeight,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadKey(
    label: String,
    onClick: () -> Unit,
    fitHeight: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val keyShape = ProExpenseTheme.shapes.keypadKey
    val isBackspace = label == "backspace"

    Box(
        modifier =
            modifier
                // A fixed height, not an aspect ratio: wide screens grew the grid past the action row.
                .then(
                    if (fitHeight) {
                        Modifier.heightIn(min = dimens.touchTargetMin, max = dimens.keypadKeyHeight).fillMaxHeight()
                    } else {
                        Modifier.height(dimens.keypadKeyHeight)
                    },
                ).proPressScale(interactionSource)
                .clip(keyShape)
                .border(BorderStroke(1.dp, colors.line), keyShape)
                .proPressBackground(interactionSource, keyShape)
                .proNoRippleClickable(
                    onClick = onClick,
                    interactionSource = interactionSource,
                    role = Role.Button,
                ),
        contentAlignment = Alignment.Center,
    ) {
        if (isBackspace) {
            ProIcon(
                glyph = ProIconGlyph.Backspace,
                contentDescription = stringResource(R.string.backspace),
                tint = colors.onSurfaceVariant,
                size = 18.dp,
            )
        } else {
            Text(
                text = label,
                style = typography.keypadKey,
                color = colors.onSurface,
            )
        }
    }
}
