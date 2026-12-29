package com.arduia.expense.feature.importexport.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.FileProvider
import com.arduia.expense.feature.importexport.BackupFile
import com.arduia.expense.feature.importexport.BackupPageState
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.BackupSession
import com.arduia.expense.feature.importexport.CloudImportController
import com.arduia.expense.feature.importexport.CloudImportState
import com.arduia.expense.feature.importexport.RestoreState
import com.arduia.expense.feature.importexport.RestoreStep
import com.arduia.expense.feature.importexport.ui.preview.previewBackupPage
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.stepTransition
import java.io.File

/** The pages in the order they are walked through; a tab is not a page. */
private enum class BackupPage { TABS, SAVED, REVIEW, RESULT }

/** All that one page shows. */
private data class BackupShown(
    val page: BackupPageState,
    val cloud: CloudImportState,
    val restore: RestoreState,
) {
    val screen: BackupPage
        get() =
            when (restore.step) {
                RestoreStep.LIST -> if (page.saved == null) BackupPage.TABS else BackupPage.SAVED
                RestoreStep.RESTORED, RestoreStep.FAILED, RestoreStep.STOPPED -> BackupPage.RESULT
                else -> BackupPage.REVIEW
            }
}

@Composable
internal fun BackupFlow(
    session: BackupSession,
    onOpenSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val page by session.state.collectAsState()
    val cloud by session.restore.backups.state
        .collectAsState()
    val restore by session.restore.state.collectAsState()
    // Closing empties the session at once, while the page is still sliding away.
    val shown = rememberLast(if (page.isOpen) BackupShown(page, cloud, restore) else null) ?: return
    val current: BackupPage = shown.screen
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val actions = remember(session) { restoreActions(session) }
    Box(modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = current,
            transitionSpec = {
                motion.stepTransition(initialState.ordinal, targetState.ordinal, reduceMotion = reduceMotion, rtl = rtl)
            },
            label = "backupPage",
        ) { screen ->
            // The one that leaves keeps what it showed, not what the next one is about.
            rememberLast(shown.takeIf { it.screen == screen })?.let {
                BackupPageContent(it, screen, session, actions, onOpenSync)
            }
        }
        ProtectFileSheet(
            visible = page.isAskingPassword,
            onChoosePlace = session::save,
            onClose = session::closePassword,
            texts =
                if (shown.page.place == BackupPlace.CLOUD) ProtectTexts.LockedInDrive else ProtectTexts.LockedFile,
        )
        DeleteBackupDialog(
            file = cloud.asked,
            onDelete = session.restore.backups::delete,
            onKeep = { session.restore.backups.askToDelete(null) },
        )
        NewerBackupDialog(
            visible = restore.step == RestoreStep.NEWER_APP,
            onChooseAnother = session.restore::leave,
            onClose = session.restore::leave,
        )
    }
}

@Composable
private fun BackupPageContent(
    shown: BackupShown,
    screen: BackupPage,
    session: BackupSession,
    actions: RestoreActions,
    onOpenSync: () -> Unit,
) {
    val context = LocalContext.current
    when (screen) {
        BackupPage.TABS -> BackupTabsScreen(shown.page, shown.cloud, tabsActions(session, onOpenSync))
        BackupPage.SAVED ->
            shown.page.saved?.let { saved ->
                BackupSavedScreen(saved, onDone = session::closeResult, onShare = { context.share(saved.file) })
            }
        BackupPage.REVIEW -> RestoreReviewScreen(shown.restore, actions)
        BackupPage.RESULT -> RestoreResultScreen(shown.restore, actions)
    }
}

private fun tabsActions(
    session: BackupSession,
    onOpenSync: () -> Unit,
) = BackupTabsActions(
    onBack = session::back,
    onTab = session::show,
    onChoose = session::choose,
    onSignIn = session::signIn,
    onAskDrive = session::askCloud,
    onOpenSync = onOpenSync,
    onBackUp = session::backUp,
    onChooseFile = session.restore::chooseFile,
    cloud = session.restore.backups.actions(onOpenSync),
)

private fun CloudImportController.actions(onOpenSync: () -> Unit) =
    CloudImportActions(
        onSignIn = ::signIn,
        onTryAgain = ::tryAgain,
        onOpenSync = onOpenSync,
        onOpen = ::open,
        onAskToDelete = ::askToDelete,
        onDelete = ::delete,
    )

private fun restoreActions(session: BackupSession) =
    RestoreActions(
        onBack = session::back,
        onPassword = session.restore::setPassword,
        onUnlock = session.restore::unlock,
        onWithSettings = session.restore::setWithSettings,
        onRestore = session.restore::restore,
        onStop = session.restore::stop,
        onChooseAnother = session.restore::leave,
        onDone = session::back,
    )

/** The copy in the app; the one at the chosen place is not touched. */
private fun Context.share(file: BackupFile) {
    val content = FileProvider.getUriForFile(this, "$packageName.fileprovider", File(file.path))
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, content)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    startActivity(Intent.createChooser(send, null))
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun BackupFlowPreview() {
    ProExpenseTheme {
        Box {
            BackupTabsScreen(previewBackupPage, CloudImportState(), BackupTabsActions())
            ProtectFileSheet(visible = true, onChoosePlace = {}, onClose = {}, texts = ProtectTexts.LockedInDrive)
        }
    }
}
