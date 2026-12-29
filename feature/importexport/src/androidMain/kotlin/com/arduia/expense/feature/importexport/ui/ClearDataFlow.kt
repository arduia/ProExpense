package com.arduia.expense.feature.importexport.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import com.arduia.expense.data.CloudPlace
import com.arduia.expense.feature.importexport.BackupCheck
import com.arduia.expense.feature.importexport.BackupPlace
import com.arduia.expense.feature.importexport.BackupState
import com.arduia.expense.feature.importexport.ClearDataSession
import com.arduia.expense.feature.importexport.ClearDataState
import com.arduia.expense.feature.importexport.ClearStep
import com.arduia.expense.feature.importexport.DriveCopySession
import com.arduia.expense.feature.importexport.DriveCopyState
import com.arduia.expense.feature.importexport.DriveCopyStep
import com.arduia.expense.feature.importexport.places
import com.arduia.expense.feature.importexport.ui.components.SaveActions
import com.arduia.expense.feature.importexport.ui.preview.previewBackup
import com.arduia.expense.feature.importexport.ui.preview.previewClear
import com.arduia.expense.ui.design.rememberLast
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.stepTransition

/** What these flows need from the rest of the app. */
class DataFlowHost(
    /** The app has a PIN of its own. */
    val hasPin: Boolean = false,
    val onOpenSync: () -> Unit = {},
    val onEnterCopyPin: () -> Unit = {},
    val onUpdateApp: () -> Unit = {},
    /** Everything is removed; the app begins again, with nothing behind it. */
    val onStartedOver: () -> Unit = {},
    val pin: @Composable (onVerified: () -> Unit, onCancel: () -> Unit) -> Unit = { _, _ -> },
)

@Composable
internal fun ClearDataFlow(
    session: ClearDataSession,
    host: DataFlowHost,
    modifier: Modifier = Modifier,
) {
    val current by session.state.collectAsState()
    val currentBackup by session.backup.state.collectAsState()
    // Closing empties the session at once, while the last screen is still sliding away.
    val open = if (current.isOpen) current else null
    val openBackup = if (current.isOpen) currentBackup else null
    val state = rememberLast(open) ?: return
    val backup = rememberLast(openBackup) ?: return
    val page: ClearPage = state.screen
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                motion.stepTransition(initialState.ordinal, targetState.ordinal, reduceMotion = reduceMotion, rtl = rtl)
            },
            label = "clearDataStep",
        ) { screen ->
            ClearDataPage(screen, state, backup, session, host)
        }
        ProtectFileSheet(
            visible = current.isOpen && currentBackup.isAskingPassword,
            onChoosePlace = session.backup::makeFile,
            onClose = { session.backup.askPassword(false) },
            texts = backup.protectTexts,
        )
    }
}

private val BackupState.protectTexts: ProtectTexts
    get() =
        when {
            !isClearingCloud -> ProtectTexts.File
            askingFor == BackupPlace.CLOUD -> ProtectTexts.BackupInDrive
            else -> ProtectTexts.BackupInFile
        }

/** Clearing stays on the page it was started from; only its content changes. */
private enum class ClearPage { CHOOSE, REVIEW, SAVE, PIN, CONFIRM, FINISHING, RESULT }

private val ClearDataState.screen: ClearPage
    get() =
        when (step) {
            ClearStep.CHOOSE -> ClearPage.CHOOSE
            ClearStep.REVIEW -> ClearPage.REVIEW
            ClearStep.SAVE -> ClearPage.SAVE
            ClearStep.PIN -> ClearPage.PIN
            ClearStep.CONFIRM -> ClearPage.CONFIRM
            ClearStep.WORKING -> if (isFinishing) ClearPage.FINISHING else ClearPage.CONFIRM
            ClearStep.DONE, ClearStep.FAILED -> ClearPage.RESULT
        }

