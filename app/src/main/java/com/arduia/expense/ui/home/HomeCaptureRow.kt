package com.arduia.expense.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import com.arduia.expense.R
import com.arduia.expense.feature.logging.capture.CaptureAvailability
import com.arduia.expense.feature.logging.capture.ui.sizeLabel
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Large text moves **Turn on**'s size under its label (spec 03 annotation ❶). */
private const val CAPTURE_ROW_STACK_FONT_SCALE = 1.3f

/** What Home's capture row shows (REQ-PRD-1 R9, R9a, R25; US-HOME-9). */
data class HomeCaptureRowState(
    val availability: CaptureAvailability,
    val modelSizeBytes: Long = 0,
)

/**
 * Voice + Scan receipt when the model is ready, one **Turn on Voice & Scan** button when it is not
 * downloaded, nothing when the phone cannot run it or the status is not known yet (no flash).
 */
@Composable
fun HomeCaptureRow(
    state: HomeCaptureRowState,
    onVoice: () -> Unit,
    onScan: () -> Unit,
    onTurnOn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    when (state.availability) {
        CaptureAvailability.Unknown, CaptureAvailability.Hidden -> Unit
        CaptureAvailability.Ready ->
            Row(
                // Both tiles take the taller one's height when a label wraps at large text.
                modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min).testTag("home_capture_row"),
                horizontalArrangement = Arrangement.spacedBy(dimens.space10),
            ) {
                CaptureTile(
                    ProIconGlyph.Mic,
                    stringResource(R.string.home_capture_voice),
                    onVoice,
                    Modifier.weight(1f).fillMaxHeight().testTag("home_capture_voice"),
                )
                CaptureTile(
                    ProIconGlyph.Camera,
                    stringResource(R.string.home_capture_scan),
                    onScan,
                    Modifier.weight(1f).fillMaxHeight().testTag("home_capture_scan"),
                )
            }
        CaptureAvailability.TurnOn ->
            TurnOnTile(
                sizeLabel(state.modelSizeBytes),
                onTurnOn,
                modifier.testTag("home_capture_turn_on"),
            )
    }
}

@Composable
private fun tileModifier(
    onClick: () -> Unit,
    modifier: Modifier,
): Modifier {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.card
    return modifier
        .heightIn(min = dimens.buttonFilledHeight)
        .proClickable(onClick = onClick, shape = shape, role = Role.Button)
        .background(colors.surface, shape)
        .border(dimens.buttonBorderWidth, colors.lineSoft, shape)
        .padding(horizontal = dimens.space16, vertical = dimens.space12)
}

@Composable
private fun CaptureTile(
    glyph: ProIconGlyph,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier = tileModifier(onClick, modifier),
        horizontalArrangement = Arrangement.spacedBy(dimens.space8, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProIcon(glyph, contentDescription = null, tint = colors.primaryText)
        Text(
            label,
            style = ProExpenseTheme.typography.bodySemiBold,
            color = colors.primaryText,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TurnOnTile(
    size: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val stacked = LocalDensity.current.fontScale >= CAPTURE_ROW_STACK_FONT_SCALE
    val meta = stringResource(R.string.home_capture_turn_on_meta, size)
    Row(
        modifier = tileModifier(onClick, modifier.fillMaxWidth()),
        horizontalArrangement = Arrangement.spacedBy(dimens.space10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProIcon(ProIconGlyph.Sparkle, contentDescription = null, tint = colors.primaryText)
        if (stacked) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.home_capture_turn_on),
                    style = ProExpenseTheme.typography.bodySemiBold,
                    color = colors.primaryText,
                )
                Text(meta, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
            }
        } else {
            Text(
                stringResource(R.string.home_capture_turn_on),
                style = ProExpenseTheme.typography.bodySemiBold,
                color = colors.primaryText,
                modifier = Modifier.weight(1f),
            )
            Text(meta, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
        }
    }
}

@Composable
private fun CaptureRowPreviewHost(
    availability: CaptureAvailability,
    dark: Boolean = false,
    fontScale: Float = 1f,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
        ProExpenseTheme(darkTheme = dark) {
            Column(
                modifier =
                    Modifier
                        .background(ProExpenseTheme.colors.paper)
                        .padding(ProExpenseTheme.dimensions.screenPadding),
            ) {
                HomeCaptureRow(
                    HomeCaptureRowState(availability, 48L * 1024 * 1024),
                    onVoice = {},
                    onScan = {},
                    onTurnOn = {},
                )
            }
        }
    }
}

@Preview(name = "Home capture row — ready", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeCaptureRowReadyPreview() = CaptureRowPreviewHost(CaptureAvailability.Ready)

@Preview(name = "Home capture row — turn on (dark)", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeCaptureRowTurnOnPreview() = CaptureRowPreviewHost(CaptureAvailability.TurnOn, dark = true)

@Preview(name = "Home capture row — turn on, 200% text", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP)
@Composable
private fun HomeCaptureRowTurnOnLargePreview() = CaptureRowPreviewHost(CaptureAvailability.TurnOn, fontScale = 2f)
