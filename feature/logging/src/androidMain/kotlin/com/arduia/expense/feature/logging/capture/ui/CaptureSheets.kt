package com.arduia.expense.feature.logging.capture.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.logging.R
import com.arduia.expense.feature.logging.capture.CaptureDraft
import com.arduia.expense.ui.design.AmountInput
import com.arduia.expense.ui.design.ProAlertBanner
import com.arduia.expense.ui.design.ProAlertTone
import com.arduia.expense.ui.design.ProBottomSheet
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonRow
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.currencySymbol
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion

/** What the capture sheet shows (spec 20). Heard text and photos live only in this state, never stored. */
sealed interface CaptureSheetState {
    data object Listening : CaptureSheetState

    data object Reading : CaptureSheetState

    data object NotCaught : CaptureSheetState

    data object MicOff : CaptureSheetState

    /** [dateLabel] is the receipt's date (else today), prefilled by **Type the amount**. */
    data class Unreadable(
        val dateLabel: String,
    ) : CaptureSheetState

    /**
     * A draft to confirm. [merchant] set → read from a receipt; [keepPhoto] null hides the switch
     * (voice, or Android 9 and below).
     */
    data class Draft(
        val draft: CaptureDraft,
        val categoryLabel: String,
        val dateLabel: String,
        val currencyCode: String,
        val fromReceipt: Boolean = false,
        val merchant: String? = null,
        val keepPhoto: Boolean? = null,
        val saving: Boolean = false,
        val failed: Boolean = false,
    ) : CaptureSheetState
}

/** Callbacks of the capture sheet. */
class CaptureSheetActions(
    val onClose: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onSplit: () -> Unit = {},
    val onTryAgain: () -> Unit = {},
    val onTypeIt: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onKeepPhotoChange: (Boolean) -> Unit = {},
    val onScanAgain: () -> Unit = {},
)

/** Title of the sheet for [state]; the sheet host shows it above [CaptureSheetContent]. */
@Composable
fun captureSheetTitle(state: CaptureSheetState): String =
    when (state) {
        CaptureSheetState.Listening -> stringResource(R.string.capture_listening)
        CaptureSheetState.Reading -> stringResource(R.string.capture_reading)
        CaptureSheetState.NotCaught -> stringResource(R.string.capture_not_caught)
        CaptureSheetState.MicOff -> stringResource(R.string.capture_mic_off_title)
        is CaptureSheetState.Unreadable -> stringResource(R.string.capture_unreadable_title)
        is CaptureSheetState.Draft -> stringResource(R.string.capture_check_title)
    }

/** Body of the Voice / Scan receipt sheet (REQ-PRD-1 R6–R8; US-LOG-9, US-LOG-10). Scrolls at large text. */
@Composable
fun CaptureSheetContent(
    state: CaptureSheetState,
    actions: CaptureSheetActions,
    modifier: Modifier = Modifier,
) {
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(dimens.space14),
    ) {
        when (state) {
            CaptureSheetState.Listening -> ListeningBody(actions.onStop)
            CaptureSheetState.Reading -> ReadingBody()
            CaptureSheetState.NotCaught ->
                MessageBody(
                    body = stringResource(R.string.capture_not_caught_body),
                    secondary = stringResource(R.string.capture_type_it) to actions.onTypeIt,
                    primary = stringResource(R.string.ai_try_again) to actions.onTryAgain,
                )
            CaptureSheetState.MicOff ->
                MessageBody(
                    body = stringResource(R.string.capture_mic_off_body),
                    secondary = stringResource(R.string.capture_type_it) to actions.onTypeIt,
                    primary = stringResource(R.string.capture_open_settings) to actions.onOpenSettings,
                )
            is CaptureSheetState.Unreadable ->
                MessageBody(
                    body =
                        stringResource(R.string.capture_unreadable_date, state.dateLabel) + "\n" +
                            stringResource(R.string.capture_unreadable_body),
                    secondary = stringResource(R.string.capture_scan_again) to actions.onScanAgain,
                    primary = stringResource(R.string.capture_type_amount) to actions.onTypeIt,
                )
            is CaptureSheetState.Draft -> DraftBody(state, actions)
        }
    }
}

