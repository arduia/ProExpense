package com.arduia.expense.feature.onboarding.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.GoogleSignInProblem
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.ui.design.ProBottomSheetHost
import com.arduia.expense.ui.design.ProDriveChoiceCard
import com.arduia.expense.ui.design.ProGoogleSignInButton
import com.arduia.expense.ui.design.ProNoteBox
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.shared.R as SharedR

/** Says what Google is used for before Google is opened, and asks what to keep in Drive (REQ-ONB-2 R2, R3). */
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
            KeepSection(google, enabled = !signingIn)
            val problem = signedOut?.problem.takeIf { !signingIn }
            problemText(google.online, problem)?.let {
                ProNoteBox(it, isCalm = google.online && problem == GoogleSignInProblem.CLOSED)
            }
            ProGoogleSignInButton(signingIn = signingIn, enabled = google.online, onClick = google.actions.onSignIn)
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
            GoogleSignInProblem.CLOSED -> SharedR.string.google_closed
            GoogleSignInProblem.OFFLINE -> SharedR.string.google_unreachable
            GoogleSignInProblem.NO_ACCOUNT -> SharedR.string.google_no_account
            GoogleSignInProblem.PLAY_SERVICES -> SharedR.string.google_play_services
            GoogleSignInProblem.NOT_KEPT -> SharedR.string.google_not_kept
            GoogleSignInProblem.FAILED -> SharedR.string.google_sign_in_failed
        }

@Composable
private fun KeepSection(
    google: GoogleProfileUi,
    enabled: Boolean,
) {
    val colors = ProExpenseTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)) {
        Text(
            text = stringResource(R.string.google_keep_section),
            style = ProExpenseTheme.typography.eyebrow,
            color = colors.primaryText,
        )
        ProDriveChoiceCard(
            profile = google.keepProfile,
            records = google.keepRecords,
            onProfile = google.actions.onKeepProfile,
            onRecords = google.actions.onKeepRecords,
            enabled = enabled,
        )
        Text(
            text = stringResource(R.string.google_keep_note),
            style = ProExpenseTheme.typography.caption,
            color = colors.onSurfaceMuted,
        )
    }
}

@Composable
private fun GoogleSheetPreviewHost(
    state: GoogleProfileState.SignedOut,
    keep: Boolean = true,
    online: Boolean = true,
) {
    ProExpenseTheme {
        Box(Modifier.fillMaxSize()) {
            GoogleProfileSheet(
                GoogleProfileUi(state, online, sheetOpen = true, keepProfile = keep, keepRecords = keep),
            )
        }
    }
}

@Preview(
    name = "Google sheet — both on",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun GoogleSheetPreview() = GoogleSheetPreviewHost(GoogleProfileState.SignedOut())

@Preview(
    name = "Google sheet — both off",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun GoogleSheetBothOffPreview() = GoogleSheetPreviewHost(GoogleProfileState.SignedOut(), keep = false)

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
                ProNoteBox(stringResource(it.text), isCalm = it == GoogleSignInProblem.CLOSED)
            }
        }
    }
}
