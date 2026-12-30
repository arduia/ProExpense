package com.arduia.expense.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.shared.R
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/**
 * An offer the user is free to take: a picture, a title, a line and one button (REQ-HOME-6 R1). The close
 * icon, a tap beside the card and system back all call [onDismiss]. In a small window picture and text
 * scroll; the close icon and the button stay.
 */
@Composable
fun ProInviteDialog(
    visible: Boolean,
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissOnTapBeside: Boolean = true,
    picture: @Composable () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    ProDialogShell(
        visible = visible,
        onDismiss = onDismiss,
        modifier = modifier,
        dismissOnBack = true,
        dismissOnTapBeside = dismissOnTapBeside,
        spokenTitle = title,
    ) {
        Box {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = dimens.space24)
                        .padding(top = dimens.space32, bottom = dimens.space24),
                verticalArrangement = Arrangement.spacedBy(dimens.space24),
            ) {
                val scroll = rememberScrollState()
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalFadingEdge(scroll)
                            .verticalScroll(scroll),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    picture()
                    InviteText(title, body)
                }
                ProButton(
                    text = action,
                    onClick = onAction,
                    size = ProButtonSize.Lg,
                    fillMaxWidth = true,
                    maxLines = 2,
                )
            }
            ProIcon(
                glyph = ProIconGlyph.Close,
                contentDescription = stringResource(R.string.close),
                tint = colors.onSurfaceVariant,
                size = dimens.iconBrand,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(dimens.space4)
                        // Scrolled text goes under the icon, never through it.
                        .background(colors.surface, CircleShape)
                        .proIconClickable(onClick = onDismiss),
            )
        }
    }
}

@Composable
private fun InviteText(
    title: String,
    body: String,
) {
    val dimens = ProExpenseTheme.dimensions
    Text(
        text = title,
        style = ProExpenseTheme.typography.sheetTitle,
        color = ProExpenseTheme.colors.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = dimens.space16).semantics { heading() },
    )
    Text(
        text = body,
        style = ProExpenseTheme.typography.body,
        color = ProExpenseTheme.colors.onSurfaceMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = dimens.space8),
    )
}

@Preview(
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ProInviteDialogPreview() {
    ProExpenseTheme {
        ProInviteDialog(
            visible = true,
            title = "Your notebook is ready",
            body = "Your last expense today, a clear picture by the end of the month.",
            action = "Try last expense",
            onAction = {},
            onDismiss = {},
        ) {
            ProIcon(ProIconGlyph.CatFood, contentDescription = null, tint = ProExpenseTheme.colors.primary)
        }
    }
}