@Composable
private fun ClearDataPage(
    page: ClearPage,
    state: ClearDataState,
    backup: BackupState,
    session: ClearDataSession,
    host: DataFlowHost,
) {
    when (page) {
        ClearPage.CHOOSE ->
            ClearChooseScreen(
                state = state,
                onToggle = session::toggle,
                onReview = { session.review(isStartOver = false) },
                onStartOver = { session.review(isStartOver = true) },
                onBack = session::back,
            )
        ClearPage.REVIEW ->
            ClearReviewScreen(
                state = state,
                isSignedIn = backup.cloud is CloudPlace.SignedIn,
                onContinue = { session.next(host.hasPin) },
                onKeep = session::close,
                onBack = session::back,
                cloudActions =
                    CloudChoiceActions(
                        onChange = session::setClearCloud,
                        onOpenSync = host.onOpenSync,
                        onEnterCopyPin = host.onEnterCopyPin,
                        onUpdateApp = host.onUpdateApp,
                    ),
            )
        ClearPage.SAVE ->
            ClearSaveScreen(
                state = backup,
                actions = saveActions(session.backup, backup.isClearingCloud, host),
                onContinue = { session.next(host.hasPin) },
                onBack = session::back,
            )
        ClearPage.PIN -> host.pin(session::pinVerified, session::back)
        ClearPage.CONFIRM ->
            ClearConfirmScreen(
                state = state,
                places = backup.places(),
                onClear = session::clear,
                onKeep = session::close,
                onBack = session::back,
            )
        ClearPage.FINISHING -> ClearFinishingScreen()
        ClearPage.RESULT ->
            ClearResultScreen(
                state = state,
                onDone = { if (state.isEverythingGone) host.onStartedOver() else session.close() },
                onTryAgain = session::clear,
            )
    }
}

private val ClearDataState.isEverythingGone: Boolean get() = isStartOver && step == ClearStep.DONE

private fun saveActions(
    backup: BackupCheck,
    isClearingCloud: Boolean,
    host: DataFlowHost,
) = SaveActions(
    onSignIn = backup::signIn,
    onSaveInCloud = { if (isClearingCloud) backup.saveFile(BackupPlace.CLOUD) else backup.saveInCloud() },
    onOpenSync = host.onOpenSync,
    onEnterCopyPin = host.onEnterCopyPin,
    onUpdateApp = host.onUpdateApp,
    onSaveFile = { backup.saveFile(BackupPlace.FILE) },
)

@Composable
internal fun DriveCopyFlow(
    session: DriveCopySession,
    host: DataFlowHost,
    modifier: Modifier = Modifier,
) {
    val current by session.state.collectAsState()
    val currentBackup by session.backup.state.collectAsState()
    val open = if (current.isOpen) current else null
    val openBackup = if (current.isOpen) currentBackup else null
    val state = rememberLast(open) ?: return
    val backup = rememberLast(openBackup) ?: return
    Box(modifier.fillMaxSize()) {
        if (state.step == DriveCopyStep.PIN) {
            host.pin(session::pinVerified, session::back)
        } else {
            DriveCopyScreen(
                state = state,
                backup = backup,
                actions =
                    DriveCopyActions(
                        onBack = session::back,
                        onClose = session::close,
                        onSaveFile = { session.backup.askPassword(true) },
                        onAsk = { session.ask(host.hasPin) },
                        onCheckAgain = session::checkAgain,
                        onDelete = session::delete,
                    ),
            )
        }
        ProtectFileSheet(
            visible = current.isOpen && currentBackup.isAskingPassword,
            onChoosePlace = session.backup::makeFile,
            onClose = { session.backup.askPassword(false) },
        )
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun ClearDataFlowPreview() {
    ProExpenseTheme {
        ClearChooseScreen(previewClear(ClearStep.CHOOSE), onToggle = {}, onReview = {}, onStartOver = {}, onBack = {})
    }
}

@Preview(widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun DriveCopyFlowPreview() {
    ProExpenseTheme {
        DriveCopyScreen(
            state = DriveCopyState(isOpen = true),
            backup = previewBackup,
            actions = DriveCopyActions(),
        )
    }
}
