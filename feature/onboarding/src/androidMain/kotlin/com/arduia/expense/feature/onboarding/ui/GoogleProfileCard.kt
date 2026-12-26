package com.arduia.expense.feature.onboarding.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProInlineTextAction
import com.arduia.expense.ui.design.ProMark
import com.arduia.expense.ui.design.ProMarkCard
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

private class CardLook(
    val mark: ProMark,
    val title: String,
    val line: String,
    @StringRes val action: Int? = null,
)

/**
 * One card for the whole Google Drive story on the profile step: the offer, what is happening, and the way out of a
 * problem. After setup the Google Drive screen tells it (REQ-SYNC-2 R9).
 */
@Composable
fun GoogleProfileCard(
    google: GoogleProfileUi,
    modifier: Modifier = Modifier,
) {
    when (val state = google.state) {
        GoogleProfileState.Unavailable -> Unit
        is GoogleProfileState.SignedOut -> OfferCard(google.actions.onOpenSheet, modifier)
        is GoogleProfileState.SignedIn ->
            StatusCard(lookOf(state), google.actions.onTurnOnCopy, modifier)
    }
}

@Composable
private fun lookOf(state: GoogleProfileState.SignedIn): CardLook =
    when (state.copy) {
        ProfileCopyStatus.OFF ->
            CardLook(
                mark = ProMark.Done,
                title = stringResource(R.string.google_profile_signed_in),
                line = stringResource(R.string.google_profile_signed_in_line, state.email),
            )
        ProfileCopyStatus.CHECKING ->
            CardLook(
                mark = ProMark.Busy,
                title = stringResource(R.string.google_profile_checking),
                line = stringResource(R.string.google_profile_checking_line),
            )
        ProfileCopyStatus.RESTORED ->
            CardLook(
                mark = ProMark.Done,
                title = stringResource(R.string.google_profile_restored),
                line = stringResource(R.string.google_profile_restored_line),
            )
        ProfileCopyStatus.ON ->
            CardLook(mark = ProMark.Done, title = stringResource(R.string.google_profile_on), line = state.email)
        ProfileCopyStatus.NEEDS_PERMISSION ->
            CardLook(
                mark = ProMark.Warning,
                title = stringResource(R.string.google_profile_no_access),
                line = stringResource(R.string.google_profile_no_access_setup),
                action = R.string.google_profile_turn_on,
            )
        ProfileCopyStatus.FAILED ->
            retryLook(R.string.google_profile_refused, R.string.google_profile_refused_line)
        ProfileCopyStatus.OFFLINE ->
            retryLook(R.string.google_profile_failed, R.string.google_profile_failed_setup)
        ProfileCopyStatus.NEWER_VERSION ->
            CardLook(
                mark = ProMark.Warning,
                title = stringResource(R.string.google_profile_newer),
                line = stringResource(R.string.google_profile_newer_line),
            )
    }

@Composable
private fun retryLook(
    title: Int,
    line: Int,
) = CardLook(
    mark = ProMark.Warning,
    title = stringResource(title),
    line = stringResource(line),
    action = R.string.google_profile_try_again,
)

@Composable
private fun OfferCard(
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val shape = ProExpenseTheme.shapes.card
    ProMarkCard(
        modifier = modifier.proClickable(onClick = onClick, shape = shape, role = Role.Button).testTag("google-card"),
        mark = ProMark.GoogleDrive,
        title = stringResource(R.string.google_profile_title),
        line = stringResource(R.string.google_profile_offer_line),
    ) {
        ProIcon(
            ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = ProExpenseTheme.colors.primaryText,
            size = ProExpenseTheme.dimensions.iconNav,
        )
    }
}

@Composable
private fun StatusCard(
    look: CardLook,
    onAction: () -> Unit,
    modifier: Modifier,
) {
    ProMarkCard(
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("google-card"),
        mark = look.mark,
        title = look.title,
        line = look.line,
    ) {
        look.action?.let { ProInlineTextAction(text = stringResource(it), onClick = onAction) }
    }
}

@Preview(name = "Google Drive card — every state", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun GoogleProfileCardPreview() {
    ProExpenseTheme {
        Column(
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
        ) {
            GoogleProfileCard(GoogleProfileUi(GoogleProfileState.SignedOut()))
            ProfileCopyStatus.entries.forEach {
                GoogleProfileCard(GoogleProfileUi(GoogleProfileState.SignedIn("maya@example.com", it)))
            }
        }
    }
}
