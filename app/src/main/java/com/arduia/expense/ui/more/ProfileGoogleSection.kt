package com.arduia.expense.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.GoogleProfileState
import com.arduia.expense.feature.onboarding.R
import com.arduia.expense.feature.onboarding.ui.GoogleProfileCard
import com.arduia.expense.feature.onboarding.ui.GoogleProfileUi
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.ui.GoogleDriveLinkCard
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Your profile's Google part: the offer, or how the copy goes with the way to Google Drive (REQ-SYNC-2 R9). */
@Composable
fun ProfileGoogleSection(
    google: GoogleProfileUi,
    drive: GoogleDriveUiState,
    onOpenDrive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (drive !is GoogleDriveUiState.SignedIn && google.state !is GoogleProfileState.SignedOut) return
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space8)) {
        Text(
            text = stringResource(R.string.google_profile_section),
            style = ProExpenseTheme.typography.eyebrow,
            color = ProExpenseTheme.colors.primaryText,
        )
        if (drive is GoogleDriveUiState.SignedIn) GoogleDriveLinkCard(drive, onOpenDrive) else GoogleProfileCard(google)
    }
}

@Preview(name = "Your profile — Google section", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun ProfileGoogleSectionPreview() {
    ProExpenseTheme {
        Column(
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space24),
        ) {
            ProfileGoogleSection(GoogleProfileUi(GoogleProfileState.SignedOut()), GoogleDriveUiState.SignedOut(), {})
            listOf(DriveLine.DONE, DriveLine.NONE, DriveLine.ACCESS_NEEDED).forEach {
                ProfileGoogleSection(GoogleProfileUi(), previewDrive(it), {})
            }
        }
    }
}

internal fun previewDrive(profile: DriveLine) =
    GoogleDriveUiState.SignedIn(
        email = "maya@example.com",
        profile = DriveItem(on = profile != DriveLine.NONE, line = profile),
        records = DriveItem(on = false, line = DriveLine.NONE),
    )
