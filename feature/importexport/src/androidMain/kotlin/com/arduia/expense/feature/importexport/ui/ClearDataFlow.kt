package com.arduia.expense.feature.importexport.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.data.CloudRecords
import com.arduia.expense.feature.importexport.ClearSelectedDataUseCase
import com.arduia.expense.feature.importexport.R
import com.arduia.expense.feature.importexport.ui.preview.previewMoreClearOptions
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun ClearDataFlow(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    clearSelectedData: ClearSelectedDataUseCase = koinInject(),
    cloud: CloudRecords = koinInject(),
) {
    val colors = ProExpenseTheme.colors
    var checkedIds by remember { mutableStateOf(setOf("expenses")) }
    var showConfirm by remember { mutableStateOf(false) }
    var isInCloud by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper),
    ) {
        MoreClearScreen(
            options = previewMoreClearOptions,
            checkedIds = checkedIds,
            onToggle = { id ->
                checkedIds = if (id in checkedIds) checkedIds - id else checkedIds + id
            },
            onClear = {
                scope.launch {
                    isInCloud = cloud.isOn()
                    showConfirm = true
                }
            },
            onBack = onBack,
        )

        ClearConfirmDialog(
            visible = showConfirm,
            isInCloud = isInCloud,
            onConfirm = {
                showConfirm = false
                scope.launch {
                    clearSelectedData(checkedIds)
                    checkedIds = emptySet()
                    onBack()
                }
            },
            onDismiss = { showConfirm = false },
        )
    }
}

/** While records are kept in Drive it says what happens to that copy (REQ-SYNC-3 R18). */
@Composable
fun ClearConfirmDialog(
    visible: Boolean,
    isInCloud: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title = if (isInCloud) R.string.more_clear_confirm_title_synced else R.string.more_clear_confirm_title
    val body = if (isInCloud) R.string.more_clear_confirm_body_synced else R.string.more_clear_confirm_body
    ProAlertDialog(
        visible = visible,
        icon = ProIconGlyph.Close,
        iconTint = ProExpenseTheme.colors.danger,
        iconBackground = ProExpenseTheme.colors.dangerTint,
        title = stringResource(title),
        body = AnnotatedString(stringResource(body)),
        confirmLabel = stringResource(R.string.more_clear_confirm_action),
        onConfirm = onConfirm,
        dismissLabel = stringResource(R.string.more_clear_confirm_cancel),
        onDismiss = onDismiss,
        confirmVariant = ProButtonVariant.Danger,
    )
}

@Preview(
    name = "Clear data flow",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
    showBackground = true,
)
@Composable
private fun ClearDataFlowPreview() {
    ProExpenseTheme {
        ClearDataFlow(onBack = {})
    }
}

@Preview(name = "Clear dialog, records in Drive", widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP, heightDp = 480)
@Composable
private fun ClearConfirmDialogSyncedPreview() {
    ProExpenseTheme {
        ClearConfirmDialog(visible = true, isInCloud = true, onConfirm = {}, onDismiss = {})
    }
}
