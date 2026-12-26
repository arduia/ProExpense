package com.arduia.expense.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.R
import com.arduia.expense.data.DataSecurityMode
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Where Google Drive stands; [Loading] until the stored account has been read, so Local never flashes first. */
sealed interface DriveDestinationUi {
    data object Loading : DriveDestinationUi

    /** No Google on this phone, so it is not mentioned (REQ-SYNC-2 R12). */
    data object Unavailable : DriveDestinationUi

    data object NotConnected : DriveDestinationUi

    data class Connected(
        val email: String,
    ) : DriveDestinationUi
}

data class DataSecurityUiState(
    val offline: Boolean,
    val drive: DriveDestinationUi,
) {
    /** Null until [drive] has settled. Offline is known at once and is always Local. */
    val mode: DataSecurityMode? =
        when {
            offline -> DataSecurityMode.LOCAL
            drive == DriveDestinationUi.Loading -> null
            else ->
                com.arduia.expense.data.resolveDataSecurityMode(
                    offline = false,
                    driveConnected = drive is DriveDestinationUi.Connected,
                    thirdPartyConnected = false,
                )
        }
}

@Composable
fun dataSecurityModeLabel(mode: DataSecurityMode): String =
    stringResource(
        when (mode) {
            DataSecurityMode.LOCAL -> R.string.data_security_mode_local
            DataSecurityMode.HYBRID -> R.string.data_security_mode_hybrid
            DataSecurityMode.DRIVE_CLOUD -> R.string.data_security_mode_drive
            DataSecurityMode.THIRD_PARTY_CLOUD -> R.string.data_security_mode_third_party
        },
    )

/** More → Data security (US-MORE-5): the master Online / Offline switch with the resulting status. */
@Composable
fun MoreDataSecurityScreen(
    state: DataSecurityUiState,
    onOfflineChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        ProFlatHeader(title = stringResource(R.string.data_security_title), onBack = onBack)
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = dimens.screenPadding)
                    .padding(top = dimens.space8, bottom = dimens.space24),
            verticalArrangement = Arrangement.spacedBy(dimens.space12),
        ) {
            OnlineSwitchCard(offline = state.offline, onOfflineChange = onOfflineChange)
            StatusCard(state)
            if (state.drive != DriveDestinationUi.Unavailable) {
                Text(
                    text = driveSub(state) + "\n" + stringResource(R.string.data_security_drive_pointer),
                    style = typography.caption,
                    color = colors.onSurfaceMuted,
                )
            }
        }
    }
}

@Composable
private fun driveSub(state: DataSecurityUiState): String = stringResource(R.string.data_security_drive_line, driveStatus(state))

@Composable
private fun driveStatus(state: DataSecurityUiState): String =
    when (val drive = state.drive) {
        DriveDestinationUi.Loading -> stringResource(R.string.data_security_drive_loading)
        DriveDestinationUi.NotConnected, DriveDestinationUi.Unavailable ->
            stringResource(R.string.data_security_drive_not_connected)
        is DriveDestinationUi.Connected ->
            if (state.offline) {
                stringResource(R.string.data_security_drive_paused, drive.email)
            } else {
                stringResource(R.string.data_security_drive_connected, drive.email)
            }
    }

private const val PREVIEW_EMAIL = "siti@example.com"

@Preview(
    name = "Data security — local, online",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun DataSecurityLocalPreview() {
    ProExpenseTheme {
        MoreDataSecurityScreen(DataSecurityUiState(false, DriveDestinationUi.NotConnected), {}, {})
    }
}

@Preview(
    name = "Data security — Drive Cloud",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun DataSecurityDrivePreview() {
    ProExpenseTheme {
        MoreDataSecurityScreen(DataSecurityUiState(false, DriveDestinationUi.Connected(PREVIEW_EMAIL)), {}, {})
    }
}

@Preview(
    name = "Data security — offline (Drive paused)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun DataSecurityOfflinePreview() {
    ProExpenseTheme {
        MoreDataSecurityScreen(DataSecurityUiState(true, DriveDestinationUi.Connected(PREVIEW_EMAIL)), {}, {})
    }
}

@Preview(
    name = "Data security — loading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun DataSecurityLoadingPreview() {
    ProExpenseTheme {
        MoreDataSecurityScreen(DataSecurityUiState(false, DriveDestinationUi.Loading), {}, {})
    }
}

@Preview(
    name = "Data security — offline (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun DataSecurityOfflineDarkPreview() {
    ProExpenseTheme(darkTheme = true) {
        MoreDataSecurityScreen(DataSecurityUiState(true, DriveDestinationUi.NotConnected), {}, {})
    }
}
