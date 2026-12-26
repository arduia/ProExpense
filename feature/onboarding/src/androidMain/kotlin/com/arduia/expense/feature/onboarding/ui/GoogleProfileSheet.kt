package com.arduia.expense.feature.onboarding.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Says what Google is used for before Google is opened, and asks about the copy (REQ-ONB-2 R2, R3). */
@Composable
fun GoogleProfileSheet(google: GoogleProfileUi) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val signedOut = google.state as? GoogleProfileState.SignedOut
    val signingIn = signedOut?.signingIn == true
    ProBottomSheetHost(
        visible = google.sheetOpen,
        title = stringResource(R.string.google_profile_title),
        onClose = google.actions.onCloseSheet,
        allowTall = true,
    ) {
        val scroll = rememberScrollState()
        // With large text or on a small screen the message and its button are below the visible part.
        LaunchedEffect(signedOut?.problem) {
            if (signedOut?.problem != null) {
                withFrameNanos { }
                scroll.animateScrollTo(scroll.maxValue)
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(dimens.space16),
        ) {
            Text(
                text = stringResource(R.string.google_profile_intro),
                style = ProExpenseTheme.typography.body,
                color = colors.onSurfaceVariant,
            )
            Fact(stringResource(R.string.google_profile_fact_profile))
            Fact(stringResource(R.string.google_profile_fact_email))
            KeepCopyRow(google.keepCopy, enabled = !signingIn, onChange = google.actions.onKeepCopy)
            val problem = signedOut?.problem.takeIf { !signingIn }
            problemText(google.online, problem)?.let {
                ProblemBox(it, isCalm = google.online && problem == GoogleSignInProblem.CLOSED)
            }
            GoogleSignInButton(signingIn = signingIn, enabled = google.online, onClick = google.actions.onSignIn)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ProTextAction(
                    text = stringResource(R.string.google_profile_not_now),
                    onClick = google.actions.onCloseSheet,
                    color = colors.primaryText,
                )
            }
        }
    }
}

@Composable
private fun problemText(
    online: Boolean,
    problem: GoogleSignInProblem?,
): String? =
    when {
        !online -> stringResource(R.string.google_profile_offline)
        else -> problem?.let { stringResource(it.text) }
    }

private val GoogleSignInProblem.text: Int
    get() =
        when (this) {
            GoogleSignInProblem.CLOSED -> R.string.google_profile_closed
            GoogleSignInProblem.OFFLINE -> R.string.google_profile_unreachable
            GoogleSignInProblem.NO_ACCOUNT -> R.string.google_profile_no_account
            GoogleSignInProblem.PLAY_SERVICES -> R.string.google_profile_play_services
            GoogleSignInProblem.NOT_KEPT -> R.string.google_profile_not_kept
            GoogleSignInProblem.FAILED -> R.string.google_profile_sign_in_failed
        }

@Composable
private fun Fact(text: String) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(horizontalArrangement = Arrangement.spacedBy(dimens.space12), verticalAlignment = Alignment.CenterVertically) {
        ProIcon(ProIconGlyph.Check, contentDescription = null, tint = colors.primaryText, size = dimens.iconFact)
        Text(text, style = ProExpenseTheme.typography.body, color = colors.onSurface)
    }
}

@Composable
private fun KeepCopyRow(
    keepCopy: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val shape = ProExpenseTheme.shapes.card
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .border(BorderStroke(1.dp, colors.line), shape)
                .proSwitchRow(checked = keepCopy, onCheckedChange = onChange, enabled = enabled)
                .testTag("google-keep-copy")
                .padding(dimens.space14),
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(dimens.space6)) {
            Text(
                text = stringResource(R.string.google_profile_copy),
                style = typography.bodySemiBold,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(R.string.google_profile_copy_line),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
            Text(
                text =
                    stringResource(
                        if (keepCopy) R.string.google_profile_copy_on else R.string.google_profile_copy_off,
                    ),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
        // Drawn as chosen while Google opens; greyed out, a switch that is on looks off.
        ProSwitch(checked = keepCopy)
    }
}

@Composable
private fun ProblemBox(
    text: String,
    isCalm: Boolean,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Text(
        text = text,
        style = ProExpenseTheme.typography.body,
        color = if (isCalm) colors.onSurface else colors.warning,
        modifier =
            Modifier
                .fillMaxWidth()
                .background(if (isCalm) colors.primaryTint else colors.warningTint, ProExpenseTheme.shapes.tile)
                .padding(horizontal = dimens.space14, vertical = dimens.space12)
                .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun GoogleSheetPreviewHost(
    state: GoogleProfileState.SignedOut,
    keepCopy: Boolean = true,
    online: Boolean = true,
) {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize()) {
            GoogleProfileSheet(GoogleProfileUi(state = state, online = online, sheetOpen = true, keepCopy = keepCopy))
        }
    }
}

@Preview(
    name = "Google sheet — copy on",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun GoogleSheetPreview() = GoogleSheetPreviewHost(GoogleProfileState.SignedOut())

@Preview(
    name = "Google sheet — copy off",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun GoogleSheetCopyOffPreview() = GoogleSheetPreviewHost(GoogleProfileState.SignedOut(), keepCopy = false)

@Preview(
    name = "Google sheet — opening",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun GoogleSheetOpeningPreview() = GoogleSheetPreviewHost(GoogleProfileState.SignedOut(signingIn = true))

@Preview(
    name = "Google sheet — offline",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun GoogleSheetOfflinePreview() = GoogleSheetPreviewHost(GoogleProfileState.SignedOut(), online = false)

@Preview(
    name = "Google sheet — failed",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun GoogleSheetFailedPreview() {
    GoogleSheetPreviewHost(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.FAILED))
}

@Preview(
    name = "Google sheet — window closed",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun GoogleSheetClosedPreview() {
    GoogleSheetPreviewHost(GoogleProfileState.SignedOut(problem = GoogleSignInProblem.CLOSED))
}

@Preview(name = "Google sheet — every message", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun GoogleSheetMessagesPreview() {
    ProExpenseTheme {
        Column(
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
        ) {
            GoogleSignInProblem.entries.forEach {
                ProblemBox(stringResource(it.text), isCalm = it == GoogleSignInProblem.CLOSED)
            }
        }
    }
}
