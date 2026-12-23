package com.arduia.expense.feature.sync.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arduia.expense.data.SyncFailureKind
import com.arduia.expense.feature.sync.R
import com.arduia.expense.feature.sync.SyncResultSummary
import com.arduia.expense.feature.sync.SyncUiState
import com.arduia.expense.ui.design.ProButton
import com.arduia.expense.ui.design.ProButtonSize
import com.arduia.expense.ui.design.ProButtonVariant
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProIcon
import com.arduia.expense.ui.design.ProIconGlyph
import com.arduia.expense.ui.design.ProSwitch
import com.arduia.expense.ui.design.ProTextAction
import com.arduia.expense.ui.design.ProTopBar
import com.arduia.expense.ui.design.proSwitchRow
import com.arduia.expense.ui.design.proToastFloor
import com.arduia.expense.ui.theme.ProArtboard
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Stateless "More → Google Drive Sync" (REQ-SYNC-1 R7–R9, R13): connect, status, switches and failures. */
@Composable
fun MoreSyncScreen(
    state: SyncUiState,
    lastSyncedLabel: String?,
    onConnect: () -> Unit,
    onSyncNow: () -> Unit,
    onDisconnect: () -> Unit,
    onAutoChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isConnecting: Boolean = false,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(colors.paper)
                .statusBarsPadding()
                .navigationBarsPadding(),
    ) {
        Box(modifier = Modifier.padding(horizontal = dimens.screenPadding)) {
            ProTopBar(
                title = stringResource(R.string.sync_status_title),
                onBack = onBack,
                backLabel = stringResource(R.string.more_back),
            )
        }
        when (state) {
            SyncUiState.Loading -> Box(modifier = Modifier.weight(1f))
            SyncUiState.NotConnected -> NotConnectedBody(onConnect, isConnecting)
            is SyncUiState.Connected ->
                ConnectedBody(
                    state = state,
                    lastSyncedLabel = lastSyncedLabel,
                    onSyncNow = onSyncNow,
                    onDisconnect = onDisconnect,
                    onAutoChange = onAutoChange,
                    onWifiOnlyChange = onWifiOnlyChange,
                    onReconnect = onConnect,
                )
        }
    }
}

@Composable
private fun ColumnScope.NotConnectedBody(
    onConnect: () -> Unit,
    isConnecting: Boolean,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    Column(
        modifier =
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = dimens.screenPadding)
                .padding(top = dimens.space8),
        verticalArrangement = Arrangement.spacedBy(dimens.space16),
    ) {
        IconTile(ProIconGlyph.Note)
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
            Text(
                text = stringResource(R.string.sync_connect_heading),
                style = typography.profileScreenTitle,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(R.string.sync_connect_subtitle),
                style = typography.body,
                color = colors.onSurfaceMuted,
            )
            Text(
                text = stringResource(R.string.sync_connect_disclosure),
                style = typography.caption,
                color = colors.onSurfaceMuted,
            )
        }
    }
    ProButton(
        text = stringResource(R.string.sync_connect_action),
        onClick = onConnect,
        variant = ProButtonVariant.Primary,
        size = ProButtonSize.Lg,
        enabled = !isConnecting,
        loading = isConnecting,
        fillMaxWidth = true,
        modifier =
            Modifier
                .proToastFloor()
                .padding(horizontal = dimens.screenPadding)
                .padding(bottom = dimens.space18),
    )
}

@Composable
private fun IconTile(glyph: ProIconGlyph) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Box(
        modifier =
            Modifier
                .size(dimens.space44)
                .clip(ProExpenseTheme.shapes.card)
                .background(colors.primaryTint),
        contentAlignment = Alignment.Center,
    ) {
        ProIcon(glyph = glyph, contentDescription = null, tint = colors.primary, size = dimens.iconNav)
    }
}

