package com.arduia.expense.ui.more

import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.arduia.expense.feature.importexport.ui.DataFlowHost
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.ui.theme.ProExpenseTheme
import com.arduia.expense.ui.theme.rememberProReduceMotion
import com.arduia.expense.ui.theme.rememberProRtl
import com.arduia.expense.ui.theme.stepTransition
import com.arduia.expense.feature.auth.R as AuthR

/** Cloud sync above Home, opened by holding the cloud there; the same page as in More (REQ-SYNC-4 R13). */
@Composable
internal fun CloudSyncPage(
    features: FeatureUiRegistry,
    isPinOn: Boolean,
    dataFlows: DataFlowsInMore,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    isSignOutOpen: Boolean,
) {
    var afterAppPin by remember { mutableStateOf<(() -> Unit)?>(null) }
    val motion = ProExpenseTheme.motion
    val reduceMotion = rememberProReduceMotion()
    val rtl = rememberProRtl()
    val page: Int = if (dataFlows.isCopyOpen) 1 else 0
    AnimatedContent(
        targetState = page,
        transitionSpec = {
            motion.stepTransition(initialState, targetState, reduceMotion = reduceMotion, rtl = rtl)
        },
        label = "cloudSyncPage",
    ) { shown ->
        if (shown == 1) {
            DriveCopyPage(features, isPinOn)
        } else {
            features.sync.GoogleDrive(
                onBack = onBack,
                confirm = { then -> if (isPinOn) afterAppPin = then else then() },
                onDeleteCopy = dataFlows.onOpenCopy,
                onSignOut = onSignOut,
                isSignOutOpen = isSignOutOpen,
            )
        }
    }
    AppPinQuestion(features, afterAppPin, onClose = { afterAppPin = null })
}

/** The same above More and above Home (REQ-MORE-5 R15). */
@Composable
internal fun DriveCopyPage(
    features: FeatureUiRegistry,
    isPinOn: Boolean,
) {
    val host =
        DataFlowHost(hasPin = isPinOn) { onVerified, onCancel ->
            AppPin(features, AuthR.string.pin_drive_copy_verify_helper, onVerified, onCancel)
        }
    features.importExport.DriveCopyFlow(host)
}

/** The app's own PIN once more, before something that cannot be undone. */
@Composable
internal fun AppPin(
    features: FeatureUiRegistry,
    helperRes: Int,
    onVerified: () -> Unit,
    onCancel: () -> Unit,
) {
    features.auth.PinVerifyFlow(
        headingRes = AuthR.string.pin_disable_verify_heading,
        helperRes = helperRes,
        onVerified = onVerified,
        onCancel = onCancel,
        modifier = Modifier,
    )
}

/** Asks for the app's own PIN before the Drive PIN can be changed; nothing while [then] is null. */
@Composable
internal fun AppPinQuestion(
    features: FeatureUiRegistry,
    then: (() -> Unit)?,
    onClose: () -> Unit,
) {
    if (then == null) return
    AppPin(
        features,
        AuthR.string.pin_drive_verify_helper,
        onVerified = {
            onClose()
            then()
        },
        onCancel = onClose,
    )
}
