package com.arduia.expense.feature.sync.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import com.arduia.expense.feature.sync.CloudStatus
import com.arduia.expense.feature.sync.OffReason
import com.arduia.expense.feature.sync.R
import com.arduia.expense.feature.sync.UserNeed
import com.arduia.expense.feature.sync.WaitReason
import com.arduia.expense.ui.design.ProCard
import com.arduia.expense.ui.design.ProCloudSign
import com.arduia.expense.ui.design.ProCloudStatusIcon
import com.arduia.expense.ui.design.ProToastData
import com.arduia.expense.ui.design.ProToastKind
import com.arduia.expense.ui.design.proIconLongClickable
import com.arduia.expense.ui.theme.ProExpenseTheme

/** Null while nothing is known, so nothing wrong is shown (REQ-SYNC-4 R7). */
internal val CloudStatus.sign: ProCloudSign?
    get() =
        when (this) {
            CloudStatus.Unknown -> null
            CloudStatus.Synced -> ProCloudSign.SYNCED
            is CloudStatus.Waiting -> ProCloudSign.WAITING
            CloudStatus.Syncing -> ProCloudSign.SYNCING
            is CloudStatus.NeedsUser -> ProCloudSign.NEEDS_USER
            is CloudStatus.Off -> ProCloudSign.OFF
        }

/** The cloud on Home: a tap syncs or helps on, holding it opens Cloud sync (REQ-SYNC-4 R9 to R13). */
@Composable
fun CloudSign(
    status: CloudStatus,
    onTap: () -> Unit,
    onHold: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sign = status.sign ?: return
    val name = stringResource(R.string.drive_title)
    val state = stringResource(sign.spoken)
    ProCloudStatusIcon(
        sign = sign,
        modifier =
            modifier
                .testTag("cloud-sign")
                .semantics {
                    contentDescription = name
                    stateDescription = state
                }.proIconLongClickable(
                    onClick = onTap,
                    onLongClick = onHold,
                    onClickLabel = status.tapLabel?.let { stringResource(it) },
                    onLongClickLabel = stringResource(R.string.cloud_sign_open),
                ),
    )
}

@get:StringRes
private val ProCloudSign.spoken: Int
    get() =
        when (this) {
            ProCloudSign.SYNCED -> R.string.cloud_sign_synced
            ProCloudSign.WAITING -> R.string.cloud_sign_waiting
            ProCloudSign.SYNCING -> R.string.cloud_sign_syncing
            ProCloudSign.NEEDS_USER -> R.string.cloud_sign_needs_user
            ProCloudSign.OFF -> R.string.cloud_sign_off
        }

/** Null while a tap does nothing. */
@get:StringRes
private val CloudStatus.tapLabel: Int?
    get() =
        when (this) {
            CloudStatus.Unknown, CloudStatus.Syncing -> null
            CloudStatus.Synced, is CloudStatus.Waiting -> R.string.drive_sync_now
            is CloudStatus.NeedsUser -> if (need == UserNeed.PIN) R.string.cloud_enter_pin else R.string.cloud_sign_open
            is CloudStatus.Off -> R.string.cloud_sign_open
        }

/** Said once after a tap on Home that did not go through; nothing is wrong with the records, so it is a note. */
fun cloudTapFailedToast(
    context: Context,
    reason: WaitReason,
): ProToastData = ProToastData(ProToastKind.Note, context.getString(reason.reasonText))

@get:StringRes
private val WaitReason.reasonText: Int
    get() = if (this == WaitReason.REFUSED) R.string.drive_line_refused else R.string.drive_line_no_connection