@Composable
private fun ColumnScope.ConnectedBody(
    state: SyncUiState.Connected,
    lastSyncedLabel: String?,
    onSyncNow: () -> Unit,
    onDisconnect: () -> Unit,
    onAutoChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onReconnect: () -> Unit,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val failure = state.result.failure
    Column(
        modifier =
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = dimens.screenPadding)
                .padding(top = dimens.space8),
        verticalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        ProCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dimens.space12)) {
                IconTile(ProIconGlyph.Check)
                Column {
                    Text(state.email, style = typography.bodySemiBold, color = colors.onSurface)
                    Text(
                        stringResource(R.string.sync_account_sub),
                        style = typography.caption,
                        color = colors.onSurfaceMuted,
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.sync_what_syncs).uppercase(),
            style = typography.eyebrow,
            color = colors.onSurfaceMuted,
        )
        ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
            Column {
                InfoRow(ProIconGlyph.Journal, R.string.sync_item_expenses, R.string.sync_item_expenses_sub)
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
                InfoRow(ProIconGlyph.People, R.string.sync_item_people, R.string.sync_item_people_sub)
            }
        }
        ProCard(modifier = Modifier.fillMaxWidth(), padding = 0.dp) {
            Column {
                SwitchRow(R.string.sync_auto_title, R.string.sync_auto_sub, state.autoEnabled, onAutoChange)
                AnimatedVisibility(visible = state.autoEnabled) {
                    Column {
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.lineSoft))
                        SwitchRow(R.string.sync_wifi_title, R.string.sync_wifi_sub, state.wifiOnly, onWifiOnlyChange)
                    }
                }
            }
        }
        FailureBanner(failure, onTryAgain = onSyncNow, onReconnect = onReconnect, syncing = state.syncing)
        if (failure == null && state.result.lastSuccessAtEpochMillis != null) ResultCard(state.result)
        Box(modifier = Modifier.padding(bottom = dimens.space8))
    }
    Column(
        modifier =
            Modifier
                .proToastFloor()
                .padding(horizontal = dimens.screenPadding)
                .padding(bottom = dimens.space18),
        verticalArrangement = Arrangement.spacedBy(dimens.space8),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProButton(
            text =
                stringResource(
                    when {
                        state.offline -> R.string.sync_status_offline_paused
                        state.syncing -> R.string.sync_syncing
                        else -> R.string.sync_status_sync_now
                    },
                ),
            onClick = onSyncNow,
            variant = ProButtonVariant.Primary,
            size = ProButtonSize.Lg,
            enabled = !state.syncing && !state.offline,
            loading = state.syncing,
            fillMaxWidth = true,
        )
        lastSyncedLabel?.let {
            Text(
                text = it,
                style = typography.caption,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        ProTextAction(
            text = stringResource(R.string.sync_status_disconnect),
            onClick = onDisconnect,
            color = colors.danger,
        )
    }
}

@Composable
private fun InfoRow(
    glyph: ProIconGlyph,
    title: Int,
    subtitle: Int,
) {
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier = Modifier.fillMaxWidth().padding(dimens.cardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        IconTile(glyph)
        Column {
            Text(stringResource(title), style = ProExpenseTheme.typography.bodySemiBold, color = ProExpenseTheme.colors.onSurface)
            Text(stringResource(subtitle), style = ProExpenseTheme.typography.caption, color = ProExpenseTheme.colors.onSurfaceMuted)
        }
    }
}

@Composable
private fun SwitchRow(
    title: Int,
    subtitle: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .proSwitchRow(checked, onChange)
                .padding(dimens.cardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space12),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(title), style = ProExpenseTheme.typography.bodySemiBold, color = ProExpenseTheme.colors.onSurface)
            Text(stringResource(subtitle), style = ProExpenseTheme.typography.caption, color = ProExpenseTheme.colors.onSurfaceMuted)
        }
        ProSwitch(checked = checked)
    }
}

@Composable
private fun ResultCard(result: SyncResultSummary) {
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    ProCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(dimens.space8)) {
            Row(horizontalArrangement = Arrangement.spacedBy(dimens.space8)) {
                ResultChip(ProIconGlyph.Plus, stringResource(R.string.sync_result_sent, result.sent))
                ResultChip(ProIconGlyph.Minus, stringResource(R.string.sync_result_received, result.received))
            }
            Text(
                text = stringResource(if (result.firstSync) R.string.sync_result_first else R.string.sync_result_note),
                style = typography.caption,
                color = ProExpenseTheme.colors.onSurfaceMuted,
            )
        }
    }
}

@Composable
private fun ResultChip(
    glyph: ProIconGlyph,
    text: String,
) {
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    Row(
        modifier =
            Modifier
                .clip(ProExpenseTheme.shapes.searchField)
                .background(colors.primaryTint)
                .padding(horizontal = dimens.space12, vertical = dimens.space6),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        ProIcon(glyph = glyph, contentDescription = null, tint = colors.primary, size = dimens.space12)
        Text(text, style = ProExpenseTheme.typography.caption, color = colors.onSurface)
    }
}

