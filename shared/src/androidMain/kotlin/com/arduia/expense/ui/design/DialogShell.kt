package com.arduia.expense.ui.design

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * The scrim, the centred card and their movement, the same for every dialog. A tap beside the card, and
 * system back with [dismissOnBack], calls [onDismiss]. Always mounted, so that it can animate out.
 */
@Composable
internal fun ProDialogShell(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnBack: Boolean = false,
    /** False swallows the tap instead. */
    dismissOnTapBeside: Boolean = true,
    /** Read aloud when the dialog opens. */
    spokenTitle: String? = null,
    card: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val motion = ProExpenseTheme.motion

    // Registered when the dialog opens, so it is asked before the screen underneath.
    if (visible && dismissOnBack) BackHandler(onBack = onDismiss)

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(motion.fadeDurationMillis, easing = motion.standardEasing)),
            exit = fadeOut(tween(motion.fadeDurationMillis, easing = motion.standardEasing)),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(colors.scrim)
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = { if (dismissOnTapBeside) onDismiss() },
                        ),
            )
        }
        AnimatedVisibility(
            visible = visible,
            modifier =
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(dimens.space24)
                    .semantics { spokenTitle?.let { paneTitle = it } },
            enter =
                fadeIn(tween(motion.fadeDurationMillis, easing = motion.standardEasing)) +
                    scaleIn(tween(motion.fadeDurationMillis, easing = motion.standardEasing), initialScale = 0.92f),
            exit =
                fadeOut(tween(motion.fadeDurationMillis, easing = motion.standardEasing)) +
                    scaleOut(tween(motion.fadeDurationMillis, easing = motion.standardEasing), targetScale = 0.92f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                DialogCard(card)
            }
        }
    }
}

@Composable
private fun DialogCard(content: @Composable () -> Unit) {
    val shape = ProExpenseTheme.shapes.card
    val shadow =
        ProExpenseTheme.elevation.sheet.firstOrNull()?.let {
            Modifier.shadow(elevation = it.blur, shape = shape, spotColor = it.color, ambientColor = it.color)
        }
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .then(shadow ?: Modifier)
                // Swallow taps on the card so they don't reach the scrim.
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = {},
                ),
        shape = shape,
        color = ProExpenseTheme.colors.surface,
        content = content,
    )
}

@Preview(widthDp = 427, heightDp = 300)
@Composable
private fun ProDialogShellPreview() {
    ProExpenseTheme {
        ProDialogShell(visible = true, onDismiss = {}) {
            Text("The card's content", Modifier.padding(ProExpenseTheme.dimensions.space24))
        }
    }
}