/** First on Cloud sync: whether the records are safe in the cloud, in one sentence (REQ-SYNC-4 R16). */
@Composable
internal fun CloudStatusCard(
    status: CloudStatus,
    hasPin: Boolean,
    modifier: Modifier = Modifier,
) {
    val sign = status.sign ?: return
    val words = status.words(hasPin) ?: return
    val dimens = ProExpenseTheme.dimensions
    val colors = ProExpenseTheme.colors
    val typography = ProExpenseTheme.typography
    ProCard(modifier = modifier.fillMaxWidth().testTag("cloud-status-card")) {
        Row(horizontalArrangement = Arrangement.spacedBy(dimens.space14)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(dimens.planTile)
                        .background(colors.primaryTint, ProExpenseTheme.shapes.tileSmall),
            ) { ProCloudStatusIcon(sign, size = dimens.cloudSignInTile) }
            Column(
                verticalArrangement = Arrangement.spacedBy(dimens.space2),
                modifier =
                    Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(stringResource(words.title), style = typography.appBarTitle, color = colors.onSurface)
                Text(stringResource(words.line), style = typography.cardNote, color = colors.onSurfaceMuted)
            }
        }
    }
}

private class StatusWords(
    @StringRes val title: Int,
    @StringRes val line: Int,
)

private fun CloudStatus.words(hasPin: Boolean): StatusWords? =
    when (this) {
        CloudStatus.Unknown -> null
        CloudStatus.Synced ->
            StatusWords(
                R.string.drive_status_synced_title,
                if (hasPin) R.string.drive_status_synced_pin else R.string.drive_status_synced,
            )
        is CloudStatus.Waiting -> reason.words
        CloudStatus.Syncing -> StatusWords(R.string.drive_status_syncing_title, R.string.drive_status_syncing)
        is CloudStatus.NeedsUser -> need.words
        is CloudStatus.Off ->
            when (reason) {
                OffReason.PAUSED -> StatusWords(R.string.drive_status_paused_title, R.string.drive_status_paused)
                else -> StatusWords(R.string.drive_status_off_title, R.string.drive_status_off)
            }
    }

private val WaitReason.words: StatusWords
    get() =
        when (this) {
            WaitReason.NEXT_SYNC -> StatusWords(R.string.drive_status_on_way_title, R.string.drive_status_on_way)
            WaitReason.TAP -> StatusWords(R.string.drive_status_waiting_title, R.string.drive_status_waiting_tap)
            WaitReason.WIFI -> StatusWords(R.string.drive_status_waiting_title, R.string.drive_status_waiting_wifi)
            WaitReason.NO_CONNECTION, WaitReason.REFUSED ->
                StatusWords(R.string.drive_status_unfinished_title, reasonText)
        }

private val UserNeed.words: StatusWords
    get() =
        when (this) {
            UserNeed.PIN -> StatusWords(R.string.drive_status_pin_title, R.string.drive_status_pin)
            UserNeed.PERMISSION -> StatusWords(R.string.drive_access_title, R.string.drive_access_line)
            UserNeed.APP_UPDATE -> StatusWords(R.string.drive_status_update_title, R.string.drive_status_update)
            UserNeed.UNREADABLE -> StatusWords(R.string.drive_status_unreadable_title, R.string.drive_status_unreadable)
        }

/** Every state the card and the sign can be in, for previews and screenshots. */
internal val everyCloudStatus: List<CloudStatus> =
    listOf(CloudStatus.Synced) +
        WaitReason.entries.map { CloudStatus.Waiting(it) } +
        CloudStatus.Syncing +
        UserNeed.entries.map { CloudStatus.NeedsUser(it) } +
        CloudStatus.Off(OffReason.RECORDS_OFF) +
        CloudStatus.Off(OffReason.PAUSED)

/** The status card in every state, below each other. */
@Composable
fun CloudStatusCardsSample() {
    val gap = ProExpenseTheme.dimensions.space10
    Column(Modifier.padding(gap), verticalArrangement = Arrangement.spacedBy(gap)) {
        CloudStatusCard(CloudStatus.Synced, hasPin = true)
        everyCloudStatus.forEach { CloudStatusCard(it, hasPin = false) }
    }
}

@Preview(name = "Cloud status cards", widthDp = 427, heightDp = 1300)
@Composable
private fun CloudStatusCardsPreview() {
    ProExpenseTheme { CloudStatusCardsSample() }
}

@Preview(name = "Cloud signs on Home")
@Composable
private fun CloudSignPreview() {
    ProExpenseTheme {
        Row(Modifier.padding(ProExpenseTheme.dimensions.space14)) {
            everyCloudStatus.forEach { CloudSign(it, onTap = {}, onHold = {}) }
        }
    }
}
