package com.arduia.expense.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.data.ProfileCopyStatus
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.feature.onboarding.ui.GoogleProfileCard
import com.arduia.expense.feature.onboarding.ui.GoogleProfileUi
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Your profile's Google part: the offer, the account in use with its copy, and the way out (REQ-ONB-2 R14). */
@Composable
fun ProfileGoogleSection(
    google: GoogleProfileUi,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!google.isOffered) return
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val account = google.state as? GoogleProfileState.SignedIn
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        Text(
            text = stringResource(R.string.google_profile_section),
            style = ProExpenseTheme.typography.eyebrow,
            color = colors.primaryText,
        )
        GoogleProfileCard(google, duringSetup = false)
        if (account != null) {
            // The card names the account only in some of its states, and removing one needs it.
            if (account.copy != ProfileCopyStatus.OFF && account.copy != ProfileCopyStatus.ON) {
                Text(account.email, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
            }
            ProTextAction(
                text = stringResource(R.string.google_profile_remove),
                onClick = onRemove,
                color = colors.danger,
                modifier = Modifier.align(Alignment.CenterHorizontally).testTag("google-remove"),
            )
        }
    }
}

@Composable
fun RemoveGoogleDialog(
    visible: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    ProAlertDialog(
        visible = visible,
        icon = ProIconGlyph.User,
        iconTint = ProExpenseTheme.colors.danger,
        iconBackground = ProExpenseTheme.colors.dangerTint,
        title = stringResource(R.string.google_profile_remove_title),
        body = AnnotatedString(stringResource(R.string.google_profile_remove_body)),
        confirmLabel = stringResource(R.string.google_profile_remove_confirm),
        onConfirm = onConfirm,
        dismissLabel = stringResource(R.string.google_profile_remove_cancel),
        onDismiss = onDismiss,
        confirmVariant = ProButtonVariant.Danger,
        dismissOnBack = true,
    )
}

@Preview(name = "Your profile — Google section", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProfileGoogleSectionPreview() {
    ProExpenseTheme {
        Column(
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space24),
        ) {
            ProfileGoogleSection(GoogleProfileUi(GoogleProfileState.SignedOut()), onRemove = {})
            listOf(ProfileCopyStatus.ON, ProfileCopyStatus.OFF, ProfileCopyStatus.NEEDS_PERMISSION).forEach {
                val account = GoogleProfileState.SignedIn("maya@example.com", it)
                ProfileGoogleSection(GoogleProfileUi(account), onRemove = {})
            }
        }
    }
}
