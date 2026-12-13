package com.arduia.expense.feature.logging.capture.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.logging.R
import com.arduia.expense.feature.logging.capture.AiModelFile
import com.arduia.expense.feature.logging.capture.AiModelRelease
import com.arduia.expense.feature.logging.capture.AiModelStatus
import com.arduia.expense.feature.logging.capture.InstalledModel
import com.arduia.expense.ui.design.ProAlertBanner
import com.arduia.expense.ui.design.ProAlertDialog
import com.arduia.expense.ui.design.ProAlertTone
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProFlatHeader
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Callbacks of the On-device AI screen (spec 19). */
class OnDeviceAiActions(
    val onBack: () -> Unit = {},
    val onDownload: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onCheckUpdate: () -> Unit = {},
    val onRemove: () -> Unit = {},
    val onWifiOnlyChange: (Boolean) -> Unit = {},
)

/** More · On-device AI (REQ-PRD-1 R25–R28; US-LOG-11). Stateless; [checking] shows the update check running. */
@Composable
fun OnDeviceAiScreen(
    status: AiModelStatus,
    wifiOnly: Boolean,
    actions: OnDeviceAiActions,
    modifier: Modifier = Modifier,
    checking: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    var confirmRemove by remember { mutableStateOf(false) }
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = dimens.screenPadding)
                    .padding(bottom = dimens.space24),
            verticalArrangement = Arrangement.spacedBy(dimens.space14),
        ) {
            ProFlatHeader(
                title = stringResource(R.string.ai_title),
                eyebrow = stringResource(R.string.ai_eyebrow),
                onBack = actions.onBack,
                outerInset = dimens.screenPadding,
            )
            AiStatusCard(status)
            AiProgress(status)
            AiBanner(status)
            if (status == AiModelStatus.Unsupported) {
                AiFactsCard(
                    rows =
                        listOf(
                            stringResource(R.string.ai_unsupported_why) to stringResource(R.string.ai_unsupported_body),
                        ),
                )
            } else {
                AiSettingsCard(wifiOnly = wifiOnly, onWifiOnlyChange = actions.onWifiOnlyChange)
                Row(horizontalArrangement = Arrangement.spacedBy(dimens.space6)) {
                    ProIcon(
                        ProIconGlyph.Lock,
                        contentDescription = null,
                        tint = colors.onSurfaceMuted,
                        size = dimens.iconInline,
                    )
                    Text(
                        stringResource(R.string.ai_privacy),
                        style = ProExpenseTheme.typography.caption,
                        color = colors.onSurfaceMuted,
                    )
                }
                AiActions(status, checking, actions, onRemove = { confirmRemove = true })
            }
        }
        val installed = (status as? AiModelStatus.Ready)?.installed
        ProAlertDialog(
            visible = confirmRemove,
            icon = ProIconGlyph.Trash,
            iconTint = colors.danger,
            iconBackground = colors.dangerTint,
            title = stringResource(R.string.ai_remove_title),
            body = AnnotatedString(stringResource(R.string.ai_remove_body, sizeLabel(installed?.sizeBytes ?: 0))),
            confirmLabel = stringResource(R.string.ai_remove_confirm),
            onConfirm = {
                confirmRemove = false
                actions.onRemove()
            },
            dismissLabel = stringResource(android.R.string.cancel),
            onDismiss = { confirmRemove = false },
            confirmVariant = ProButtonVariant.Danger,
        )
    }
}

@Composable
private fun AiStatusCard(status: AiModelStatus) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val (line, tint) =
        when (status) {
            AiModelStatus.Unsupported -> stringResource(R.string.ai_status_unsupported) to colors.onSurfaceMuted
            is AiModelStatus.NotDownloaded ->
                stringResource(R.string.ai_status_not_downloaded, sizeLabel(status.sizeBytes)) to colors.onSurfaceMuted
            is AiModelStatus.Waiting ->
                stringResource(
                    R.string.ai_status_waiting,
                    sizeLabel(status.sizeBytes),
                ) to colors.warning
            is AiModelStatus.Downloading ->
                stringResource(
                    R.string.ai_status_downloading,
                    megabytes(status.doneBytes).toString(),
                    sizeLabel(status.totalBytes),
                ) to
                    colors.onSurfaceMuted
            is AiModelStatus.Stopped ->
                stringResource(
                    R.string.ai_status_stopped,
                    megabytes(status.doneBytes).toString(),
                    sizeLabel(status.totalBytes),
                ) to
                    colors.danger
            is AiModelStatus.Ready ->
                stringResource(
                    R.string.ai_status_ready,
                    status.installed.version,
                    sizeLabel(status.installed.sizeBytes),
                ) to colors.success
        }
    ProCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(dimens.space14),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(dimens.quickAccessIconSize)
                        .clip(CircleShape)
                        .background(colors.primaryTint),
                contentAlignment = Alignment.Center,
            ) {
                ProIcon(ProIconGlyph.Sparkle, contentDescription = null, tint = colors.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.ai_feature_name),
                    style = ProExpenseTheme.typography.bodySemiBold,
                    color = colors.onSurface,
                )
                Text(line, style = ProExpenseTheme.typography.caption, color = tint)
            }
        }
    }
}

