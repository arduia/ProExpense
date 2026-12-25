package com.arduia.expense.ui.design

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.ui.theme.ProExpenseTheme

private val CardMaxWidth = 280.dp

/**
 * Covers everything while work the user asked for is under way (REQ-REP-2 R25). Nothing behind it reacts;
 * its action and Back both call [onCancel]. Place it last in a full-screen box.
 */
@Composable
fun ProLoadingOverlay(
    visible: Boolean,
    title: String,
    detail: String?,
    cancelLabel: String,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val motion = ProExpenseTheme.motion
    if (visible) BackHandler(onBack = onCancel)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier.fillMaxSize(),
        enter = fadeIn(tween(motion.tapDurationMillis)),
        exit = fadeOut(tween(motion.fadeDurationMillis)),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .pointerInput(Unit) {
                        awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
                    }.semantics { paneTitle = title }
                    .padding(dimens.space24),
            contentAlignment = Alignment.Center,
        ) {
            OverlayCard(title, detail, cancelLabel, onCancel)
        }
    }
}

@Composable
private fun OverlayCard(
    title: String,
    detail: String?,
    cancelLabel: String,
    onCancel: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier =
            Modifier
                .widthIn(max = CardMaxWidth)
                .fillMaxWidth()
                .background(colors.surface, ProExpenseTheme.shapes.heroCard)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = dimens.space20)
                .padding(top = dimens.space26, bottom = dimens.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProLoadingMessage(title, detail)
        ProTextAction(
            text = cancelLabel,
            onClick = onCancel,
            style = typography.bodySemiBold.copy(fontWeight = FontWeight.Bold),
            color = colors.primaryText,
            modifier = Modifier.padding(top = dimens.space8),
        )
    }
}

@Preview(name = "Loading overlay", widthDp = 360, heightDp = 640, showBackground = true)
@Composable
private fun ProLoadingOverlayPreview() {
    ProExpenseTheme {
        ProLoadingOverlay(true, "Making your report…", "May 2026 report · PDF", "Cancel", {})
    }
}
