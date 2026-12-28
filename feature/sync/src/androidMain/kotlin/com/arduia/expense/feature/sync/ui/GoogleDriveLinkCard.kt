package com.arduia.expense.feature.sync.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.sync.DriveItem
import com.arduia.expense.feature.sync.DriveLine
import com.arduia.expense.feature.sync.GoogleDriveUiState
import com.arduia.expense.feature.sync.R
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMark
import com.arduia.expense.ui.design.ProMarkCard
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Your profile's Google Drive card: how its copy goes; everything about it is one tap further (REQ-SYNC-2 R9). */
@Composable
fun GoogleDriveLinkCard(
    state: GoogleDriveUiState.SignedIn,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val line = state.profile.line
    ProMarkCard(
        mark = line.mark,
        title = stringResource(line.linkTitle),
        line = linkLine(line, state.email),
        modifier =
            modifier
                .proClickable(onClick = onOpen, shape = ProExpenseTheme.shapes.card, role = Role.Button)
                .testTag("google-card"),
    ) {
        ProIcon(
            ProIconGlyph.ChevronRight,
            contentDescription = null,
            tint = ProExpenseTheme.colors.primaryText,
            size = ProExpenseTheme.dimensions.iconNav,
        )
    }
}

private val DriveLine.mark: ProMark
    get() =
        when {
            isBusy -> ProMark.Busy
            this in setOf(DriveLine.NONE, DriveLine.DONE, DriveLine.PAUSED) -> ProMark.Done
            else -> ProMark.Warning
        }

private val DriveLine.linkTitle: Int
    get() =
        when (this) {
            DriveLine.NONE -> R.string.drive_link_off
            DriveLine.DONE -> R.string.drive_link_on
            DriveLine.PAUSED -> R.string.drive_link_paused
            DriveLine.ASKING, DriveLine.WORKING, DriveLine.NOT_YET -> R.string.drive_link_checking
            DriveLine.ACCESS_NEEDED -> R.string.drive_access_title
            DriveLine.NO_CONNECTION -> R.string.drive_link_no_connection
            DriveLine.REFUSED, DriveLine.UNREADABLE, DriveLine.PIN_NEEDED -> R.string.drive_link_refused
            DriveLine.NEWER_APP -> R.string.drive_link_newer
        }

@Composable
private fun linkLine(
    line: DriveLine,
    email: String,
): String =
    when (line) {
        DriveLine.NONE -> stringResource(R.string.drive_link_off_line, email)
        DriveLine.ACCESS_NEEDED -> stringResource(R.string.drive_link_access_line)
        DriveLine.NO_CONNECTION -> stringResource(R.string.drive_link_no_connection_line)
        DriveLine.REFUSED, DriveLine.UNREADABLE, DriveLine.PIN_NEEDED ->
            stringResource(R.string.drive_link_refused_line)
        DriveLine.NEWER_APP -> stringResource(R.string.drive_link_newer_line)
        else -> email
    }

@Preview(name = "Google Drive link — every line", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, showBackground = true)
@Composable
private fun GoogleDriveLinkCardPreview() {
    ProExpenseTheme {
        Column(
            Modifier.padding(ProExpenseTheme.dimensions.screenPadding),
            verticalArrangement = Arrangement.spacedBy(ProExpenseTheme.dimensions.space12),
        ) {
            DriveLine.entries.forEach {
                val item = DriveItem(on = it != DriveLine.NONE, line = it)
                GoogleDriveLinkCard(GoogleDriveUiState.SignedIn("maya@example.com", item, item), onOpen = {})
            }
        }
    }
}
