package com.arduia.expense.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.R
import com.arduia.expense.feature.logging.capture.CaptureAvailability
import com.arduia.expense.ui.design.LogCategoryBadge
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.theme.CategoryColorPair
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** What Home's voice and photo section shows (REQ-PRD-1 R9, R9a, R25; REQ-HOME-4 R18). */
data class HomeCaptureRowState(
    val availability: CaptureAvailability,
    val modelSizeBytes: Long = 0,
) {
    val isVisible: Boolean
        get() = availability == CaptureAvailability.Ready || availability == CaptureAvailability.TurnOn
}

/**
 * Say an expense and Scan a receipt when the phone is ready, one **Turn on** row when it still has to
 * be downloaded, nothing when the phone cannot do it or the answer is not known yet.
 */
@Composable
internal fun HomeCaptureSection(
    state: HomeCaptureRowState,
    actions: HomeRowActions,
    modifier: Modifier = Modifier,
) {
    if (!state.isVisible) return
    HomeSectionBlock(title = stringResource(R.string.home_media_title), modifier = modifier) {
        ProCard(modifier = Modifier.fillMaxWidth().testTag("home_capture_row"), padding = 0.dp) {
            Column {
                if (state.availability == CaptureAvailability.Ready) {
                    CaptureRow(
                        text =
                            CaptureRowText(
                                title = stringResource(R.string.home_media_say),
                                hint = stringResource(R.string.home_media_say_hint),
                                action = stringResource(R.string.home_media_speak),
                            ),
                        glyph = ProIconGlyph.Mic,
                        onClick = actions::onVoice,
                        modifier = Modifier.testTag("home_capture_voice"),
                        showDivider = true,
                    )
                    CaptureRow(
                        text =
                            CaptureRowText(
                                title = stringResource(R.string.home_media_scan),
                                hint = stringResource(R.string.home_media_scan_hint),
                                action = stringResource(R.string.home_media_scan_action),
                            ),
                        glyph = ProIconGlyph.Camera,
                        onClick = actions::onScan,
                        modifier = Modifier.testTag("home_capture_scan"),
                    )
                } else {
                    CaptureRow(
                        text =
                            CaptureRowText(
                                title = stringResource(R.string.home_capture_turn_on),
                                hint = stringResource(R.string.home_media_turn_on_hint),
                                action = stringResource(R.string.home_media_turn_on_action),
                            ),
                        glyph = ProIconGlyph.Mic,
                        onClick = actions::onTurnOnCapture,
                        modifier = Modifier.testTag("home_capture_turn_on"),
                    )
                }
            }
        }
    }
}

private class CaptureRowText(
    val title: String,
    val hint: String,
    val action: String,
)

/** The whole row is the button; the word on the right says what a tap does. */
@Composable
private fun CaptureRow(
    text: CaptureRowText,
    glyph: ProIconGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    HomeRow(
        title = text.title,
        line = text.hint,
        badge = {
            LogCategoryBadge(
                categoryId = "",
                overrideGlyph = glyph,
                overrideColors = CategoryColorPair(accent = colors.primaryText, tint = colors.primaryTint),
            )
        },
        modifier = modifier.proClickable(onClick = onClick, shape = RectangleShape, role = Role.Button),
        showDivider = showDivider,
    ) {
        Text(
            text = text.action,
            style = ProExpenseTheme.typography.bodySemiBold,
            color = colors.primaryText,
            maxLines = 1,
        )
    }
}

@Preview(name = "Voice and photo, ready and turn on", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun HomeCaptureSectionPreview() {
    ProExpenseTheme {
        Column(
            modifier = Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space14),
        ) {
            listOf(CaptureAvailability.Ready, CaptureAvailability.TurnOn).forEach {
                HomeCaptureSection(HomeCaptureRowState(it), object : HomeRowActions {})
            }
        }
    }
}