@Composable
private fun ListeningBody(onStop: () -> Unit) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val reduceMotion = rememberProReduceMotion()
    val pulse =
        if (reduceMotion) {
            1f
        } else {
            val transition = rememberInfiniteTransition(label = "listening")
            val value by transition.animateFloat(
                initialValue = 1f,
                targetValue = LISTENING_PULSE_SCALE,
                animationSpec =
                    infiniteRepeatable(
                        tween(ProExpenseTheme.motion.rowPulseDurationMillis),
                        RepeatMode.Reverse,
                    ),
                label = "pulse",
            )
            value
        }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Box(
            modifier =
                Modifier
                    .size(dimens.emptyIconDiscSize)
                    .scale(pulse)
                    .clip(CircleShape)
                    .background(colors.primaryTint),
            contentAlignment = Alignment.Center,
        ) {
            ProIcon(
                ProIconGlyph.Mic,
                contentDescription = null,
                tint = colors.primary,
                size = dimens.emptyIconDiscGlyph,
            )
        }
        Text(
            stringResource(R.string.capture_listening_hint),
            style = ProExpenseTheme.typography.body,
            color = colors.onSurface,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        PrivacyLine()
        ProButton(
            text = stringResource(R.string.capture_stop),
            onClick = onStop,
            variant = ProButtonVariant.Secondary,
            fillMaxWidth = true,
        )
    }
}

@Composable
private fun ReadingBody() {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = dimens.space12),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        CircularProgressIndicator(color = colors.primary, strokeWidth = dimens.space2)
        PrivacyLine()
    }
}

@Composable
private fun PrivacyLine() {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(horizontalArrangement = Arrangement.spacedBy(dimens.space6), verticalAlignment = Alignment.CenterVertically) {
        ProIcon(ProIconGlyph.Lock, contentDescription = null, tint = colors.onSurfaceMuted, size = dimens.iconInline)
        Text(
            stringResource(R.string.capture_on_phone_only),
            style = ProExpenseTheme.typography.caption,
            color = colors.onSurfaceMuted,
        )
    }
}

@Composable
private fun MessageBody(
    body: String,
    secondary: Pair<String, () -> Unit>,
    primary: Pair<String, () -> Unit>,
) {
    Text(body, style = ProExpenseTheme.typography.body, color = ProExpenseTheme.colors.onSurfaceMuted)
    ProButtonRow(modifier = Modifier.fillMaxWidth()) {
        ProButton(
            text = secondary.first,
            onClick = secondary.second,
            variant = ProButtonVariant.Secondary,
            fillMaxWidth = true,
        )
        ProButton(text = primary.first, onClick = primary.second, fillMaxWidth = true)
    }
}

@Composable
private fun DraftBody(
    state: CaptureSheetState.Draft,
    actions: CaptureSheetActions,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val draft = state.draft
    val source =
        when {
            !state.fromReceipt -> stringResource(R.string.capture_heard, draft.heard)
            state.merchant != null -> stringResource(R.string.capture_read_from, state.merchant)
            else -> stringResource(R.string.capture_read_from_plain)
        }
    Text(
        source,
        style = ProExpenseTheme.typography.caption,
        color = colors.onSurfaceMuted,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    val people = draft.splitPeople
    if (people != null) {
        ProAlertBanner(
            message = stringResource(R.string.capture_split_offer, people),
            tone = ProAlertTone.Info,
            actionLabel = stringResource(R.string.capture_split_it),
            onAction = actions.onSplit,
        )
    }
    // Tiles in a row take the taller one's height, so Amount and Category line up.
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(dimens.space10)) {
        DraftField(
            label = stringResource(R.string.capture_amount),
            value = AmountInput.formatMoney(draft.amountCents, currencySymbol(state.currencyCode)),
            modifier = Modifier.weight(1f).fillMaxHeight(),
            emphasised = true,
        )
        DraftField(stringResource(R.string.capture_category), state.categoryLabel, Modifier.weight(1f).fillMaxHeight())
    }
    // Tiles in a row take the taller one's height, so Amount and Category line up.
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(dimens.space10)) {
        DraftField(stringResource(R.string.capture_date), state.dateLabel, Modifier.weight(1f).fillMaxHeight())
        DraftField(
            stringResource(R.string.capture_note),
            draft.note.ifBlank { "—" },
            Modifier.weight(1f).fillMaxHeight(),
        )
    }
    state.keepPhoto?.let { keep -> KeepPhotoRow(keep, actions.onKeepPhotoChange) }
    if (state.failed) {
        ProAlertBanner(
            stringResource(R.string.capture_save_failed),
            ProAlertTone.Danger,
            actionLabel = null,
            onAction = {},
        )
    }
    ProButtonRow(modifier = Modifier.fillMaxWidth()) {
        ProButton(
            text = stringResource(R.string.capture_edit),
            onClick = actions.onEdit,
            variant = ProButtonVariant.Secondary,
            fillMaxWidth = true,
            enabled = !state.saving,
        )
        ProButton(
            text = stringResource(if (people != null) R.string.capture_save_as_mine else R.string.capture_save),
            onClick = actions.onSave,
            fillMaxWidth = true,
            loading = state.saving,
        )
    }
}

