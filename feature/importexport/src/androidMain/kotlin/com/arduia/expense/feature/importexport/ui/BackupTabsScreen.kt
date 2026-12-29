package com.arduia.expense.feature.importexport.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.CloudNeed
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.data.LastBackup
import com.arduia.expense.data.LastBackupPlace
import com.arduia.expense.feature.importexport.BackupPageState
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.BackupTab
import com.arduia.expense.feature.importexport.CloudImportState
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.components.BackupAmounts
import com.arduia.expense.feature.importexport.ui.components.DataPage
import com.arduia.expense.feature.importexport.ui.components.InfoRow
import com.arduia.expense.feature.importexport.ui.components.PageButton
import com.arduia.expense.feature.importexport.ui.components.PageLabel
import com.arduia.expense.feature.importexport.ui.components.RowsCard
import com.arduia.expense.feature.importexport.ui.components.WorkLine
import com.arduia.expense.feature.importexport.ui.preview.previewBackupPage
import com.arduia.expense.feature.importexport.ui.preview.previewCloudBackups
import com.arduia.expense.feature.importexport.ui.preview.previewRestoreTab
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProGlyphTile
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProMessageState
import com.arduia.expense.ui.design.ProNoteBox
import com.arduia.expense.ui.design.SegmentedToggle
import com.arduia.expense.ui.design.proClickable
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

class BackupTabsActions(
    val onBack: () -> Unit = {},
    val onTab: (BackupTab) -> Unit = {},
    val onChoose: (BackupPlace) -> Unit = {},
    val onSignIn: () -> Unit = {},
    /** "Try again" and "Allow access". */
    val onAskDrive: () -> Unit = {},
    val onOpenSync: () -> Unit = {},
    val onBackUp: () -> Unit = {},
    val onChooseFile: () -> Unit = {},
    val cloud: CloudImportActions = CloudImportActions(),
)

/** "More → Backup": save everything, or bring it back (REQ-IE-2 R2). */
@Composable
fun BackupTabsScreen(
    state: BackupPageState,
    cloud: CloudImportState,
    actions: BackupTabsActions,
    modifier: Modifier = Modifier,
) {
    val isBackUp = state.tab == BackupTab.BACK_UP
    DataPage(
        modifier = modifier,
        header = {
            ProFlatHeader(
                title = stringResource(R.string.backup_title),
                eyebrow = stringResource(R.string.more_back),
                onBack = actions.onBack,
                backContentDescription = stringResource(R.string.more_back),
            )
        },
        footer = if (isBackUp && state.amounts != null) ({ BackUpButton(state, actions.onBackUp) }) else null,
    ) {
        SegmentedToggle(
            options =
                listOf(stringResource(R.string.backup_tab_back_up), stringResource(R.string.backup_tab_restore)),
            selectedIndex = state.tab?.ordinal ?: -1,
            onSelected = { actions.onTab(BackupTab.entries[it]) },
        )
        when {
            state.tab == BackupTab.RESTORE -> RestoreTab(cloud, actions)
            state.amounts == null -> Counting()
            state.isEmpty ->
                ProMessageState(
                    glyph = ProIconGlyph.Note,
                    title = stringResource(R.string.backup_empty),
                    body = stringResource(R.string.backup_empty_line),
                )
            else -> BackUpTab(state, actions)
        }
    }
}

@Composable
private fun Counting() {
    val dimens = ProExpenseTheme.dimensions
    val top = dimens.space44 * 2 + dimens.space28
    Box(Modifier.fillMaxWidth().padding(top = top), contentAlignment = Alignment.Center) {
        WorkLine(
            text = stringResource(R.string.backup_counting),
            style = ProExpenseTheme.typography.body,
            color = ProExpenseTheme.colors.onSurfaceMuted,
        )
    }
}

@Composable
private fun BackUpButton(
    state: BackupPageState,
    onClick: () -> Unit,
) {
    val text =
        when {
            state.saving != null -> R.string.save_working
            state.hasFailed && state.canBackUp -> R.string.save_try_again
            state.place == BackupPlace.CLOUD -> R.string.backup_action_drive
            else -> R.string.backup_action_file
        }
    PageButton(
        text = stringResource(text),
        onClick = onClick,
        enabled = state.canBackUp,
        leading = if (state.saving != null) ({ SavingRing() }) else null,
        modifier = Modifier.testTag("back-up"),
    )
}

