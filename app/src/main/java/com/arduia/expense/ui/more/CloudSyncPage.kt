package com.arduia.expense.ui.more

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.arduia.expense.ui.FeatureUiRegistry
import com.arduia.expense.feature.auth.R as AuthR

/** Cloud sync above Home, opened by holding the cloud there; the same page as in More (REQ-SYNC-4 R13). */
@Composable
internal fun CloudSyncPage(
    features: FeatureUiRegistry,
    isPinOn: Boolean,
    onBack: () -> Unit,
) {
    var afterAppPin by remember { mutableStateOf<(() -> Unit)?>(null) }
    features.sync.GoogleDrive(
        onBack = onBack,
        confirm = { then -> if (isPinOn) afterAppPin = then else then() },
    )
    AppPinQuestion(features, afterAppPin, onClose = { afterAppPin = null })
}

/** Asks for the app's own PIN before the Drive PIN can be changed; nothing while [then] is null. */
@Composable
internal fun AppPinQuestion(
    features: FeatureUiRegistry,
    then: (() -> Unit)?,
    onClose: () -> Unit,
) {
    if (then == null) return
    features.auth.PinVerifyFlow(
        headingRes = AuthR.string.pin_disable_verify_heading,
        helperRes = AuthR.string.pin_drive_verify_helper,
        onVerified = {
            onClose()
            then()
        },
        onCancel = onClose,
        modifier = Modifier,
    )
}
