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
            StatusCard(
                look = lookOf(state),
                onAction =
                    if (state.records == ProfileCopyStatus.PIN_NEEDED) {
                        google.actions.onEnterPin
                    } else {
                        google.actions.onTryAgain
                    },
                modifier = modifier,
            )
    }
}

/** While anything is under way the card says so; then a problem; "back" only once both parts have settled. */
@Composable
private fun lookOf(state: GoogleProfileState.SignedIn): CardLook {
    val parts = listOf(state.copy, state.records)
    return when {
        state.profileComing || ProfileCopyStatus.CHECKING in parts -> busyLook(state)
        state.records == ProfileCopyStatus.PIN_NEEDED -> {
            val isProfileBack = state.copy == ProfileCopyStatus.RESTORED
            CardLook(
                mark = ProMark.Lock,
                title =
                    stringResource(
                        if (isProfileBack) R.string.google_profile_restored else R.string.google_records_found,
                    ),
                line = stringResource(R.string.google_profile_pin),
                action = R.string.google_profile_pin_enter,
            )
        }
        ProfileCopyStatus.NEEDS_PERMISSION in parts ->
            CardLook(
                mark = ProMark.Warning,
                title = stringResource(R.string.google_profile_no_access),
                line = stringResource(R.string.google_profile_no_access_setup),
                action = R.string.google_profile_turn_on,
            )
        ProfileCopyStatus.NEWER_VERSION in parts ->
            CardLook(
                mark = ProMark.Warning,
                title = stringResource(R.string.google_profile_newer),
                line = stringResource(R.string.google_profile_newer_line),
            )
        parts.any { it in RETRY } -> retryLook(state)
        else -> settledLook(state)
    }
}

private val RETRY = setOf(ProfileCopyStatus.FAILED, ProfileCopyStatus.OFFLINE)

@Composable
private fun busyLook(state: GoogleProfileState.SignedIn) =
    CardLook(
        mark = ProMark.Busy,
        title =
            stringResource(
                when {
                    state.copy == ProfileCopyStatus.CHECKING -> R.string.google_profile_checking
                    state.profileComing -> R.string.google_profile_getting
                    else -> R.string.google_records_checking
                },
            ),
        line =
            stringResource(
                if (state.profileComing) R.string.google_profile_wait_line else R.string.google_profile_checking_line,
            ),
    )

@Composable
private fun retryLook(state: GoogleProfileState.SignedIn): CardLook {
    val isRefused = state.copy == ProfileCopyStatus.FAILED || state.records == ProfileCopyStatus.FAILED
    val title =
        when {
            state.copy !in RETRY -> R.string.google_records_missing
            isRefused -> R.string.google_profile_refused
            else -> R.string.google_profile_failed
        }
    return CardLook(
        mark = ProMark.Warning,
        title = stringResource(title),
        line =
            stringResource(
                if (isRefused) R.string.google_profile_refused_line else R.string.google_profile_failed_setup,
            ),
        action = R.string.google_profile_try_again,
    )
}

@Composable
private fun settledLook(state: GoogleProfileState.SignedIn): CardLook {
    val isProfileBack = state.copy == ProfileCopyStatus.RESTORED
    val areRecordsBack = state.records == ProfileCopyStatus.RESTORED
    val isKept = state.copy != ProfileCopyStatus.OFF || state.records != ProfileCopyStatus.OFF
    val title =
        when {
            isProfileBack && areRecordsBack -> R.string.google_all_restored
            isProfileBack -> R.string.google_profile_restored
            areRecordsBack -> R.string.google_records_restored
            isKept -> R.string.google_profile_on
            else -> R.string.google_profile_signed_in
        }
    val line =
        when {
            isProfileBack && areRecordsBack -> stringResource(R.string.google_all_restored_line)
            isProfileBack || areRecordsBack -> stringResource(R.string.google_profile_restored_line)
            isKept -> state.email
            else -> stringResource(R.string.google_profile_signed_in_line, state.email)
        }
    return CardLook(mark = ProMark.Done, title = stringResource(title), line = line)
}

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
                GoogleProfileCard(GoogleProfileUi(GoogleProfileState.SignedIn("maya@example.com", it, it)))
            }
            listOf(ProfileCopyStatus.CHECKING, ProfileCopyStatus.OFFLINE, ProfileCopyStatus.ON).forEach {
                val state = GoogleProfileState.SignedIn("maya@example.com", ProfileCopyStatus.RESTORED, it)
                GoogleProfileCard(GoogleProfileUi(state))
            }
        }
    }
}
