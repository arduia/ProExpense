package com.arduia.expense.feature.logging.capture.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.logging.capture.AiModelStatus
import com.arduia.expense.feature.logging.capture.android.AiModelManager
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** More · On-device AI wired to the model manager (US-LOG-11). The update check runs only on the button. */
@Composable
fun OnDeviceAiRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    manager: AiModelManager = koinInject(),
) {
    val scope = rememberCoroutineScope()
    val status by manager.status.collectAsState(initial = null)
    val wifiOnly by manager.wifiOnly.collectAsState()
    var checking by remember { mutableStateOf(false) }
    val current = status ?: return
    OnDeviceAiScreen(
        status = current,
        wifiOnly = wifiOnly,
        checking = checking,
        modifier = modifier,
        actions =
            OnDeviceAiActions(
                onBack = onBack,
                onDownload = manager::download,
                onCancel = manager::cancel,
                onRemove = manager::remove,
                onWifiOnlyChange = manager::setWifiOnly,
                onCheckUpdate = {
                    checking = true
                    scope.launch {
                        manager.checkForUpdate()
                        checking = false
                    }
                },
            ),
    )
}

/** The model status for Home and More; null until it is known, so nothing flashes (C28). */
@Composable
fun rememberAiModelStatus(manager: AiModelManager = koinInject()): AiModelStatus? {
    val status by manager.status.collectAsState(initial = null)
    return status
}

@Preview(name = "On-device AI route — static host", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP)
@Composable
private fun OnDeviceAiRoutePreview() {
    ProExpenseTheme { OnDeviceAiScreen(status = AiModelStatus.Ready(previewInstalled), wifiOnly = true, actions = OnDeviceAiActions()) }
}