@Composable
private fun AiProgress(status: AiModelStatus) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val (done, total) =
        when (status) {
            is AiModelStatus.Downloading -> status.doneBytes to status.totalBytes
            is AiModelStatus.Waiting -> 0L to status.sizeBytes
            else -> return
        }
    val fraction = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(dimens.space6)
                    .clip(CircleShape)
                    .background(colors.lineSoft)
                    .semantics { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(fraction)
                        .height(dimens.space6)
                        .clip(CircleShape)
                        .background(colors.primary),
            )
        }
        val hint = if (status is AiModelStatus.Waiting) R.string.ai_waiting_hint else R.string.ai_downloading_hint
        Text(stringResource(hint), style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
    }
}

@Composable
private fun AiBanner(status: AiModelStatus) {
    when {
        status is AiModelStatus.Stopped ->
            ProAlertBanner(
                stringResource(R.string.ai_stopped_banner),
                ProAlertTone.Danger,
                actionLabel = null,
                onAction = {},
            )
        status is AiModelStatus.Ready && status.update != null -> {
            val update = status.update
            ProAlertBanner(
                message =
                    stringResource(
                        R.string.ai_update_banner,
                        update.version,
                        sizeLabel(update.sizeBytes),
                        update.whatChanged,
                    ),
                tone = ProAlertTone.Warning,
                actionLabel = null,
                onAction = {},
            )
        }
    }
}

@Composable
private fun AiSettingsCard(
    wifiOnly: Boolean,
    onWifiOnlyChange: (Boolean) -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    ProCard(padding = dimens.space2) {
        Column {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .proSwitchRow(checked = wifiOnly, onCheckedChange = onWifiOnlyChange)
                        .padding(horizontal = dimens.rowPaddingH, vertical = dimens.rowPaddingV),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(dimens.space12),
            ) {
                FactText(
                    stringResource(R.string.ai_wifi_only),
                    stringResource(R.string.ai_wifi_only_hint),
                    Modifier.weight(1f),
                )
                ProSwitch(checked = wifiOnly)
            }
            HorizontalDivider(color = colors.lineSoft)
            FactText(
                stringResource(R.string.ai_enables),
                stringResource(R.string.ai_enables_hint),
                Modifier.padding(horizontal = dimens.rowPaddingH, vertical = dimens.rowPaddingV),
            )
        }
    }
}

@Composable
private fun AiFactsCard(rows: List<Pair<String, String>>) {
    val dimens = ProExpenseTheme.dimensions
    ProCard {
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space12)) {
            rows.forEach { (title, body) -> FactText(title, body) }
        }
    }
}

@Composable
private fun FactText(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    val colors = ProExpenseTheme.colors
    Column(modifier = modifier) {
        Text(title, style = ProExpenseTheme.typography.bodySemiBold, color = colors.onSurface)
        Text(body, style = ProExpenseTheme.typography.caption, color = colors.onSurfaceMuted)
    }
}