@Composable
private fun FailureBanner(
    failure: SyncFailureKind?,
    onTryAgain: () -> Unit,
    onReconnect: () -> Unit,
    syncing: Boolean,
) {
    if (failure == null) return
    val colors = ProExpenseTheme.colors
    val dimens = ProExpenseTheme.dimensions
    val typography = ProExpenseTheme.typography
    val (title, body, action) =
        when (failure) {
            SyncFailureKind.OFFLINE -> Triple(R.string.sync_paused_title, R.string.sync_paused_offline, R.string.sync_try_again)
            SyncFailureKind.DRIVE_ERROR -> Triple(R.string.sync_paused_title, R.string.sync_failed_drive, R.string.sync_try_again)
            SyncFailureKind.SIGN_IN_EXPIRED ->
                Triple(R.string.sync_reconnect_title, R.string.sync_reconnect_body, R.string.sync_reconnect_action)
            SyncFailureKind.NEWER_VERSION -> Triple(R.string.sync_newer_title, R.string.sync_newer_body, null)
            SyncFailureKind.UNREADABLE -> Triple(R.string.sync_unreadable_title, R.string.sync_unreadable_body, R.string.sync_try_again)
        }
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ProExpenseTheme.shapes.card)
                .background(colors.warningTint)
                .padding(dimens.space16)
                .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(dimens.space4),
    ) {
        Text(stringResource(title), style = typography.bodySemiBold, color = colors.warning)
        Text(stringResource(body), style = typography.caption, color = colors.warning)
        if (action != null) {
            ProTextAction(
                text = stringResource(action),
                onClick = if (failure == SyncFailureKind.SIGN_IN_EXPIRED) onReconnect else onTryAgain,
                enabled = !syncing,
                color = colors.primary,
            )
        }
    }
}

private const val PREVIEW_TIME = 1_700_000_000_000
private const val PREVIEW_SENT = 3
private const val PREVIEW_RECEIVED = 2
private val previewResult = SyncResultSummary(PREVIEW_TIME, PREVIEW_SENT, PREVIEW_RECEIVED, false, null)

private fun connected(
    auto: Boolean = false,
    syncing: Boolean = false,
    result: SyncResultSummary = previewResult,
) = SyncUiState.Connected("siti@example.com", auto, true, syncing, result)

@Composable
private fun SyncPreview(
    state: SyncUiState,
    label: String? = "Last synced today 9:41 AM",
) {
    ProExpenseTheme {
        MoreSyncScreen(state, label, {}, {}, {}, {}, {}, {})
    }
}

private const val W = ProArtboard.PIXEL_9_PRO_WIDTH_DP
private const val H = ProArtboard.PIXEL_9_PRO_HEIGHT_DP

@Preview(name = "Sync — not connected", widthDp = W, heightDp = H, showBackground = true)
@Composable
private fun NotConnectedPreview() {
    SyncPreview(SyncUiState.NotConnected, null)
}

@Preview(name = "Sync — idle", widthDp = W, heightDp = H, showBackground = true)
@Composable
private fun IdlePreview() {
    SyncPreview(connected())
}

@Preview(name = "Sync — syncing", widthDp = W, heightDp = H, showBackground = true)
@Composable
private fun SyncingPreview() {
    SyncPreview(connected(auto = true, syncing = true), "Last synced today 9:41 AM")
}

@Preview(name = "Sync — auto on with result", widthDp = W, heightDp = H, showBackground = true)
@Composable
private fun AutoOnPreview() {
    SyncPreview(connected(auto = true))
}

@Preview(name = "Sync — paused offline", widthDp = W, heightDp = H, showBackground = true)
@Composable
private fun PausedPreview() {
    SyncPreview(connected(auto = true, result = previewResult.copy(failure = SyncFailureKind.OFFLINE)))
}

@Preview(name = "Sync — reconnect", widthDp = W, heightDp = H, showBackground = true)
@Composable
private fun ReconnectPreview() {
    SyncPreview(connected(result = previewResult.copy(failure = SyncFailureKind.SIGN_IN_EXPIRED)))
}

@Preview(name = "Sync — newer version", widthDp = W, heightDp = H, showBackground = true)
@Composable
private fun NewerVersionPreview() {
    SyncPreview(connected(result = previewResult.copy(failure = SyncFailureKind.NEWER_VERSION)))
}

@Preview(name = "Sync — unreadable", widthDp = W, heightDp = H, showBackground = true)
@Composable
private fun UnreadablePreview() {
    SyncPreview(connected(result = previewResult.copy(failure = SyncFailureKind.UNREADABLE)))
}

@Preview(name = "Sync — first merge", widthDp = W, heightDp = H, showBackground = true)
@Composable
private fun FirstMergePreview() {
    SyncPreview(connected(result = previewResult.copy(firstSync = true)))
}