@Composable
private fun DraftField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    emphasised: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val shape = ProExpenseTheme.shapes.tile
    Column(
        modifier =
            modifier
                .clip(shape)
                .background(colors.paperAlt)
                .border(dimens.buttonBorderWidth, colors.lineSoft, shape)
                .padding(horizontal = dimens.space14, vertical = dimens.space12)
                .semantics(mergeDescendants = true) {},
    ) {
        Text(label, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
        Text(
            value,
            style = if (emphasised) ProExpenseTheme.typography.cardAmount else ProExpenseTheme.typography.bodySemiBold,
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun KeepPhotoRow(
    keep: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier = Modifier.fillMaxWidth().proSwitchRow(checked = keep, onCheckedChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.capture_keep_photo),
                style = ProExpenseTheme.typography.bodySemiBold,
                color = colors.onSurface,
            )
            Text(
                stringResource(if (keep) R.string.capture_keep_photo_on else R.string.capture_keep_photo_off),
                style = ProExpenseTheme.typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
        ProSwitch(checked = keep)
    }
}

private const val LISTENING_PULSE_SCALE = 1.12f

internal val previewVoiceDraft =
    CaptureDraft(
        amountCents = 1200,
        categoryId = "food",
        dayOffset = 0,
        note = "with Sam",
        heard = "lunch twelve with Sam",
    )

@Composable
private fun CaptureSheetPreview(
    state: CaptureSheetState,
    dark: Boolean = false,
) {
    ProExpenseTheme(darkTheme = dark) {
        Box(
            modifier = Modifier.fillMaxSize().background(ProExpenseTheme.colors.scrim),
            contentAlignment = Alignment.BottomCenter,
        ) {
            ProBottomSheet(title = captureSheetTitle(state), onClose = {}) {
                CaptureSheetContent(state = state, actions = CaptureSheetActions())
            }
        }
    }
}

@Preview(
    name = "Capture — listening",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CaptureListeningPreview() = CaptureSheetPreview(CaptureSheetState.Listening)

@Preview(
    name = "Capture — voice draft",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CaptureVoiceDraftPreview() =
    CaptureSheetPreview(
        CaptureSheetState.Draft(previewVoiceDraft, "Food", "Today", "USD"),
    )

@Preview(
    name = "Capture — split offer (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CaptureSplitPreview() =
    CaptureSheetPreview(
        CaptureSheetState.Draft(
            previewVoiceDraft.copy(
                amountCents = 6000,
                note = "Dinner",
                heard = "dinner sixty split with four",
                splitPeople = 4,
            ),
            "Food",
            "Today",
            "USD",
        ),
        dark = true,
    )

@Preview(
    name = "Capture — not caught",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CaptureNotCaughtPreview() = CaptureSheetPreview(CaptureSheetState.NotCaught)

@Preview(
    name = "Capture — microphone off",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CaptureMicOffPreview() = CaptureSheetPreview(CaptureSheetState.MicOff)

@Preview(
    name = "Capture — reading receipt",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CaptureReadingPreview() = CaptureSheetPreview(CaptureSheetState.Reading)

@Preview(
    name = "Capture — receipt draft",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CaptureReceiptPreview() =
    CaptureSheetPreview(
        CaptureSheetState.Draft(
            CaptureDraft(4280, "food", 0, "Fresh Mart", ""),
            "Food",
            "Dec 11",
            "USD",
            fromReceipt = true,
            merchant = "Fresh Mart",
            keepPhoto = false,
        ),
    )

@Preview(
    name = "Capture — receipt unreadable",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun CaptureUnreadablePreview() = CaptureSheetPreview(CaptureSheetState.Unreadable("Dec 11"))
