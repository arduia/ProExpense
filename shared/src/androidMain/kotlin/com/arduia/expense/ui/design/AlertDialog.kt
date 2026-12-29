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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * Centered confirmation dialog with a tinted icon badge, title, body and a
 * dismiss / confirm button pair. Always mounted so the scrim and card animate
 * out — toggle with [visible] rather than wrapping in `if`.
 *
 * [content] sits under the body and scrolls with it when the card is taller than the screen or the keyboard is up;
 * [errorMessage] and the buttons stay in view. While [busy], confirm shows a spinner and neither button responds.
 */
@Composable
fun ProAlertDialog(
    visible: Boolean,
    icon: ProIconGlyph,
    iconTint: Color,
    iconBackground: Color,
    title: String,
    body: AnnotatedString,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmVariant: ProButtonVariant = ProButtonVariant.Primary,
    confirmEnabled: Boolean = true,
    busy: Boolean = false,
    errorMessage: String? = null,
    dismissOnBack: Boolean = false,
    areButtonsStacked: Boolean = false,
    content: (@Composable () -> Unit)? = null,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val motion = ProExpenseTheme.motion
    val dialogElevation = ProExpenseTheme.elevation.sheet.firstOrNull()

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
                            interactionSource = MutableInteractionSource(),
                            indication = null,
                            onClick = onDismiss,
                        ),
            )
        }
        AnimatedVisibility(
            visible = visible,
            modifier =
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .padding(dimens.space24),
            enter =
                fadeIn(tween(motion.fadeDurationMillis, easing = motion.standardEasing)) +
                    scaleIn(tween(motion.fadeDurationMillis, easing = motion.standardEasing), initialScale = 0.92f),
            exit =
                fadeOut(tween(motion.fadeDurationMillis, easing = motion.standardEasing)) +
                    scaleOut(tween(motion.fadeDurationMillis, easing = motion.standardEasing), targetScale = 0.92f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .then(
                                if (dialogElevation != null) {
                                    Modifier.shadow(
                                        elevation = dialogElevation.blur,
                                        shape = ProExpenseTheme.shapes.card,
                                        spotColor = dialogElevation.color,
                                        ambientColor = dialogElevation.color,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            // Swallow taps on the card so they don't reach the scrim.
                            .clickable(
                                interactionSource = MutableInteractionSource(),
                                indication = null,
                                onClick = {},
                            ),
                    shape = ProExpenseTheme.shapes.card,
                    color = colors.surface,
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(dimens.space24),
                        verticalArrangement = Arrangement.spacedBy(dimens.space16),
                    ) {
                        val scroll = rememberScrollState()
                        Column(
                            modifier =
                                Modifier
                                    .weight(1f, fill = false)
                                    .verticalFadingEdge(scroll)
                                    .verticalScroll(scroll),
                            verticalArrangement = Arrangement.spacedBy(dimens.space16),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(dimens.touchTargetMin)
                                        .clip(CircleShape)
                                        .background(iconBackground),
                                contentAlignment = Alignment.Center,
                            ) {
                                ProIcon(
                                    glyph = icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    size = dimens.iconNav,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
                                Text(
                                    text = title,
                                    style = typography.sheetTitle,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = body,
                                    style = typography.body,
                                    color = colors.onSurfaceMuted,
                                )
                            }
                            content?.invoke()
                        }
                        errorMessage?.let {
                            Text(
                                text = it,
                                style = typography.caption,
                                color = colors.danger,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        ProButtonRow(
                            modifier = Modifier.fillMaxWidth(),
                            spacing = dimens.space12,
                            isStacked = areButtonsStacked,
                        ) {
                            ProButton(
                                text = dismissLabel,
                                onClick = onDismiss,
                                variant = ProButtonVariant.Secondary,
                                size = ProButtonSize.Lg,
                                fillMaxWidth = true,
                                enabled = !busy,
                            )
                            ProButton(
                                text = confirmLabel,
                                onClick = onConfirm,
                                variant = confirmVariant,
                                size = ProButtonSize.Lg,
                                fillMaxWidth = true,
                                enabled = confirmEnabled,
                                maxLines = 2,
                                loading = busy,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(
    name = "ProAlertDialog — warning",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProAlertDialogWarningPreview() {
    ProExpenseTheme {
        ProAlertDialog(
            visible = true,
            icon = ProIconGlyph.User,
            iconTint = ProExpenseTheme.colors.warning,
            iconBackground = ProExpenseTheme.colors.warningTint,
            title = "John already has a record",
            body = AnnotatedString("John is on your \"I Owe\" list. Continue?"),
            confirmLabel = "Continue",
            onConfirm = {},
            dismissLabel = "Cancel",
            onDismiss = {},
            confirmVariant = ProButtonVariant.Warning,
        )
    }
}

@Preview(
    name = "ProAlertDialog — destructive",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProAlertDialogDestructivePreview() {
    ProExpenseTheme {
        ProAlertDialog(
            visible = true,
            icon = ProIconGlyph.Close,
            iconTint = ProExpenseTheme.colors.danger,
            iconBackground = ProExpenseTheme.colors.dangerTint,
            title = "Delete this record?",
            body = AnnotatedString("Removing Aiko's settled record can't be undone."),
            confirmLabel = "Delete",
            onConfirm = {},
            dismissLabel = "Cancel",
            onDismiss = {},
            confirmVariant = ProButtonVariant.Danger,
        )
    }
}