@Composable
private fun AiActions(
    status: AiModelStatus,
    checking: Boolean,
    actions: OnDeviceAiActions,
    onRemove: () -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    val colors = ProExpenseTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(dimens.space12)) {
        when (status) {
            is AiModelStatus.NotDownloaded ->
                ProButton(
                    text = stringResource(R.string.ai_download, sizeLabel(status.sizeBytes)),
                    onClick = actions.onDownload,
                    fillMaxWidth = true,
                    leading = { ProIcon(ProIconGlyph.Download, contentDescription = null, tint = colors.onPrimary) },
                )
            is AiModelStatus.Waiting, is AiModelStatus.Downloading ->
                ProButton(
                    text = stringResource(R.string.ai_cancel),
                    onClick = actions.onCancel,
                    variant = ProButtonVariant.Secondary,
                    fillMaxWidth = true,
                )
            is AiModelStatus.Stopped ->
                ProButton(
                    text = stringResource(R.string.ai_try_again),
                    onClick = actions.onDownload,
                    fillMaxWidth = true,
                )
            is AiModelStatus.Ready -> ReadyActions(status, checking, actions, onRemove)
            AiModelStatus.Unsupported -> Unit
        }
    }
}

@Composable
private fun ReadyActions(
    status: AiModelStatus.Ready,
    checking: Boolean,
    actions: OnDeviceAiActions,
    onRemove: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val update = status.update
    if (update != null) {
        ProButton(
            text = stringResource(R.string.ai_update_button, sizeLabel(update.sizeBytes)),
            onClick = actions.onDownload,
            fillMaxWidth = true,
            leading = { ProIcon(ProIconGlyph.Download, contentDescription = null, tint = colors.onPrimary) },
        )
        Text(
            stringResource(R.string.ai_update_keeps, status.installed.version),
            style = ProExpenseTheme.typography.caption,
            color = colors.onSurfaceMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    } else {
        ProButton(
            text = stringResource(R.string.ai_check_update),
            onClick = actions.onCheckUpdate,
            variant = ProButtonVariant.Secondary,
            fillMaxWidth = true,
            loading = checking,
        )
        ProButton(
            text = stringResource(R.string.ai_remove, sizeLabel(status.installed.sizeBytes)),
            onClick = onRemove,
            variant = ProButtonVariant.DangerOutline,
            fillMaxWidth = true,
        )
    }
}

internal val previewRelease =
    AiModelRelease(
        version = "1.2",
        files =
            listOf(
                AiModelFile("speech.zip", "https://example.org/s", 44L * 1024 * 1024, "0".repeat(64)),
                AiModelFile(
                    "eng.traineddata",
                    "https://example.org/e",
                    4L * 1024 * 1024,
                    "0".repeat(64),
                ),
            ),
    )
internal val previewInstalled = InstalledModel("1.2", 48L * 1024 * 1024)
internal val previewUpdate =
    previewRelease.copy(
        version = "1.3",
        files =
            previewRelease.files.take(1).map {
                it.copy(
                    sizeBytes =
                        12L * 1024 * 1024,
                )
            },
        whatChanged = "Better at reading receipts",
    )

@Composable
private fun AiPreview(
    status: AiModelStatus,
    dark: Boolean = false,
) {
    ProExpenseTheme(darkTheme = dark) {
        OnDeviceAiScreen(
            status = status,
            wifiOnly = true,
            actions = OnDeviceAiActions(),
        )
    }
}

@Preview(
    name = "On-device AI — not downloaded",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun AiNotDownloadedPreview() = AiPreview(AiModelStatus.NotDownloaded(48L * 1024 * 1024))

@Preview(
    name = "On-device AI — downloading",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun AiDownloadingPreview() = AiPreview(AiModelStatus.Downloading(22L * 1024 * 1024, 48L * 1024 * 1024, null))

@Preview(
    name = "On-device AI — waiting for Wi-Fi",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun AiWaitingPreview() = AiPreview(AiModelStatus.Waiting(48L * 1024 * 1024, null))

@Preview(
    name = "On-device AI — ready",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun AiReadyPreview() = AiPreview(AiModelStatus.Ready(previewInstalled))

@Preview(
    name = "On-device AI — update available (dark)",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun AiUpdatePreview() = AiPreview(AiModelStatus.Ready(previewInstalled, previewUpdate), dark = true)

@Preview(
    name = "On-device AI — stopped",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun AiStoppedPreview() = AiPreview(AiModelStatus.Stopped(22L * 1024 * 1024, 48L * 1024 * 1024, null))

@Preview(
    name = "On-device AI — not available",
    widthDp = ProArtboard.PIXEL_9_PRO_WIDTH_DP,
    heightDp = ProArtboard.PIXEL_9_PRO_HEIGHT_DP,
)
@Composable
private fun AiUnsupportedPreview() = AiPreview(AiModelStatus.Unsupported)