@Composable
private fun SavingRing() {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    CircularProgressIndicator(
        modifier = Modifier.size(dimens.space18),
        color = colors.onPrimary,
        trackColor = colors.onPrimary.copy(alpha = TRACK_ALPHA),
        strokeWidth = dimens.space2,
    )
}

private const val TRACK_ALPHA = 0.35f

@Composable
private fun BackUpTab(
    state: BackupPageState,
    actions: BackupTabsActions,
) {
    LastBackupCard(state)
    PageLabel(stringResource(R.string.backup_contents))
    state.amounts?.let { BackupAmounts(it) }
    PageLabel(stringResource(R.string.backup_to))
    BackupPlaces(state, actions)
}

@Composable
private fun LastBackupCard(state: BackupPageState) {
    val last = state.last
    ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
        if (last == null) {
            InfoRow(
                title = stringResource(R.string.import_cloud_none),
                line = stringResource(R.string.backup_none_line),
                leading = { ProGlyphTile(ProIconGlyph.Note) },
            )
        } else {
            val place = if (last.place == LastBackupPlace.DRIVE) R.string.clear_drive else R.string.save_file
            val change = if (state.isChanged) R.string.backup_last_changed else R.string.backup_last_same
            val saved =
                stringResource(R.string.backup_last_line, timeText(last.savedAtEpochMillis), stringResource(place))
            InfoRow(
                title = stringResource(R.string.backup_last),
                line = saved + "\n" + stringResource(change),
                leading = { ProGlyphTile(ProIconGlyph.Check) },
            )
        }
    }
}

/** There is no main button here: each backup is opened by its own row. */
@Composable
private fun RestoreTab(
    cloud: CloudImportState,
    actions: BackupTabsActions,
) {
    CloudBackupsPart(cloud, actions.cloud)
    PageLabel(stringResource(R.string.import_file))
    RowsCard(
        listOf {
            InfoRow(
                title = stringResource(R.string.import_file_title),
                line = stringResource(R.string.import_file_line),
                leading = { ProGlyphTile(ProIconGlyph.Note) },
                trailing = {
                    ProIcon(
                        glyph = ProIconGlyph.ChevronRight,
                        contentDescription = null,
                        tint = ProExpenseTheme.colors.onSurfaceMuted,
                        size = ProExpenseTheme.dimensions.space20,
                    )
                },
                modifier =
                    Modifier
                        .proClickable(
                            onClick = actions.onChooseFile,
                            shape = RectangleShape,
                            enabled = cloud.busy == null,
                            role = Role.Button,
                        ).testTag("restore-file"),
            )
        },
    )
    ProNoteBox(
        text = stringResource(R.string.restore_stays_line),
        title = stringResource(R.string.restore_stays),
        isCalm = true,
    )
}

private class BackupTabsPreviews : PreviewParameterProvider<BackupPageState> {
    private val page = previewBackupPage
    override val values =
        sequenceOf(
            page,
            page.copy(tab = null, amounts = null),
            page.copy(last = null, chosen = BackupPlace.FILE),
            page.copy(last = LastBackup(0, records = 0, place = LastBackupPlace.FILE, version = "now")),
            page.copy(amounts = previewRestoreTab.amounts, chosen = BackupPlace.FILE),
            page.copy(cloud = CloudPlace.SignedOut()),
            page.copy(need = CloudNeed.CONNECTION),
            page.copy(need = CloudNeed.ONLINE_MODE),
            page.copy(need = CloudNeed.ACCESS),
            page.copy(saving = BackupPlace.CLOUD),
            page.copy(failed = BackupPlace.CLOUD),
            page.copy(chosen = BackupPlace.FILE, failed = BackupPlace.FILE),
        )
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun BackupTabsPreview(
    @PreviewParameter(BackupTabsPreviews::class) state: BackupPageState,
) {
    ProExpenseTheme { BackupTabsScreen(state, previewCloudBackups, BackupTabsActions()) }
}
